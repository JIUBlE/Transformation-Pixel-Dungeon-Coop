package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.StormTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CorrosionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursedFlameTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.SoulScorchTrap;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EnhancedRings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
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
    private static int[] forceRolls(Hero h) {
        int[] rolls=new int[64];
        com.watabou.utils.Random.pushGenerator(56789L);
        try { for(int i=0;i<rolls.length;i++)rolls[i]=h.damageRoll(); }
        finally { com.watabou.utils.Random.popGenerator(); }
        return rolls;
    }
    static void forceArcana(CoopGeneratedRun r,Hero a,Hero b) {
        RingOfForce force=new RingOfForce();force.level(4);force.identify();
        RingOfArcana arcana=new RingOfArcana();arcana.level(2);arcana.identify();
        check(force.collect(a.belongings.backpack)&&arcana.collect(b.belongings.backpack),"two native ring fixtures");
        act(r,b,Kind.EQUIP_ITEM,handle(r,a,force),CoopEquipment.MISC,false);
        equip(r,a,force,CoopEquipment.MISC);
        equip(r,b,arcana,CoopEquipment.MISC);
        check(RingOfForce.armedDamageBonus(a)==5&&RingOfForce.armedDamageBonus(b)==0,"only force owner has native armed bonus");
        float multiplier=RingOfArcana.enchantPowerMultiplier(b);
        check(multiplier>1&&RingOfArcana.enchantPowerMultiplier(a)==1
                &&Weapon.Enchantment.genericProcChanceMultiplier(b)==multiplier
                &&Armor.Glyph.genericProcChanceMultiplier(b)==multiplier
                &&Weapon.Enchantment.genericProcChanceMultiplier(a)==1
                &&Armor.Glyph.genericProcChanceMultiplier(a)==1,"native attack and glyph multipliers belong to Arcana owner");
        java.util.LinkedHashMap<Talent,Integer> rune=new java.util.LinkedHashMap<>();
        rune.put(Talent.RUNE_SURGE,1);b.talents.add(rune);
        Buff surge=Buff.affect(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.RuneSurge.class,10);
        check(Math.abs(Weapon.Enchantment.genericProcChanceMultiplier(b)-multiplier*(4f/3f))<0.0001
                &&Weapon.Enchantment.genericProcChanceMultiplier(a)==1,"actual Rune Surge owner's enchantment factor");
        surge.detach();b.talents.remove(rune);
        Item equipped=a.belongings.weapon;
        remove(r,a,equipped);
        int[] baseline=forceRolls(a);
        com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield spear=
            new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield();
        // Explicit fixture mode, not a player action: the native +3 spear mode
        // raises the minimum all the way to the maximum.
        com.watabou.utils.Bundle state=new com.watabou.utils.Bundle();
        spear.level(3);spear.storeInBundle(state);state.put("mode",1);spear=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield();spear.restoreFromBundle(state);
        check(spear.collect(b.belongings.backpack),"partner trinket fixture");
        check(java.util.Arrays.equals(baseline,forceRolls(a)),"partner SpearShield never changes actual unarmed damage");
        check(spear.detachAll(b.belongings.backpack)==spear&&spear.collect(a.belongings.backpack),"move fixture to actual force owner");
        int[] own=forceRolls(a);
        check(spear.changeDmgMin(1,20)==20,"fixture has +3 spear mode: level="+spear.buffedLvl()+" min="+spear.changeDmgMin(1,20));
        for(int roll:own)check(roll==own[0],"native +3 spear minimum equals maximum: "+java.util.Arrays.toString(own)+" unarmed="+RingOfForce.fightingUnarmed(a)+" owned="+(a.belongings.getItem(spear.getClass())==spear));
        check(!java.util.Arrays.equals(baseline,own),"actual owner's trinket changes damage");
        Buff cooldown=Buff.affect(b,com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield.SpearShieldCooldown.class);
        check(java.util.Arrays.equals(own,forceRolls(a)),"partner trinket cooldown must not affect owner");
        cooldown.detach();
        cooldown=Buff.affect(a,com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield.SpearShieldCooldown.class);
        check(!java.util.Arrays.equals(own,forceRolls(a)),"actual owner's cooldown affects damage");
        cooldown.detach();spear.detachAll(a.belongings.backpack);
        equip(r,a,equipped,CoopEquipment.PRIMARY);
        remove(r,a,force);remove(r,b,arcana);
        check(RingOfForce.armedDamageBonus(a)==0&&RingOfArcana.enchantPowerMultiplier(b)==1,"native removal clears only those bonuses");
        force.detachAll(a.belongings.backpack);arcana.detachAll(b.belongings.backpack);
        System.out.println("PASS actual Force and Arcana owner-specific damage/enchantment/glyph, trinket cooldown and equipment removal seat="+r.party.slotOf(a));
    }
    private static CoopWorldJournal.InventoryItem ringProjection(CoopGeneratedRun r,Hero owner,Item item){
        int handle=handle(r,owner,item);
        for(CoopWorldJournal.InventoryItem inv:r.driver.journal().snapshot(r.party.slotOf(owner)).inventory)
            if(inv.handle==handle)return inv;
        throw new AssertionError("missing equipped ring projection");
    }
    private static void stanceToggle(CoopGeneratedRun r,Hero owner,RingOfForce ring,boolean active){
        CoopFirstShopSmoke.untilDue(r,owner);
        float time=Actor.absoluteTime()+owner.cooldown();
        Hero mate=r.party.heroes()[1-r.party.slotOf(owner)];
        float mateTime=Actor.absoluteTime()+mate.cooldown();
        boolean justMoved=owner.justMoved=true;
        act(r,owner,Kind.WEAPON_ABILITY,handle(r,owner,ring),owner.pos,true);
        check(Math.abs(Actor.absoluteTime()+owner.cooldown()-time)<.0001f
                &&Math.abs(Actor.absoluteTime()+mate.cooldown()-mateTime)<.0001f
                &&owner.justMoved==justMoved,"stance toggle spends no native time and retains moved flag");
        check(owner.buff(RingOfForce.BrawlersStance.class)!=null&&owner.buff(RingOfForce.BrawlersStance.class).active==active
                &&ringProjection(r,owner,ring).brawlerActive==active,"actual stance and private action state");
    }
    private static void brawlMode(int who,String[] args)throws Exception{
        if(args[1].equals("brawl-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                RingOfForce ring=(RingOfForce)a.belongings.ring;
                check(ring!=null&&ringProjection(r,a,ring).brawlerActive&&RingOfForce.fightingUnarmed(a)
                        &&!RingOfForce.fightingUnarmed(b)&&b.buff(RingOfForce.BrawlersStance.class)==null,
                        "restored native stance belongs only to owner");
                stanceToggle(r,a,ring,false);remove(r,a,ring);
                check(!RingOfForce.fightingUnarmed(a)&&!ringProjection(r,a,ring).brawlerAllowed,"original unequip disables stance action");
                System.out.println("PASS fresh JVM original Brawler stance and owner isolation seat="+who);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DUELIST,HeroClass.DUELIST)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            RingOfForce ring=new RingOfForce();ring.level(4);
            check(ring.collect(a.belongings.backpack),"real force ring fixture");
            equip(r,a,ring,CoopEquipment.RING);
            check(!ringProjection(r,a,ring).brawlerAllowed,"unknown ring does not disclose stance");
            act(r,a,Kind.WEAPON_ABILITY,handle(r,a,ring),a.pos,false);
            ring.identify();
            check(ringProjection(r,a,ring).brawlerAllowed&&!ringProjection(r,a,ring).brawlerActive,"known equipped action");
            act(r,b,Kind.WEAPON_ABILITY,handle(r,a,ring),b.pos,false);
            act(r,a,Kind.WEAPON_ABILITY,handle(r,a,ring),b.pos,false);
            for(java.util.Map<Talent,Integer> tier:a.talents)if(tier.containsKey(Talent.AGGRESSIVE_BARRIER))tier.put(Talent.AGGRESSIVE_BARRIER,1);
            check(a.pointsInTalent(Talent.AGGRESSIVE_BARRIER)==1,"first-entry barrier talent fixture");
            a.HP=a.HT/2;
            stanceToggle(r,a,ring,true);
            check(RingOfForce.fightingUnarmed(a)&&!RingOfForce.fightingUnarmed(b)
                    &&b.buff(RingOfForce.BrawlersStance.class)==null,"actual unarmed mode only on ring owner");
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier barrier=a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class);
            check(barrier!=null&&barrier.shielding()==3&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class)==null,"first entry native personal shield");
            barrier.detach();
            stanceToggle(r,a,ring,false);stanceToggle(r,a,ring,true);
            check(a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class)==null,"repeated toggles cannot farm shield");
            // Test actual native stance cooldown on an unequip, then reactivate.
            remove(r,a,ring);
            check(!RingOfForce.fightingUnarmed(a)&&!ringProjection(r,a,ring).brawlerAllowed,"last ring unequip ends stance");
            act(r,a,Kind.WEAPON_ABILITY,handle(r,a,ring),a.pos,false);
            equip(r,a,ring,CoopEquipment.RING);stanceToggle(r,a,ring,true);
            for(int slot=0;slot<2;slot++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS known private ring stance, foreign/nonself/unequipped rejection, zero time, actual unarmed mode and nonfarmable barrier seat="+who);
        }
    }
    private static int wealthCount(CoopGeneratedRun r,String key) {
        return r.party.wealthLedger().checkpoint().getInt(key);
    }
    private static void wealthProgress(CoopGeneratedRun r,int drop,int equipment) {
        com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
        b.put("drop",drop);b.put("equipment",equipment);
        r.party.wealthLedger().restore(b);
    }
    private static void wealthMultiplier(Hero a,Hero b,int bonus) {
        double expected=Math.pow(1.20,bonus);
        check(Math.abs(RingOfWealth.dropChanceMultiplier(a)-expected)<0.00001
                &&Math.abs(RingOfWealth.dropChanceMultiplier(b)-expected)<0.00001,
                "both native loot callers use one best active wealth bonus: "+bonus);
    }
    private static void wealthMode(int who,String[] args)throws Exception {
        if(args[1].equals("wealth-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                check(a.belongings.ring instanceof RingOfWealth && b.belongings.ring instanceof RingOfWealth,
                        "both actual native rings restored");
                wealthMultiplier(a,b,5);
                check(wealthCount(r,"drop")==8&&wealthCount(r,"equipment")==4,"exact room wealth progress on fresh JVM");
                check(RingOfWealth.tryForBonusDrop(b,1).isEmpty()&&wealthCount(r,"drop")==7,
                        "no reward or reset when other seat resumes");
                r.party.defeat(a);
                wealthMultiplier(a,b,2);
                check(RingOfWealth.tryForBonusDrop(a,1).isEmpty()&&wealthCount(r,"drop")==6,
                        "downed stronger ring excluded without resetting team ledger");
                System.out.println("PASS fresh JVM wealth checkpoint, inactive ring excluded seat="+who);
            }
            return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            wealthMultiplier(a,b,0);
            check(RingOfWealth.tryForBonusDrop(a,1)==null&&wealthCount(r,"drop")==-1,"no wealth progress without ring");
            RingOfWealth strong=new RingOfWealth(),weak=new RingOfWealth();
            strong.level(4);weak.level(1);strong.identify();weak.identify();
            check(strong.collect(a.belongings.backpack)&&weak.collect(b.belongings.backpack),"wealth fixture");
            act(r,b,Kind.EQUIP_ITEM,handle(r,a,strong),CoopEquipment.RING,false);
            equip(r,a,strong,CoopEquipment.RING);
            wealthMultiplier(a,b,5);
            equip(r,b,weak,CoopEquipment.RING);
            wealthMultiplier(a,b,5);
            wealthProgress(r,10,4); // deterministic fixture; actual drops use original RNG
            Heap chest=CoopContainerSmoke.fixture(r,b,Heap.Type.CHEST,false,19);
            CoopDartSearchSmoke.send(r,b,Kind.OPEN_CHEST,chest.pos);
            check(chest.type==Heap.Type.HEAP&&wealthCount(r,"drop")==9&&wealthCount(r,"equipment")==4,
                    "native opener uses strongest ally and counts once");
            chest.open(a);
            check(wealthCount(r,"drop")==9,"already opened common chest cannot reroll");
            remove(r,a,strong);
            wealthMultiplier(a,b,2);
            remove(r,b,weak);
            wealthMultiplier(a,b,0);
            check(RingOfWealth.tryForBonusDrop(a,15)==null&&wealthCount(r,"drop")==9,
                    "unequipped ring neither advances nor resets progress");
            weak.cursed=true;
            equip(r,b,weak,CoopEquipment.RING);
            wealthMultiplier(a,b,Ring.getBuffedBonus(b,RingOfWealth.Wealth.class));
            check(RingOfWealth.dropChanceMultiplier(a)<1,"lone curse not canceled by bare teammate");
            weak.cursed=false;remove(r,b,weak);
            equip(r,b,weak,CoopEquipment.RING);
            equip(r,a,strong,CoopEquipment.RING);
            wealthMultiplier(a,b,5);
            check(wealthCount(r,"drop")==9,"re-equipping both preserves one ledger");
            // Real death path, no artificial calls to both seats.
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
            rat.pos=CoopContainerSmoke.emptyAdjacent(r,b);
            r.floor.mobs.add(rat);Actor.addDelayed(rat,0);
            rat.die(b);
            check(!r.floor.mobs.contains(rat)&&wealthCount(r,"drop")==8,"one real eligible native death counts once");
            // A low-level host cannot farm an over-levelled companion's early enemies (or vice versa).
            int oldLevel=b.lvl;b.lvl=20;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat stale=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
            stale.pos=CoopContainerSmoke.emptyAdjacent(r,b);
            r.floor.mobs.add(stale);Actor.addDelayed(stale,0);
            stale.die(a);
            check(wealthCount(r,"drop")==8 && r.floor.heaps.get(stale.pos)==null,"overlevelled party cannot generate ordinary or wealth rat drops");
            b.lvl=oldLevel;
            // Equipment reward is produced by the real opener and placed into the same heap.
            wealthProgress(r,1,0);
            Heap rare=CoopContainerSmoke.fixture(r,b,Heap.Type.CHEST,false,37);
            CoopDartSearchSmoke.send(r,b,Kind.OPEN_CHEST,rare.pos);
            check(rare.type==Heap.Type.HEAP&&rare.items.size()>1&&wealthCount(r,"equipment")>=0,"shared native equipment reward");
            for(Item item:rare.items)check(!(item instanceof RingOfWealth)
                    &&!(item instanceof ScrollOfUpgrade)
                    &&!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength),
                    "wealth cannot mint guaranteed progression or another wealth ring");
            check(a.buff(RingOfWealth.TriesToDropTracker.class)==null&&b.buff(RingOfWealth.TriesToDropTracker.class)==null,
                    "no separate per-seat counters");
            wealthProgress(r,8,4);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native team wealth multiplier, curse, one chest/death reward, ownership and checkpoint seat="+who);
        }
    }
    private static void verifyRingCheckpoint(CoopGeneratedRun r,int who) {
        Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
        check(a.belongings.ring instanceof RingOfForce&&a.belongings.ring.level()==5
                &&RingOfForce.armedDamageBonus(a)==6&&RingOfForce.armedDamageBonus(b)==0,"exact upgraded force owned buff");
        check(b.belongings.ring instanceof RingOfArcana&&b.belongings.ring.level()==2
                &&RingOfArcana.enchantPowerMultiplier(a)==1
                &&Math.abs(RingOfArcana.enchantPowerMultiplier(b)-Math.pow(1.175f,3))<0.0001,"exact arcana owned buff");
        int af=handle(r,a,a.belongings.ring),ba=handle(r,b,b.belongings.ring);
        for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(who).inventory)check(i.handle!=ba,"no mate arcana handle");
        for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(1-who).inventory)check(i.handle!=af,"no mate force handle");
    }
    private static void ringMode(int who,String[] args)throws Exception{
        if(args[1].equals("rings-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                verifyRingCheckpoint(r,who);
                System.out.println("PASS fresh JVM ring equipment and exact owner bonuses seat="+who);
            }
        }else{
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                RingOfForce force=new RingOfForce();force.level(4);force.identify();
                RingOfArcana arcana=new RingOfArcana();arcana.level(2);arcana.identify();
                check(force.collect(a.belongings.backpack)&&arcana.collect(b.belongings.backpack),"checkpoint ring fixtures");
                equip(r,a,force,CoopEquipment.RING);equip(r,b,arcana,CoopEquipment.RING);
                ScrollOfUpgrade scroll=new ScrollOfUpgrade();scroll.identify();
                check(scroll.collect(a.belongings.backpack),"native upgrade fixture");
                scroll=a.belongings.getItem(ScrollOfUpgrade.class);
                int before=count(a,ScrollOfUpgrade.class);
                act(r,b,Kind.READ_TARGET_SCROLL,handle(r,a,scroll),handle(r,a,force),false);
                act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,scroll),handle(r,a,force),true);
                check(count(a,ScrollOfUpgrade.class)==before-1,"one real owned upgrade scroll consumed");
                verifyRingCheckpoint(r,who);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS native ring upgrade, private handles and checkpoint seat="+who);
            }
        }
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
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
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
    private static void chaliceMode(int who,String[] args)throws Exception{
        if(args[1].equals("chalice-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood c=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood)a.belongings.artifact;
                check(c!=null&&c.level()==8&&a.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood.chaliceRegen.class).itemLevel()==8
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood.chaliceRegen.class)==null,"fresh JVM exact chalice level and passive owner");
                remove(r,a,c);
                check(a.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood.chaliceRegen.class)==null,"native detach passive");
                c.cursed=true;
                equip(r,a,c,CoopEquipment.MISC);
                check(c.cursedKnown&&a.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood.chaliceRegen.class).isCursed(),"native equip reveals curse and binds wearer");
                act(r,a,Kind.PRICK_CHALICE,handle(r,a,c),0,false);
                act(r,a,Kind.UNEQUIP_ITEM,handle(r,a,c),0,false);
                c.cursed=false; // controlled removal of curse for lethal-prick regression
                CoopFirstShopSmoke.untilDue(r,a);
                a.HP=1;
                act(r,a,Kind.PRICK_CHALICE,handle(r,a,c),0,true);
                check(c.level()==8&&r.party.life(who)==CoopParty.Life.DOWNED&&b.isAlive(),"fatal native prick downs only owner without upgrade");
                System.out.println("PASS restored native Chalice, remove/re-equip, lethal prick cooperative downing seat="+who);
            }
            return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood c=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood();
            // A genuine physical artifact is acquired from a disclosed open heap.
            int cell=CoopItemTransferSmoke.freshCell(r,a);
            CoopFirstShopSmoke.moveFixture(r,a,cell);
            r.floor.drop(c,cell);
            act(r,a,Kind.PICKUP_ITEM,CoopItemTransferSmoke.ground(r,cell),0,true);
            check(a.belongings.backpack.contains(c),"same physical artifact acquired");
            int id=handle(r,a,c);
            act(r,b,Kind.PRICK_CHALICE,id,0,false);
            act(r,a,Kind.PRICK_CHALICE,id,0,false);
            act(r,b,Kind.EQUIP_ITEM,id,CoopEquipment.ARTIFACT,false);
            act(r,a,Kind.EQUIP_ITEM,id,CoopEquipment.RING,false);
            equip(r,a,c,CoopEquipment.ARTIFACT);
            check(c.isIdentified()&&a.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood.chaliceRegen.class)!=null
                    &&b.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood.chaliceRegen.class)==null,"identifies and attaches only owner's passive");
            CoopWorldJournal.InventoryItem projection=ringProjection(r,a,c);
            check(projection.chalicePrickMin==3&&projection.chalicePrickMax==7,"owner exact risk projection");
            check(ringProjection(r,a,c).equippedSlot==6,"native artifact slot");
            for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(1-who).inventory)check(i.chalicePrickMin==-1,"no teammate prick risk disclosure");
            Buff immune=Buff.affect(a,MagicImmune.class,10);
            act(r,a,Kind.PRICK_CHALICE,handle(r,a,c),0,false);
            immune.detach();
            CoopFirstShopSmoke.untilDue(r,a);
            a.HP=a.HT;b.HP=b.HT;
            int hp=a.HP,other=b.HP;
            float own=Actor.absoluteTime()+a.cooldown(),mate=Actor.absoluteTime()+b.cooldown();
            int prickId=handle(r,a,c);
            act(r,a,Kind.PRICK_CHALICE,prickId,0,true);
            check(c.level()==1&&a.HP<hp&&b.HP==other&&Math.abs(Actor.absoluteTime()+a.cooldown()-own-1)<.0001
                    &&Math.abs(Actor.absoluteTime()+b.cooldown()-mate)<.0001,"actual damage, upgrade, independent native tick");
            check(r.driver.recovery(who)!=null&&r.driver.recovery(who).kind==Kind.PRICK_CHALICE,"personal recovery");
            act(r,a,Kind.PRICK_CHALICE,prickId,0,false);
            // High-level fixture isolates original regeneration cadence from random survival.
            c.upgrade(7);
            a.HP=b.HP=5;
            for(Hero h:new Hero[]{a,b}){
                Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration.class);
                Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration.class);
            }
            float end=Actor.absoluteTime()+14;
            for(int i=0;i<1000&&Actor.absoluteTime()<end;i++){
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            check(Actor.absoluteTime()>=end&&a.HP>b.HP&&b.HP>5,"actual native regeneration faster only for wearer "+a.HP+":"+b.HP);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native Chalice actor: private +0 risk, exact damage/tick, known owner, stale handle, faster native regeneration seat="+who+" HP="+a.HP+":"+b.HP);
        }
    }
    private static void capeMode(int who,String[] args)throws Exception{
        if(args[1].equals("cape-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                CapeOfThorns c=(CapeOfThorns)a.belongings.artifact,d=(CapeOfThorns)b.belongings.misc;
                check(c!=null&&d!=null&&c.level()==4&&d.level()==2&&c.coopCharge()==0&&d.coopCharge()==0
                        &&a.buff(CapeOfThorns.Thorns.class).itemLevel()==4&&b.buff(CapeOfThorns.Thorns.class).itemLevel()==2
                        &&a.buff(CapeOfThorns.ThornsEffect.class)!=null&&b.buff(CapeOfThorns.ThornsEffect.class)!=null,"both active native cape effects and timers restored");
                remove(r,a,c);
                check(a.buff(CapeOfThorns.Thorns.class)==null&&b.buff(CapeOfThorns.Thorns.class)!=null
                        &&a.buff(CapeOfThorns.ThornsEffect.class)!=null,"native released effect persists after owner's unequip");
                equip(r,a,c,CoopEquipment.ARTIFACT);
                float end=Actor.absoluteTime()+21;
                for(int i=0;i<2000&&Actor.absoluteTime()<end;i++){
                    Actor due=r.driver.due();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                check(a.buff(CapeOfThorns.ThornsEffect.class)==null&&b.buff(CapeOfThorns.ThornsEffect.class)==null,"native effects expire on real scheduler");
                c.charge(a,25);
                check(ringProjection(r,a,c).capeReleaseAllowed&&d.coopCharge()==0,"only own recharging after expiration");
                System.out.println("PASS fresh JVM original Cape passive and released effects, independent expiry and recharge seat="+who);
            }
            return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            // Two physical fixtures isolate same-class state across actual owners;
            // native unique generation is unchanged.
            CapeOfThorns c=new CapeOfThorns(),d=new CapeOfThorns(),duplicate=new CapeOfThorns();
            c.level(4);d.level(2);
            check(c.collect(a.belongings.backpack)&&d.collect(b.belongings.backpack)&&duplicate.collect(a.belongings.backpack),"native cape fixtures");
            check(ringProjection(r,a,c).capeCharge==-1,"unknown charge stays private");
            act(r,b,Kind.EQUIP_ITEM,handle(r,a,c),CoopEquipment.ARTIFACT,false);
            equip(r,a,c,CoopEquipment.ARTIFACT);
            equip(r,b,d,CoopEquipment.MISC);
            check(c.isIdentified()&&d.isIdentified()&&ringProjection(r,a,c).capeCharge==0
                    &&a.buff(CapeOfThorns.Thorns.class).itemLevel()==4&&b.buff(CapeOfThorns.Thorns.class).itemLevel()==2,"two real owner-bound passives");
            act(r,a,Kind.EQUIP_ITEM,handle(r,a,duplicate),CoopEquipment.MISC,false);
            duplicate.detachAll(a.belongings.backpack);
            // Explicit replacement only for audited artifacts; keep both native slots legal.
            ChaliceOfBlood chalice=new ChaliceOfBlood();check(chalice.collect(a.belongings.backpack),"alternate artifact fixture");
            equip(r,a,chalice,CoopEquipment.ARTIFACT);
            check(c.isEquipped(a)==false&&a.buff(CapeOfThorns.Thorns.class)==null&&b.buff(CapeOfThorns.Thorns.class)!=null,"explicit audited replacement detaches wearer only");
            equip(r,a,c,CoopEquipment.ARTIFACT);
            check(a.belongings.backpack.contains(chalice)&&a.buff(ChaliceOfBlood.chaliceRegen.class)==null,"replacing chalice uses same physical item");
            act(r,a,Kind.RELEASE_CAPE,handle(r,a,c),0,false);
            // Native defense proc and real experience charge only wearer.
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
            rat.pos=CoopContainerSmoke.emptyAdjacent(r,a);
            rat.HT=rat.HP=80;r.floor.mobs.add(rat);Actor.addDelayed(rat,100);
            r.party.refreshVision();
            CoopFloorDriver.Result boundary=r.driver.advanceOne();
            check(boundary==CoopFloorDriver.Result.NEED_INPUT||boundary==CoopFloorDriver.Result.ADVANCED,"settle fixture combat mode before submitting input");
            a.defenseProc(rat,10,DamageTag.PHYSICAL);
            check(c.coopCharge()==7&&d.coopCharge()==0,"actual defense proc charges only wearer");
            int before=c.coopCharge();
            a.earnExp(1,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class);
            check(c.coopCharge()>before&&d.coopCharge()==0,"native hero experience only charges owner's Cape");
            c.charge(b,25);
            check(c.coopCharge()<100,"foreign native charge ignored");
            d.charge(b,25);
            check(d.coopCharge()==100&&c.coopCharge()<100,"actual native charge owned");
            act(r,a,Kind.RELEASE_CAPE,handle(r,b,d),0,false);
            act(r,b,Kind.RELEASE_CAPE,handle(r,b,d),0,true);
            check(b.buff(CapeOfThorns.ThornsEffect.class)!=null&&a.buff(CapeOfThorns.ThornsEffect.class)==null&&d.coopCharge()==0,"first actual release");
            c.charge(a,25);
            check(c.coopCharge()==100,"other hero's active effect cannot block charge");
            Buff immune=Buff.affect(a,MagicImmune.class,10);
            act(r,a,Kind.RELEASE_CAPE,handle(r,a,c),0,false);immune.detach();
            CoopFirstShopSmoke.untilDue(r,a);
            Buff.affect(a,Invisibility.class,20);Buff.affect(b,Invisibility.class,20);
            float own=Actor.absoluteTime()+a.cooldown(),mate=Actor.absoluteTime()+b.cooldown();
            int old=handle(r,a,c);act(r,a,Kind.RELEASE_CAPE,old,0,true);
            check(c.coopCharge()==0&&a.buff(CapeOfThorns.ThornsEffect.class)!=null&&b.buff(CapeOfThorns.ThornsEffect.class)!=null
                    &&a.invisible==0&&b.invisible>0&&Math.abs(Actor.absoluteTime()+a.cooldown()-own-1)<.0001
                    &&Math.abs(Actor.absoluteTime()+b.cooldown()-mate)<.0001,"second release uses one personal native turn and invisibility only");
            check(r.driver.recovery(who)!=null&&r.driver.recovery(who).kind==Kind.RELEASE_CAPE,"personal recovery");
            boolean ownTimed=false,mateTimed=false;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(a).rows)
                if(row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.THORNS&&row.turns>0&&row.mode.equals("NATIVE"))ownTimed=true;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(b).rows)
                if(row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.THORNS&&row.turns>0&&row.mode.equals("NATIVE"))mateTimed=true;
            check(ownTimed&&mateTimed,"native private timed HUD details for both owners");
            // Exact real reflected HP loss participates in the shared output panel.
            long dealt=r.party.combatStats().run(who).dealt,mateDealt=r.party.combatStats().run(1-who).dealt;
            int hp=rat.HP,mitigated=a.defenseProc(rat,10,DamageTag.PHYSICAL);
            int reflected=hp-rat.HP;
            check(reflected>=CapeOfThorns.ThornsEffect.minimumDeflection(10,4)&&mitigated<=10-reflected
                    &&r.party.combatStats().run(who).dealt-dealt==reflected&&r.party.combatStats().run(1-who).dealt==mateDealt,
                    "real reflected damage credited to wearer only "+reflected);
            c.charge(a,25);check(c.coopCharge()==0,"own active effect blocks native charging");
            act(r,a,Kind.RELEASE_CAPE,old,0,false);
            r.party.refreshVision();
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS actual Cape equip, owner defense/experience charge, separate effects, one native turn, invisibility and reflected output seat="+who);
        }
    }
    private static void hourglassMode(int who,String[] args)throws Exception{
        if(args[1].equals("hourglass-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                TimekeepersHourglass glass=(TimekeepersHourglass)a.belongings.artifact;
                TimekeepersHourglass other=(TimekeepersHourglass)b.belongings.misc;
                TimekeepersHourglass.timeFreeze freeze=a.buff(TimekeepersHourglass.timeFreeze.class);
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.traps.get(a.pos);
                check(glass!=null&&glass.level()==2&&glass.coopChargeCap()==7&&glass.coopCharge()==6
                        &&a.buff(TimekeepersHourglass.hourglassRecharge.class)!=null&&freeze!=null&&Math.abs(freeze.remainingTurns()-20)<.001f
                        &&other!=null&&other.coopCharge()==5&&b.buff(TimekeepersHourglass.timeFreeze.class)==null
                        &&trap!=null&&trap.active,"exact original active freeze, charge, cap, scheduled passive and delayed trap restored: level="+glass.level()+" cap="+glass.coopChargeCap()+" charge="+glass.coopCharge()+" freeze="+(freeze==null?"none":freeze.remainingTurns())+" talent="+a.pointsInTalent(Talent.TIME_SAND)+" other="+other.coopCharge()+" trap="+(trap==null?"none":trap.active));
                CoopFirstShopSmoke.untilDue(r,a);
                float now=Actor.absoluteTime();
                long otherCount=b.actionSpendCount();
                act(r,a,Kind.HOURGLASS_STOP,handle(r,a,glass),0,true);
                check(a.buff(TimekeepersHourglass.timeFreeze.class)==null&&!trap.active
                        &&Actor.absoluteTime()==now&&b.actionSpendCount()==otherCount,"manual stop settles delayed native trap once at same time");
                int stageCharge=glass.coopCharge();
                remove(r,a,glass);
                check(a.buff(TimekeepersHourglass.hourglassRecharge.class)==null&&glass.coopCharge()==stageCharge,
                        "native unequip removes only passive timer without refilling");
                // Second seat actually uses its own Bronze Watch; no host talent leak.
                CoopFirstShopSmoke.untilDue(r,b);
                float start=Actor.absoluteTime()+b.cooldown();
                long aCount=a.actionSpendCount();
                act(r,b,Kind.HOURGLASS_FREEZE,handle(r,b,other),0,true);
                TimekeepersHourglass.timeFreeze second=b.buff(TimekeepersHourglass.timeFreeze.class);
                check(second!=null&&Math.abs(second.remainingTurns()-5)<.001f&&other.coopCharge()==4,
                        "other seat's own Bronze Watch duration, independent of first seat talent");
                for(int turn=0;turn<5;turn++){
                    act(r,b,Kind.WAIT,-1,0,true);
                    check(Actor.absoluteTime()==start&&a.actionSpendCount()==aCount,"all five frozen actions spend no world or teammate time: turn="+turn+" start="+start+" now="+Actor.absoluteTime()+" partner="+a.actionSpendCount()+" expected="+aCount);
                }
                check(b.buff(TimekeepersHourglass.timeFreeze.class)==null&&other.coopCharge()==0,"automatic expiration at exact native charge budget");
                CoopFirstShopSmoke.untilDue(r,b);
                act(r,b,Kind.HOURGLASS_FREEZE,handle(r,b,other),0,false);
                System.out.println("PASS fresh JVM original Hourglass exact freeze/charge/pressure and manual cancel, other owner's talent/trinket automatic expiration seat="+who);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            TimekeepersHourglass glass=new TimekeepersHourglass(),other=new TimekeepersHourglass();
            glass.upgrade(2);glass.fillBattleCharge();
            // Use a native serializable metamorph replacement rather than an extra test-only tier.
            Talent replaced=a.talents.get(2).keySet().iterator().next();
            a.metamorphedTalents.put(replaced,Talent.TIME_SAND);
            a.talents.get(2).remove(replaced);a.talents.get(2).put(Talent.TIME_SAND,2);
            BronzeWatch watch=new BronzeWatch();watch.identify(false);
            check(watch.collect(b.belongings.backpack),"other player's actual Bronze Watch fixture");
            check(glass.collect(a.belongings.backpack)&&other.collect(b.belongings.backpack),"two native hourglass fixtures");
            check(ringProjection(r,a,glass).hourglassCharge==-1,"unidentified charge not disclosed");
            act(r,b,Kind.EQUIP_ITEM,handle(r,a,glass),CoopEquipment.ARTIFACT,false);
            act(r,a,Kind.HOURGLASS_FREEZE,handle(r,a,glass),0,false);
            equip(r,a,glass,CoopEquipment.ARTIFACT);
            equip(r,b,other,CoopEquipment.MISC);
            check(glass.isIdentified()&&a.buff(TimekeepersHourglass.hourglassRecharge.class)!=null
                    &&b.buff(TimekeepersHourglass.hourglassRecharge.class)!=null&&glass.coopChargeCap()==7,
                    "actual overlapping native passive actors");
            act(r,b,Kind.HOURGLASS_FREEZE,handle(r,a,glass),0,false);
            Buff immune=Buff.affect(a,MagicImmune.class,10);
            act(r,a,Kind.HOURGLASS_FREEZE,handle(r,a,glass),0,false);immune.detach();
            int cell=CoopContainerSmoke.emptyAdjacent(r,a);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP,r.floor);
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap();
            r.floor.setTrap(trap,cell).reveal();
            CoopFirstShopSmoke.untilDue(r,a);
            float now=Actor.absoluteTime()+a.cooldown(),mateTime=Actor.absoluteTime()+b.cooldown();
            long mateCount=b.actionSpendCount();
            int old=handle(r,a,glass);
            act(r,a,Kind.HOURGLASS_FREEZE,old,0,true);
            TimekeepersHourglass.timeFreeze freeze=a.buff(TimekeepersHourglass.timeFreeze.class);
            check(freeze!=null&&Math.abs(freeze.remainingTurns()-21)<.001f&&glass.coopCharge()==6
                    &&b.buff(TimekeepersHourglass.timeFreeze.class)==null&&other.coopCharge()==5,
                    "owner TIME_SAND true native 21 actions, partner watch not applied");
            check(Actor.absoluteTime()==now&&Math.abs(Actor.absoluteTime()+b.cooldown()-mateTime)<.001f
                    &&a.cooldown()==0&&r.party.inputs().mode()==com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.COMBAT
                    &&r.driver.recovery(who)==null,"freeze activates instantly, disables exploration alignment");
            check(ringProjection(r,a,glass).hourglassStopAllowed&&!ringProjection(r,a,glass).hourglassFreezeAllowed,"only exact stop option available");
            boolean detail=false;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(a).rows)
                if(row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME&&Math.abs(row.turns-21)<.001f)detail=true;
            check(detail,"private native full remaining frozen actions");
            act(r,a,Kind.HOURGLASS_STOP,old,0,false);
            act(r,a,Kind.CELL,cell,0,true);
            check(a.pos==cell&&trap.active&&Math.abs(freeze.remainingTurns()-20)<.001f
                    &&Actor.absoluteTime()==now&&b.actionSpendCount()==mateCount&&Math.abs(Actor.absoluteTime()+b.cooldown()-mateTime)<.001f,
                    "native time-freeze step moves only owner; original trap delayed without world time");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            r.close();check(trap.active,"closing saved room must not activate deferred pressure");
            System.out.println("PASS actual native Hourglass owner-specific talent and watch, instant freeze, zero world-time movement and delayed trap seat="+who);
        }
    }
    private static void advanceDuringStasis(CoopGeneratedRun r,Hero sleeping,Hero awake){
        for(int i=0;i<2000;i++){
            if(sleeping.buff(TimekeepersHourglass.timeStasis.class)==null)return;
            Actor due=r.driver.due();
            if(due==awake&&r.driver.recovery(r.party.slotOf(awake))==null){
                CoopItemTransferSmoke.act(r,awake,Kind.WAIT,-1,0,true);
                return;
            }
            // The stasis actor's original paralysis tick never needs input.
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"native automatic recovery/stasis tick");
        }
        throw new AssertionError("awake player's decision boundary");
    }
    private static void stasisMode(int who,String[] args)throws Exception{
        if(args[1].equals("stasis-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                com.watabou.utils.Bundle saved=store.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                    TimekeepersHourglass glass=(TimekeepersHourglass)a.belongings.artifact;
                    TimekeepersHourglass.timeStasis stasis=a.buff(TimekeepersHourglass.timeStasis.class);
                    check(stasis!=null&&a.paralysed==1&&a.invisible==1&&b.paralysed==0
                            &&glass.coopCharge()==saved.getInt("test_charge")
                            &&Math.abs(stasis.remainingTurns()-saved.getFloat("test_remaining"))<.001f
                            &&Actor.absoluteTime()==saved.getFloat("test_time"),"exact restored schedule, stasis counters and charge without repaying");
                    float end=Actor.absoluteTime()+stasis.remainingTurns();
                    int pos=a.pos;long before=b.actionSpendCount();
                    for(int i=0;a.buff(TimekeepersHourglass.timeStasis.class)!=null;i++){
                        check(i<100,"original stasis expires");
                        advanceDuringStasis(r,a,b);
                    }
                    check(a.pos==pos&&a.paralysed==0&&a.invisible==0&&Actor.absoluteTime()==end
                            &&b.actionSpendCount()>before,"native expiration restores movement, partner acted, exact deadline");
                    act(r,a,Kind.WAIT,-1,0,true);
                    check(glass.coopFreezeAllowed(a),"original hourglass available after stasis");
                    TimekeepersHourglass.sandBag last=new TimekeepersHourglass.sandBag();
                    check(r.floor.heaps.get(a.pos)==null,"free upgrade fixture");
                    r.floor.drop(last,a.pos);glass.cursed=true;
                    act(r,a,Kind.PICKUP_ITEM,ground(r,a.pos),0,false);
                    check(glass.level()==1&&r.floor.heaps.get(a.pos).peek()==last,"cursed glass cannot consume upgrade");
                    glass.cursed=false;glass.upgrade(4);
                    act(r,a,Kind.PICKUP_ITEM,ground(r,a.pos),0,false);
                    check(glass.level()==5&&glass.coopChargeCap()==10&&r.floor.heaps.get(a.pos).peek()==last,"max-level glass cannot consume or exceed cap");
                    System.out.println("PASS fresh JVM native stasis exact schedule and counters, no repeated cost, partner turns, expiry seat="+who);
                }
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            TimekeepersHourglass glass=new TimekeepersHourglass();glass.identify(false);
            check(glass.collect(a.belongings.backpack),"physical artifact fixture");
            BronzeWatch watch=new BronzeWatch();watch.identify(false);
            check(watch.collect(b.belongings.backpack),"partner watch fixture");
            Talent replaced=a.talents.get(2).keySet().iterator().next();
            a.metamorphedTalents.put(replaced,Talent.TIME_SAND);
            a.talents.get(2).remove(replaced);a.talents.get(2).put(Talent.TIME_SAND,2);
            // Actual ground upgrade, wrong holder blocked and source preserved.
            int cell=b.pos;
            check(r.floor.heaps.get(cell)==null,"initial ground free");
            TimekeepersHourglass.sandBag sand=new TimekeepersHourglass.sandBag();
            r.floor.drop(sand,cell);
            int sandHandle=ground(r,cell);
            act(r,b,Kind.PICKUP_ITEM,sandHandle,0,false);
            check(r.floor.heaps.get(cell).peek()==sand&&glass.level()==0,"nonowner cannot consume sandbag");
            CoopFirstShopSmoke.moveFixture(r,b,CoopContainerSmoke.emptyAdjacent(r,b));
            CoopFirstShopSmoke.moveFixture(r,a,cell);
            int old=handle(r,a,glass);
            act(r,a,Kind.PICKUP_ITEM,ground(r,cell),0,true);
            check(r.floor.heaps.get(cell)==null&&glass.level()==1&&glass.coopChargeCap()==6&&glass.coopCharge()==5
                    &&glass.sandBags==1&&handle(r,a,glass)!=old,"actual native sandbag changes only same owner's artifact and cap");
            act(r,a,Kind.HOURGLASS_STASIS,handle(r,a,glass),0,false);
            equip(r,a,glass,CoopEquipment.ARTIFACT);
            act(r,b,Kind.HOURGLASS_STASIS,handle(r,a,glass),0,false);
            Buff immunity=Buff.affect(a,MagicImmune.class,10);
            act(r,a,Kind.HOURGLASS_STASIS,handle(r,a,glass),0,false);immunity.detach();
            CoopFirstShopSmoke.untilDue(r,a);
            Buff.affect(a,Invisibility.class,40);Buff.affect(b,Invisibility.class,40);
            float now=Actor.absoluteTime()+a.cooldown();int pos=a.pos,hp=a.HP,mateInvisible=b.invisible;
            act(r,a,Kind.HOURGLASS_STASIS,handle(r,a,glass),0,true);
            TimekeepersHourglass.timeStasis stasis=a.buff(TimekeepersHourglass.timeStasis.class);
            check(stasis!=null&&stasis.remainingTurns()==20&&glass.coopCharge()==3&&a.paralysed==1&&a.invisible==1
                    &&b.invisible==mateInvisible&&b.paralysed==0&&Actor.absoluteTime()==now
                    &&r.party.inputs().mode()==com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.COMBAT,
                    "native owner talent, partner watch ignored, two charges, personal paralysis and zero activation cost");
            a.damage(6,new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat(),DamageTag.PHYSICAL);
            Buff.affect(a,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class);
            check(a.HP==hp&&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class)==null,"native stasis damage and negative effects rejected");
            check(!r.party.inputs().submit(who,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.WAIT,-1,0),"stasis owner input denied at boundary");
            long count=b.actionSpendCount();
            for(int i=0;i<4;i++)advanceDuringStasis(r,a,b);
            check(b.actionSpendCount()>=count+4&&a.pos==pos&&Actor.absoluteTime()>now&&stasis.remainingTurns()<20
                    &&stasis.remainingTurns()>0,"actual independent partner advancement while stasis remains");
            com.watabou.utils.Bundle saved=r.checkpoint();
            saved.put("test_charge",glass.coopCharge());saved.put("test_remaining",stasis.remainingTurns());saved.put("test_time",Actor.absoluteTime());
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(saved);}
            System.out.println("PASS native stasis owner immunity and partner ticks, native sandbag pickup and private handle seat="+who);
        }
    }
    private static void hornMode(int who,String[] args)throws Exception{
        if(args[1].equals("horn-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                HornOfPlenty h=(HornOfPlenty)a.belongings.artifact,m=(HornOfPlenty)b.belongings.misc;
                check(h.level()==4&&h.coopCharge()==6&&h.coopStoredEnergy()==150&&m.level()==2&&m.coopCharge()==3
                        &&a.buff(HornOfPlenty.hornRecharge.class)!=null&&b.buff(HornOfPlenty.hornRecharge.class)!=null,"exact owner meter and native passive restore");
                SmallRation food=a.belongings.getItem(SmallRation.class);
                check(food.quantity()==1,"physical remaining food");
                act(r,a,Kind.HORN_FEED,handle(r,a,h),handle(r,a,food),true);
                check(h.level()==5&&h.coopStoredEnergy()==0&&h.coopCharge()==6&&m.level()==2&&a.belongings.getItem(SmallRation.class)==null,"second portion completes actual native upgrade only for owner");
                h.charge(a,2);check(h.coopCharge()==7&&m.coopCharge()==3,"exact fractional charge restored");
                SmallRation extra=new SmallRation();check(extra.collect(a.belongings.backpack),"max horn fixture");
                h.level(10);
                act(r,a,Kind.HORN_FEED,handle(r,a,h),handle(r,a,extra),false);
                check(extra.quantity()==1&&h.level()==10,"max-level feed rejected");
                h.cursed=true;
                check(ringProjection(r,a,h).hornCharge==7&&ringProjection(r,a,h).hornMealCharges>0&&!ringProjection(r,a,h).hornFeedAllowed,"native curse permits existing food, blocks feeding");
                java.util.LinkedHashMap<Talent,Integer> meal=a.talents.get(1);
                meal.put(Talent.IRON_STOMACH,1);
                check(a.hasTalent(Talent.IRON_STOMACH),"meal talent fixture");
                CoopFirstShopSmoke.untilDue(r,a);
                float t=Actor.absoluteTime()+a.cooldown(),mt=Actor.absoluteTime()+b.cooldown();
                act(r,a,Kind.HORN_SNACK,handle(r,a,h),0,true);
                check(h.coopCharge()==6&&m.coopCharge()==3&&Math.abs(Actor.absoluteTime()+a.cooldown()-t-1)<.001f
                        &&Math.abs(Actor.absoluteTime()+b.cooldown()-mt)<.001f,"native meal talent reduces own action cost; existing cursed charge can be used");
                meal.remove(Talent.IRON_STOMACH);
                System.out.println("PASS fresh JVM Horn meter, partial food upgrade and independent passive seat="+who);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            HornOfPlenty h=new HornOfPlenty(),m=new HornOfPlenty();
            h.level(4);m.level(2);m.identify(false);
            check(h.collect(a.belongings.backpack)&&m.collect(b.belongings.backpack),"two physical fixtures");
            check(ringProjection(r,a,h).hornCharge==-1,"unknown horn charge not projected");
            equip(r,a,h,CoopEquipment.ARTIFACT);equip(r,b,m,CoopEquipment.MISC);
            check(h.isIdentified()&&m.isIdentified()&&h.coopChargeCap()==7&&m.coopChargeCap()==6,"native equipped cap");
            a.earnExp(a.maxExp()/2,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class);
            check(h.coopCharge()==1&&m.coopCharge()==0,"actual XP fills only earned native horn");
            h.charge(b,100);check(h.coopCharge()==1,"foreign charge rejected");
            h.charge(a,100);m.charge(b,100);
            check(h.coopCharge()==7&&m.coopCharge()==6,"native cap");
            SmallRation food=new SmallRation(),other=new SmallRation();food.quantity(2);
            check(food.collect(a.belongings.backpack)&&other.collect(b.belongings.backpack),"physical ration stacks");
            act(r,b,Kind.HORN_SNACK,handle(r,a,h),0,false);
            act(r,a,Kind.HORN_FEED,handle(r,a,h),handle(r,b,other),false);
            Buff immunity=Buff.affect(a,MagicImmune.class,10);
            act(r,a,Kind.HORN_SNACK,handle(r,a,h),0,false);immunity.detach();
            CoopFirstShopSmoke.untilDue(r,a);
            Hunger own=Buff.affect(a,Hunger.class),mate=Buff.affect(b,Hunger.class);
            own.affectHunger(own.hunger()-270,true);mate.affectHunger(mate.hunger()-270,true);
            int aHunger=own.hunger(),bHunger=mate.hunger(),old=handle(r,a,h);
            int eaten=com.shatteredpixel.shatteredpixeldungeon.Statistics.foodEaten;
            float aTime=Actor.absoluteTime()+a.cooldown(),bTime=Actor.absoluteTime()+b.cooldown();
            act(r,a,Kind.HORN_SNACK,old,0,true);
            check(h.coopCharge()==6&&m.coopCharge()==6&&own.hunger()==aHunger-90&&mate.hunger()==bHunger
                    &&com.shatteredpixel.shatteredpixeldungeon.Statistics.foodEaten==eaten+1,"native snack owner hunger and one charge: "+own.hunger()+"/"+aHunger);
            check(Math.abs(Actor.absoluteTime()+a.cooldown()-aTime-Food.TIME_TO_EAT)<.001f
                    &&Math.abs(Actor.absoluteTime()+b.cooldown()-bTime)<.001f&&r.driver.recovery(who)!=null
                    &&r.driver.recovery(who).kind==Kind.HORN_SNACK,"native three-turn owner-only recovery");
            act(r,a,Kind.HORN_SNACK,old,0,false);
            CoopFirstShopSmoke.untilDue(r,b);
            mate.affectHunger(mate.hunger()-270,true);
            check(m.coopMealCharges(b)==3,"native meal derives actual owner appetite");
            act(r,b,Kind.HORN_EAT,handle(r,b,m),0,true);
            check(m.coopCharge()==3&&h.coopCharge()==6,"partner's full meal consumes own three charges");
            h.cursed=true;
            act(r,a,Kind.HORN_FEED,handle(r,a,h),handle(r,a,food),false);
            check(food.quantity()==2&&h.level()==4,"cursed feed cannot consume ration");
            h.cursed=false;
            int ration=handle(r,a,food),horn=handle(r,a,h);
            act(r,a,Kind.HORN_FEED,horn,ration,true);
            check(food.quantity()==1&&h.level()==4&&h.coopStoredEnergy()==150&&m.coopStoredEnergy()==0
                    &&h.coopCharge()==6&&com.shatteredpixel.shatteredpixeldungeon.Statistics.foodEaten==eaten+2,"actual detached half-ration upgrades, not eaten or duplicated");
            act(r,a,Kind.HORN_FEED,handle(r,a,h),ration,false);
            h.charge(a,2);check(h.coopCharge()==6,"half native charge remains partial");
            r.party.refreshVision();
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native Horn actual owner XP, snack, full meal, feed, three-turn recovery, immunity/curse/stale/foreign rejection seat="+who);
        }
    }
    public static void main(String[] args)throws Exception {
        int who=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-equip-"),"0.3.2fix1",1006);
        if(args.length>1){if(args[1].startsWith("horn-"))hornMode(who,args);else if(args[1].startsWith("stasis-"))stasisMode(who,args);else if(args[1].startsWith("hourglass-"))hourglassMode(who,args);else if(args[1].startsWith("cape-"))capeMode(who,args);else if(args[1].startsWith("chalice-"))chaliceMode(who,args);else if(args[1].startsWith("wealth-"))wealthMode(who,args);else if(args[1].startsWith("rings-"))ringMode(who,args);else if(args[1].startsWith("brawl-"))brawlMode(who,args);else sealMode(who,args);return;}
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
            forceArcana(r,a,b);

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

    /** Native Princess ring fixture; production tests also start the original class. */
    public static final class PrincessRingSmoke {
        public static void fixture(CoopGeneratedRun r,int slot){
            CoopTransitionSmoke.clearThreats(r);
            int center=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[slot],center-1);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[1-slot],center+1);
            for(Hero h:r.party.heroes()){
                if(h.heroClass!=HeroClass.PRINCESS){
                    h.heroClass=HeroClass.PRINCESS;h.talents.clear();Talent.initClassTalents(h);
                    RingOfKing ring=new RingOfKing();ring.identify(false);
                    h.belongings.ring=ring;ring.activate(h);
                    check(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString().identify(false).collect(h.belongings.backpack),"native class starter rune");
                }
                h.upLevel(h==r.party.heroes()[slot]?10:5);
            }
            r.party.refreshVision();
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString rune(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString.class);
        }
        static int spent(Hero h){return count(h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString.RuneString1.class);}
        private static void throwRecover(CoopGeneratedRun r,Hero owner,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon missile){
            int original=owner.pos,cell=-1;
            for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=owner.pos+delta;
                if(r.floor.insideMap(c)&&Actor.findChar(c)==null&&r.floor.heaps.get(c)==null&&missile.coopCanThrow(owner,c)){cell=c;break;}
            }
            check(cell>=0,"safe native physical projectile target");
            CoopMissileSmoke.fire(r,owner,missile,cell,true);
            check(!owner.belongings.contains(missile)&&r.floor.heaps.get(cell).peek()==missile,"native physical royal rune thrown to ground");
            CoopFirstShopSmoke.moveFixture(r,owner,cell);
            act(r,owner,Kind.PICKUP_ITEM,ground(r,cell),0,true);
            check(owner.belongings.contains(missile),"same physical royal rune picked up");
            CoopFirstShopSmoke.moveFixture(r,owner,original);r.party.refreshVision();
        }
        static void verifyRune(CoopGeneratedRun r,Hero h,Hero other,boolean glyph){
            RingOfKing king=h.belongings.getItem(RingOfKing.class),peer=other.belongings.getItem(RingOfKing.class);
            check(king.level()==h.lvl/5&&peer.level()==other.lvl/5&&king.level()!=peer.level(),"native ring uses distinct actual owner's level");
            check(king.truelevel()==h.lvl*2/5&&peer.truelevel()==other.lvl*2/5,"native scaling differs by owner");
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString source=rune(h);throwRecover(r,h,source);int old=handle(r,h,source),target=handle(r,h,king),foreign=handle(r,other,peer),foreignSource=handle(r,other,rune(other));
            Kind action=glyph?Kind.ROYAL_RUNE_GLYPH:Kind.ROYAL_RUNE_ENCHANT;
            act(r,h,action,old,foreign,false);
            act(r,h,action,foreignSource,target,false);
            check(rune(h)==source&&rune(other)!=null&&spent(h)==0,"invalid selection cannot spend the source");
            act(r,h,action,old,target,true);
            check(h.cooldown()==1f&&rune(h)==null&&spent(h)==1&&rune(other)!=null&&spent(other)==0,"native one-turn exact spent physical rune, peer unchanged");
            check((glyph?king.glyph!=null&&king.enchantment==null:king.enchantment!=null&&king.glyph==null)&&peer.enchantment==null&&peer.glyph==null,"native selected branch only");
            check(r.driver.journal().snapshot(r.party.slotOf(h)).event.targetId==-1,"private source/target are not in event receipt");
            check(r.driver.recovery(r.party.slotOf(h))!=null&&r.driver.recovery(r.party.slotOf(h)).kind==action,"native one-turn recovery communicated to partner");
            act(r,h,action,old,target,false);
            throwRecover(r,h,h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString.RuneString1.class));
            if(glyph){
                check(h.glyphLevel(king.glyph.getClass())==king.truelevel()
                        &&h.belongings.armor.hasGlyph(king.glyph.getClass(),h)&&!other.belongings.armor.hasGlyph(king.glyph.getClass(),other),"native owner glyph lookup and scaling");
            }else{
                Weapon w=(Weapon)h.belongings.weapon,p=(Weapon)other.belongings.weapon;
                check(w.hasEnchant(king.enchantment.getClass(),h)&&!p.hasEnchant(king.enchantment.getClass(),other),"native owner enchantment lookup");
                check(king.getWeapon().level()==king.truelevel(),"native ring weapon projection uses actual owner's level");
            }
            CoopWorldJournal.InventoryItem row=ringProjection(r,h,king);
            check(row.royalRuneTarget&&!row.royalRuneDetails.isEmpty()&&row.displayedLevel==h.lvl/5,"private native owner ring projection");
            check(!peer.coopRuneTarget(h)&&king.coopRuneDetails(other).isEmpty(),"foreign ring target/description rejected");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean glyph=args[1].equals("glyph"),actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-princess-ring-"),"0.3.2fix1",1006);
            if("write".equals(args[2])){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.PRINCESS:HeroClass.MAGE,actual?HeroClass.PRINCESS:HeroClass.MAGE)){
                    fixture(r,slot);Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
                    verifyRune(r,h,other,glyph);
                    RingOfKing king=h.belongings.getItem(RingOfKing.class),peer=other.belongings.getItem(RingOfKing.class);
                    act(r,h,Kind.UPGRADE_TALENT,Talent.MORE_RING.ordinal()+1,0,true);
                    check(h.belongings.artifact==king&&h.belongings.ring==null&&other.belongings.ring==peer&&other.pointsInTalent(Talent.MORE_RING)==0,"native MORE_RING rank one moves exact ring to owner's artifact slot");
                    remove(r,h,king);
                    equip(r,h,king,CoopEquipment.ARTIFACT);
                    act(r,h,Kind.UPGRADE_TALENT,Talent.ROYAL_MEAL.ordinal()+1,0,true);
                    int oldLevel=king.truelevel(),otherLevel=peer.truelevel();
                    Item food=h.belongings.getItem(Food.class);
                    check(food!=null,"native starter food");
                    act(r,h,Kind.EAT_RATION,handle(r,h,food),0,true);
                    check(h.buff(Talent.RoyalMeal.class)!=null&&other.buff(Talent.RoyalMeal.class)==null
                            &&king.truelevel()==oldLevel+2&&peer.truelevel()==otherLevel,"native independent royal meal boost");
                    // The production gate remains closed. A fixture checkpoint restores the physical
                    // ring in its shared normal slot while diagnostic native class checkpoints preserve talents.
                    if(!actual){
                        remove(r,h,king);equip(r,h,king,CoopEquipment.RING);
                        for(Hero hero:r.party.heroes()){hero.heroClass=HeroClass.MAGE;hero.talents.clear();Talent.initClassTalents(hero);}
                    }
                    com.watabou.utils.Bundle state=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    proof.put("glyph",glyph);proof.put("effect",glyph?king.glyph.getClass().getName():king.enchantment.getClass().getName());
                    proof.put("level",king.truelevel());proof.put("slot",CoopEquipment.slot(h,king));state.put("princessProof",proof);
                    try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){st.write(state);}
                    System.out.println("PASS royal ring native exact rune, branch, actor time, permissions, equipment and food seat="+slot+" glyph="+glyph+" actual="+actual);
                }
            }else try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle state=st.read();com.watabou.utils.Bundle proof=state.getBundle("princessProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
                    RingOfKing king=h.belongings.getItem(RingOfKing.class),peer=other.belongings.getItem(RingOfKing.class);
                    check(king!=null&&peer!=null&&king.truelevel()==proof.getInt("level")&&CoopEquipment.slot(h,king)==proof.getInt("slot"),"restored distinct ring owner progression and slot");
                    check(glyph?king.glyph.getClass().getName().equals(proof.getString("effect")):king.enchantment.getClass().getName().equals(proof.getString("effect")),"restored exact native inscription");
                    check(rune(h)==null&&spent(h)==1&&rune(other)!=null&&spent(other)==0,"restored physical source conversion");
                    if(actual)check(h.heroClass==HeroClass.PRINCESS&&h.pointsInTalent(Talent.MORE_RING)==1&&h.pointsInTalent(Talent.ROYAL_MEAL)==1,"restored true class talents");
                    System.out.println("PASS fresh JVM exact royal ring and owner state seat="+slot+" glyph="+glyph+" actual="+actual);
                }
            }
        }
    }
    /** The complete native conversion and consumption chain, without making
     * the original Princess class in focused fixtures. */
    public static final class PrincessRuneExpertSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink> BLINK=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment> ENCHANT=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition> INTUITION=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition.class;
        public static void fixture(CoopGeneratedRun r,int slot){
            PrincessRingSmoke.fixture(r,slot);
            for(Hero h:r.party.heroes())check(new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink().quantity(3).collect(h.belongings.backpack),"physical owner stone stack");
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=8;
        }
        private static int quote(CoopGeneratedRun r,Hero h,Item stone){
            int id=handle(r,h,stone);
            for(CoopWorldJournal.InventoryItem item:r.driver.journal().snapshot(r.party.slotOf(h)).inventory)
                if(item.handle==id)return item.royalStoneCost;
            throw new AssertionError("missing native stone quote");
        }
        private static void frames(CoopGeneratedRun r){
            for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
        }
        private static void transform(CoopGeneratedRun r,int slot,int rank,boolean saving){
            fixture(r,slot);Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink stone=h.belongings.getItem(BLINK),peer=mate.belongings.getItem(BLINK);
            int talent=Talent.RUNE_EXPERT.ordinal()+1;
            for(int n=0;n<rank;n++)act(r,h,Kind.UPGRADE_TALENT,talent,n,true);
            int cost=8-2*rank;
            check(h.pointsInTalent(Talent.RUNE_EXPERT)==rank&&mate.pointsInTalent(Talent.RUNE_EXPERT)==0,"actual isolated native talent rank");
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=cost-1;
            int old=handle(r,h,stone);
            check(quote(r,h,stone)==-1,"insufficient shared energy hides action");
            act(r,h,Kind.ROYAL_RUNE_TRANSFORM,old,cost,false);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=cost*2+1;
            check(quote(r,h,stone)==cost&&quote(r,mate,peer)==(cost*2+1>=8?8:-1),"both prices reflect actual selecting owner only");
            com.badlogic.gdx.utils.JsonValue invalid=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot)));
            for(com.badlogic.gdx.utils.JsonValue row:invalid.get("inventory"))if(row.getInt("handle")==old){
                row.remove("royalStoneCost");row.addChild("royalStoneCost",new com.badlogic.gdx.utils.JsonValue(cost==4?6L:4L));
            }
            boolean rejected=false;
            try{CoopNativeClient.validateFrame(invalid,slot);}catch(IllegalArgumentException e){rejected=true;}
            check(rejected,"forged private rune conversion quote rejected by client");
            act(r,h,Kind.ROYAL_RUNE_TRANSFORM,handle(r,mate,peer),cost,false);
            act(r,h,Kind.ROYAL_RUNE_TRANSFORM,old,cost+2,false);
            Buff.affect(h,MagicImmune.class);
            act(r,h,Kind.ROYAL_RUNE_TRANSFORM,old,cost,false);
            Buff.detach(h,MagicImmune.class);
            check(stone.quantity()==3&&peer.quantity()==3&&count(h,ENCHANT)==0
                    &&com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy==cost*2+1,"invalid actions do not spend physical unit or energy");
            CoopConsumableSmoke.waitDue(r,h);
            float now=Actor.absoluteTime()+h.cooldown(),otherTime=Actor.absoluteTime()+mate.cooldown();
            act(r,h,Kind.ROYAL_RUNE_TRANSFORM,old,cost,true);
            check(stone.quantity()==2&&peer.quantity()==3&&count(h,ENCHANT)==1&&count(mate,ENCHANT)==0
                    &&com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy==cost+1,"native single-unit output and shared exact consumption");
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot),b=r.driver.journal().snapshot(1-slot);
            check(f.energy==cost+1&&b.energy==f.energy&&f.event.targetId==-1&&b.event.targetId==-1
                    &&Math.abs(f.player(slot).recoveryEnd-now-1)<.001f&&Math.abs(Actor.absoluteTime()+mate.cooldown()-otherTime)<.001f,"same team energy, private source, native owner turn only");
            act(r,h,Kind.ROYAL_RUNE_TRANSFORM,old,cost,false);
            if(saving)act(r,h,Kind.ROYAL_RUNE_TRANSFORM,handle(r,h,stone),cost,true);
            RingOfKing own=h.belongings.getItem(RingOfKing.class),other=mate.belongings.getItem(RingOfKing.class);
            Item output=h.belongings.getItem(ENCHANT);
            check(output!=null&&((com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment)output).coopRingRuneAllowed(h),"real output can be used on royal ring");
            int source=handle(r,h,output);
            act(r,h,Kind.ROYAL_RUNE_ENCHANT,source,handle(r,mate,other),false);
            act(r,h,Kind.ROYAL_RUNE_ENCHANT,source,handle(r,h,own),true);
            check(count(h,ENCHANT)==(saving?1:0)&&own.enchantment!=null&&own.glyph==null
                    &&other.enchantment==null&&PrincessRingSmoke.spent(h)==0
                    &&h.cooldown()==1&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy==(saving?1:cost+1),"native physical enchantment stone consumed with no fake spent rune");
            frames(r);check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero==r.party.heroes()[0],"never replace primary Hero alias");
        }
        private static void metaRecipe(CoopGeneratedRun r,int slot){
            CoopChainsSmoke.AlchemySmoke.fixture(r,slot);
            Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            // Native class source rank before metamorph; the actual selector
            // changes the stored layout, not a synthesized recipe output.
            h.upLevel(10);
            Talent old=slot==0?Talent.IRON_STOMACH:Talent.ENERGIZING_MEAL;
            check(h.talents.get(1).containsKey(old),"native source tier");
            h.talents.get(1).put(old,2);
            Item source=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis();
            check(source.collect(h.belongings.backpack),"actual metamorph source");
            int code=CoopMetamorph.encode(2,old.ordinal()+1,Talent.TalentType.RESOURCE.ordinal());
            // Choose a deterministic native weighted draw containing RUNE_EXPERT.
            long seed=1;
            java.util.HashSet<Talent> excluded=new java.util.HashSet<>();
            for(java.util.Map<Talent,Integer> row:h.talents)excluded.addAll(row.keySet());
            for(;seed<4096;seed++){
                java.util.ArrayList<Talent> pool=Talent.metamorphCandidatePool(2,Talent.TalentType.RESOURCE,excluded,6);
                pool.removeIf(t->!CoopMetamorph.safe(t)||t.maxPoints()<2);
                com.watabou.utils.Random.pushGenerator(seed);
                java.util.HashSet<Talent> picked=new java.util.HashSet<>();
                try{
                    com.watabou.utils.Random.Int(10);com.watabou.utils.Random.Int(2);
                    while(picked.size()<4&&!pool.isEmpty()){Talent t=com.watabou.utils.Random.element(pool);pool.remove(t);picked.add(t);}
                }finally{com.watabou.utils.Random.popGenerator();}
                if(picked.contains(Talent.RUNE_EXPERT))break;
            }
            check(seed<4096,"deterministic native weighted rune expert draw exists");
            CoopConsumableSmoke.waitDue(r,h);
            int handle=handle(r,h,source);
            com.watabou.utils.Random.pushGenerator(seed);
            try{act(r,h,Kind.READ_TARGET_SCROLL,handle,code,true);}finally{com.watabou.utils.Random.popGenerator();}
            CoopMetamorph.Selection s=r.party.pendingMetamorph(h);
            check(s!=null&&java.util.Arrays.stream(s.choices).anyMatch(t->t==Talent.RUNE_EXPERT.ordinal()+1),"RUNE_EXPERT in actual native resource-weighted candidate draw");
            act(r,h,Kind.RESOLVE_PENDING_SCROLL,Talent.RUNE_EXPERT.ordinal()+1,r.party.pendingReadToken(h),true);
            check(h.pointsInTalent(Talent.RUNE_EXPERT)==2&&h.metamorphedTalents.get(old)==Talent.RUNE_EXPERT&&mate.pointsInTalent(Talent.RUNE_EXPERT)==0,"actual metamorph rank retained");
            Item scroll=new ScrollOfIdentify(),other=new ScrollOfIdentify();
            check(scroll.collect(h.belongings.backpack)&&other.collect(mate.belongings.backpack),"physical recipe input");
            act(r,h,Kind.ALCHEMY_CRAFT,handle(r,h,scroll),3,true);
            act(r,mate,Kind.ALCHEMY_CRAFT,handle(r,mate,other),3,true);
            check(count(h,INTUITION)==4&&count(mate,INTUITION)==2
                    &&com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy==0,"native non-princess +rank extra output scoped to recipe owner");
            frames(r);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];int rank=Integer.parseInt(args[2]);boolean actual=args.length>4&&"actual".equals(args[4]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rune-expert-"),"0.3.2fix1",1006);
            if(mode.equals("read")||mode.equals("meta-read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
                    if(mode.equals("meta-read")){
                        check(h.pointsInTalent(Talent.RUNE_EXPERT)==2&&mate.pointsInTalent(Talent.RUNE_EXPERT)==0
                            &&count(h,INTUITION)==4&&count(mate,INTUITION)==2,"actual persisted metamorph and extra recipe output");
                    }else{
                        check(count(h,BLINK)==1&&count(mate,BLINK)==3&&count(h,ENCHANT)==1&&count(mate,ENCHANT)==0
                                &&com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy==1
                                &&(!actual||h.heroClass==HeroClass.PRINCESS&&mate.heroClass==HeroClass.PRINCESS&&h.pointsInTalent(Talent.RUNE_EXPERT)==rank&&mate.pointsInTalent(Talent.RUNE_EXPERT)==0)
                                &&h.belongings.getItem(RingOfKing.class).enchantment!=null&&mate.belongings.getItem(RingOfKing.class).enchantment==null,
                                "restored exact physical conversion, ring effect and shared cost with exact native owner progression");
                    }
                    frames(r);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&!mode.startsWith("meta")?HeroClass.PRINCESS:HeroClass.WARRIOR,actual&&!mode.startsWith("meta")?HeroClass.PRINCESS:HeroClass.MAGE)){
                if(mode.equals("meta")||mode.equals("meta-write"))metaRecipe(r,slot);
                else transform(r,slot,rank,mode.equals("write"));
                if(mode.equals("write")||mode.equals("meta-write")){
                    if(mode.equals("write")&&!actual)for(Hero h:r.party.heroes()){
                        h.heroClass=HeroClass.MAGE;h.talents.clear();Talent.initClassTalents(h);
                    }
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                }
            }
            System.out.println("PASS native Rune Expert "+mode+" seat="+slot+" rank="+rank+" actual="+actual);
        }
    }

    public static final class StoneEnchantSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment> STONE=
                com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.class;
        public static void fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            for(Hero h:r.party.heroes()){
                Weapon weapon=new Shortsword();weapon.level(3);weapon.identify();
                weapon.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting());
                Armor armor=new LeatherArmor();armor.level(2);armor.identify();armor.inscribe(new Obfuscation());
                check(weapon.collect(h.belongings.backpack)&&armor.collect(h.belongings.backpack)
                        &&new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment().quantity(3).collect(h.belongings.backpack)
                        &&new RingOfHaste().identify().collect(h.belongings.backpack),"physical individual ordinary enchantment fixtures");
                h.belongings.armor.identify();
                h.belongings.armor.inscribe(new Obfuscation());
            }
            r.party.refreshVision();
        }
        private static CoopWorldJournal.InventoryItem row(CoopGeneratedRun r,Hero owner,Item item){
            int id=handle(r,owner,item);
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(r.party.slotOf(owner)).inventory)
                if(row.handle==id)return row;
            throw new AssertionError("private equipment row");
        }
        private static void frames(CoopGeneratedRun r){
            for(int k=0;k<2;k++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(k),true,r.party.inputs().lastSequence(k))),k);
        }
        private static void malformed(CoopGeneratedRun r,int seat,int id,String field,com.badlogic.gdx.utils.JsonValue value){
            com.badlogic.gdx.utils.JsonValue f=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(seat),true,r.party.inputs().lastSequence(seat)));
            for(com.badlogic.gdx.utils.JsonValue row:f.get("inventory"))if(row.getInt("handle")==id){
                row.remove(field);row.addChild(field,value);
            }
            boolean rejected=false;
            try{CoopNativeClient.validateFrame(f,seat);}catch(IllegalArgumentException expected){rejected=true;}
            check(rejected,"malformed ordinary stone permission rejected "+field);
        }
        private static void live(CoopGeneratedRun r,int seat){
            fixture(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Weapon weapon=h.belongings.getItem(Shortsword.class),peerW=peer.belongings.getItem(Shortsword.class);
            Armor armor=h.belongings.getItem(LeatherArmor.class),peerA=peer.belongings.getItem(LeatherArmor.class);
            Armor equipped=h.belongings.armor;
            Item stone=h.belongings.getItem(STONE),foreign=peer.belongings.getItem(STONE),ring=h.belongings.getItem(RingOfHaste.class);
            equip(r,h,weapon,CoopEquipment.PRIMARY);
            check(row(r,h,stone).stoneEnchantAllowed&&row(r,h,weapon).stoneEnchantTarget
                    &&row(r,h,armor).stoneEnchantTarget&&row(r,h,equipped).stoneEnchantTarget
                    &&!row(r,h,ring).stoneEnchantTarget&&!row(r,h,stone).stoneEnchantTarget,"private source and own equipped/bag choices");
            frames(r);
            malformed(r,seat,handle(r,h,ring),"stoneEnchantAllowed",new com.badlogic.gdx.utils.JsonValue(true));
            malformed(r,seat,handle(r,h,ring),"stoneEnchantTarget",new com.badlogic.gdx.utils.JsonValue(true));
            malformed(r,seat,handle(r,h,stone),"stoneEnchantDetails",new com.badlogic.gdx.utils.JsonValue("forged"));
            int sid=handle(r,h,stone),wid=handle(r,h,weapon),aid=handle(r,h,armor),foreignW=handle(r,peer,peerW);
            act(r,h,Kind.STONE_ENCHANT,sid,foreignW,false);
            act(r,h,Kind.STONE_ENCHANT,handle(r,peer,foreign),wid,false);
            act(r,h,Kind.STONE_ENCHANT,sid,handle(r,h,ring),false);
            Buff.affect(h,MagicImmune.class);
            act(r,h,Kind.STONE_ENCHANT,sid,wid,false);
            Buff.detach(h,MagicImmune.class);
            check(count(h,STONE)==3&&count(peer,STONE)==3,"invalid and magic-sealed choices cannot consume physical source");
            act(r,h,Kind.STONE_ENCHANT,sid,wid,true);
            check(h.cooldown()==1f&&count(h,STONE)==2&&count(peer,STONE)==3
                    &&weapon.enchantment!=null&&!(weapon.enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting)
                    &&weapon.hasEnchant(weapon.enchantment.getClass(),h)&&weapon.trueLevel()==3,
                    "native actual enchanted equipment and one-turn source paid");
            check(r.driver.recovery(seat)!=null&&r.driver.recovery(seat).kind==Kind.STONE_ENCHANT
                    &&r.driver.journal().snapshot(seat).event.targetId==-1&&r.driver.journal().snapshot(1-seat).event.targetId==-1,"public action duration private target");
            check(!row(r,h,weapon).stoneEnchantDetails.isEmpty(),"private owner sees actual native effect");
            act(r,h,Kind.STONE_ENCHANT,sid,wid,false);
            int newSid=handle(r,h,stone);
            check(sid!=newSid,"consumed stack handle invalidated");
            act(r,h,Kind.STONE_ENCHANT,newSid,aid,true);
            check(count(h,STONE)==1&&armor.glyph!=null&&!(armor.glyph instanceof Obfuscation)&&armor.trueLevel()==2,
                    "physical bag armor native different glyph, unchanged level");
            com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal seal=equipped.checkSeal();
            act(r,h,Kind.STONE_ENCHANT,handle(r,h,stone),handle(r,h,equipped),true);
            check(count(h,STONE)==0&&count(peer,STONE)==3&&equipped.glyph!=null&&!(equipped.glyph instanceof Obfuscation)
                    &&equipped.hasGlyph(equipped.glyph.getClass(),h)&&h.glyphLevel(equipped.glyph.getClass())>=0
                    &&(seal==null||seal.getGlyph()==equipped.glyph),"equipped native glyph owner and seal updated");
            check(peerW.enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting
                    &&peerA.glyph instanceof Obfuscation&&peer.belongings.armor.glyph instanceof Obfuscation,
                    "native peer physical effects unchanged");
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero==r.party.heroes()[0],"never switch primary hero alias");
            frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-stone-enchant-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    com.watabou.utils.Bundle b=store.read(),proof=b.getBundle("stoneProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                        check(count(h,STONE)==0&&count(peer,STONE)==3&&h.belongings.weapon.trueLevel()==3
                                &&((Weapon)h.belongings.weapon).enchantment.getClass().getName().equals(proof.getString("weapon"))
                                &&h.belongings.getItem(LeatherArmor.class).glyph.getClass().getName().equals(proof.getString("bagArmor"))
                                &&h.belongings.armor.glyph.getClass().getName().equals(proof.getString("equippedArmor"))
                                &&peer.belongings.armor.glyph instanceof Obfuscation,"fresh JVM exact effects and physical source counts");
                        frames(r);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                live(r,seat);
                if(mode.equals("write")){
                    Hero h=r.party.heroes()[seat];com.watabou.utils.Bundle state=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    proof.put("weapon",((Weapon)h.belongings.weapon).enchantment.getClass().getName());
                    proof.put("bagArmor",h.belongings.getItem(LeatherArmor.class).glyph.getClass().getName());
                    proof.put("equippedArmor",h.belongings.armor.glyph.getClass().getName());state.put("stoneProof",proof);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(state);}
                }
            }
            System.out.println("PASS native ordinary stone inscription actor and save "+mode+" seat="+seat);
        }
    }

    public static final class StoneChoiceSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment> STONE=
                com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.class;
        private static final Talent STR=Talent.STR_RUNE;
        private static final int TALENT=STR.ordinal()+1;
        public static void fixture(CoopGeneratedRun r,int seat,int rank,boolean random){
            StoneEnchantSmoke.fixture(r,seat);
            Hero h=r.party.heroes()[seat];
            if(random){
                // Real native shuffled options and seed, initialized only for
                // this diagnostic owner; no room-class/random-mode gate opened.
                boolean previous=com.shatteredpixel.shatteredpixeldungeon.SPDSettings.randomMode();
                com.shatteredpixel.shatteredpixeldungeon.SPDSettings.randomMode(true);
                try{com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(h,h.heroClass);}
                finally{com.shatteredpixel.shatteredpixeldungeon.SPDSettings.randomMode(previous);}
                h.talents.clear();Talent.initClassTalents(h);
                check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.active(h),"actual native shuffled owner options");
            }
            if(rank==0)return;
            // Tier-three talents require a native subclass. Test fixture
            // establishes progression without replaying the Tengu campaign.
            h.subClass=seat==0?com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BERSERKER:
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WARLOCK;
            Talent.initSubclassTalents(h);h.ensureSubclassBuffs();
            h.upLevel(16);
            Talent old=null;
            for(Talent t:h.talents.get(2).keySet())if(!Talent.excludedAsMetamorphSource(t)&&h.talents.get(2).get(t)==0){old=t;break;}
            check(old!=null,"native existing tier-three metamorph source");
            Item scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis();
            check(scroll.collect(h.belongings.backpack),"actual tier-three metamorph scroll");
            int code=CoopMetamorph.encode(3,old.ordinal()+1,Talent.TalentType.RESOURCE.ordinal());
            java.util.HashSet<Talent> excluded=new java.util.HashSet<>();
            for(java.util.Map<Talent,Integer> row:h.talents)excluded.addAll(row.keySet());
            long seed=1;
            for(;seed<4096;seed++){
                java.util.ArrayList<Talent> pool=Talent.metamorphCandidatePool(3,Talent.TalentType.RESOURCE,excluded,random?1:6);
                pool.removeIf(t->!CoopMetamorph.safe(t));
                com.watabou.utils.Random.pushGenerator(seed);
                java.util.HashSet<Talent> picked=new java.util.HashSet<>();
                try{
                    com.watabou.utils.Random.Int(10);com.watabou.utils.Random.Int(2);
                    while(picked.size()<4&&!pool.isEmpty()){Talent t=com.watabou.utils.Random.element(pool);pool.remove(t);picked.add(t);}
                }finally{com.watabou.utils.Random.popGenerator();}
                if(picked.contains(STR))break;
            }
            check(seed<4096,"native weighted STR_RUNE draw exists");
            CoopConsumableSmoke.waitDue(r,h);
            com.watabou.utils.Random.pushGenerator(seed);
            try{act(r,h,Kind.READ_TARGET_SCROLL,handle(r,h,scroll),code,true);}finally{com.watabou.utils.Random.popGenerator();}
            check(r.party.pendingMetamorph(h)!=null,"actual native pending replacement");
            act(r,h,Kind.RESOLVE_PENDING_SCROLL,TALENT,r.party.pendingReadToken(h),true);
            for(int n=0;n<rank;n++)act(r,h,Kind.UPGRADE_TALENT,TALENT,n,true);
            check(h.pointsInTalent(STR)==rank,"actual native metamorph and rank upgrades");
        }
        private static void assertPool(Hero h,boolean weapon,String result){
            boolean found=false;
            for(int q=0;q<3;q++)for(Class<?> c:weapon?Weapon.Enchantment.qualityPool(h.randomMode,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,q):
                    Armor.Glyph.qualityPool(h.randomMode,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,q))
                if(c.getSimpleName().equals(result))found=true;
            check(found,"actual native seeded positive pool member: "+result);
        }
        static void frames(CoopGeneratedRun r){
            for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
        }
        private static void begin(CoopGeneratedRun r,int seat,int rank,boolean armor){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Item target=armor?h.belongings.getItem(LeatherArmor.class):h.belongings.getItem(Shortsword.class);
            Item source=h.belongings.getItem(STONE);
            int sourceId=handle(r,h,source),targetId=handle(r,h,target);
            act(r,h,Kind.STONE_ENCHANT,sourceId,targetId,true);
            check(count(h,STONE)==2&&count(peer,STONE)==3&&h.cooldown()==1f,"one paid physical unit and original one turn at selector opening");
            check(h.pointsInTalent(STR)==rank&&peer.pointsInTalent(STR)==0,"rank owner only");
            if(rank==0){
                check(r.party.pendingStone(h)==null&&target.coopStoneTargetToken()==0,"native random no pending choice");
                assertPool(h,!armor,armor?((Armor)target).glyph.getClass().getSimpleName():((Weapon)target).enchantment.getClass().getSimpleName());
            }else{
                com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection choice=r.party.pendingStone(h);
                check(choice!=null&&r.party.pendingStone(peer)==null&&choice.choices().length==3&&choice.currentTarget(r.party,h)==target
                        &&target.coopStoneTargetToken()==r.party.pendingReadToken(h),"locked exact target and three native options owner only");
                java.util.HashSet<String> candidates=new java.util.HashSet<>();
                for(String name:choice.choices()){assertPool(h,!armor,name);check(candidates.add(name),"distinct exact candidates");}
                check(armor?((Armor)target).glyph instanceof Obfuscation:((Weapon)target).enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting,
                        "no native effect until actual choice");
                check(r.driver.journal().snapshot(seat).stoneChoiceRank==rank&&r.driver.journal().snapshot(seat).stoneChoiceTarget==handle(r,h,target)
                        &&r.driver.journal().snapshot(1-seat).stoneChoices().length==0,"private choice and no peer target");
            }
            frames(r);
        }
        private static void finish(CoopGeneratedRun r,int seat,int rank,boolean armor){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection selection=r.party.pendingStone(h);
            check(selection!=null,"pending restored");
            String[] choices=selection.choices();
            int token=r.party.pendingReadToken(h),chosen=rank==1?2:3,forbidden=rank==1?3:2;
            Item physical=selection.currentTarget(r.party,h);
            check(physical!=null&&physical.coopStoneTargetToken()==token,"exact tagged owner target");
            if(rank<3)act(r,h,Kind.RESOLVE_PENDING_SCROLL,forbidden,token,false);
            act(r,h,Kind.RESOLVE_PENDING_SCROLL,chosen,token+1,false);
            act(r,h,Kind.CANCEL_PENDING_SCROLL,-1,token,false);
            check(!r.party.inputs().submit(1-seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.RESOLVE_PENDING_SCROLL,chosen,token),
                    "other seat has no authority to resolve this private token");
            check(java.util.Arrays.equals(choices,r.party.pendingStone(h).choices())&&count(h,STONE)==2,"forged/stale/rank/cancel choices retain same paid options");
            act(r,h,Kind.RESOLVE_PENDING_SCROLL,chosen,token,true);
            check(h.cooldown()==0&&r.party.pendingStone(h)==null&&physical.coopStoneTargetToken()==0
                    &&count(h,STONE)==2&&count(peer,STONE)==3,"instant actual selection, no second turn or stone");
            check(choices[chosen-1].equals(armor?((Armor)physical).glyph.getClass().getSimpleName():((Weapon)physical).enchantment.getClass().getSimpleName()),"exact selected native candidate written onto original gear");
            frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);boolean random=Boolean.parseBoolean(args[2]),armor=Boolean.parseBoolean(args[3]);
            String mode=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-stone-choice-"),"0.3.2fix1",1006);
            if(mode.equals("read")||mode.equals("lost-read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[5]))){
                    com.watabou.utils.Bundle b=store.read(),proof=b.getBundle("stoneChoiceProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        Hero h=r.party.heroes()[seat];
                        check(h.randomMode==random&&h.pointsInTalent(STR)==rank&&count(h,STONE)==2,"fresh JVM exact selecting owner");
                        if(rank>0){
                            check(java.util.Arrays.equals(proof.getStringArray("choices"),r.party.pendingStone(h).choices()),"fresh JVM same unrerolled options");
                            if(mode.equals("lost-read")){
                                int token=r.party.pendingReadToken(h);
                                check(r.party.pendingStone(h).currentTarget(r.party,h)==null,"lost exact physical target cannot bind another item after restore");
                                frames(r);
                                act(r,h,Kind.RESOLVE_PENDING_SCROLL,1,token,false);
                                act(r,h,Kind.CANCEL_PENDING_SCROLL,-1,token,true);
                                check(h.cooldown()==0&&r.party.pendingStone(h)==null&&count(h,STONE)==2,"invalidated selection can finish without recharging or restoring stone");
                            }else finish(r,seat,rank,armor);
                        }else assertPool(h,!armor,armor?h.belongings.getItem(LeatherArmor.class).glyph.getClass().getSimpleName():
                                h.belongings.getItem(Shortsword.class).enchantment.getClass().getSimpleName());
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                fixture(r,seat,rank,random);begin(r,seat,rank,armor);
                if(mode.equals("write")||mode.equals("lost-write")){
                    if(mode.equals("lost-write")){
                        Hero h=r.party.heroes()[seat];
                        Item target=r.party.pendingStone(h).currentTarget(r.party,h);
                        check(target.detachAll(h.belongings.backpack)==target,"external target-loss fixture retains same actual item");
                        r.floor.drop(target,h.pos);r.party.refreshVision();
                        check(r.party.pendingStone(h).currentTarget(r.party,h)==null,"lost target cannot receive native effect");
                    }
                    com.watabou.utils.Bundle b=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    if(rank>0)proof.put("choices",r.party.pendingStone(r.party.heroes()[seat]).choices());b.put("stoneChoiceProof",proof);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[5]))){store.write(b);}
                }else if(rank>0)finish(r,seat,rank,armor);
            }
            System.out.println("PASS native stone choice rank="+rank+" random="+random+" armor="+armor+" seat="+seat+" "+mode);
        }
    }

    public static final class PrincessStarterSmoke {
        private static final Class<Talent.EnchantMeal> MEAL=Talent.EnchantMeal.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward.Forward> FORWARD=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward.Forward.class;
        public static final class AuditedGnoll extends com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll {
            public int runeHits,runeRequested;
            public Char runeOwner;
            @Override public void damage(int amount,Object source,com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag... tags){
                if(source instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile){
                    runeHits++;runeRequested=amount;runeOwner=CoopParty.active().combatStats().originFor(this,source);
                }
                super.damage(amount,source,tags);
            }
        }
        public static int fixture(CoopGeneratedRun r,int slot,boolean march,boolean ringBranch,boolean audit){
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            int center=CoopWandAreaSmoke.blastCenter(r),width=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,owner,center-1);CoopFirstShopSmoke.moveFixture(r,peer,center-width-1);
            if(owner.heroClass!=HeroClass.PRINCESS){
                owner.heroClass=HeroClass.PRINCESS;owner.talents.clear();Talent.initClassTalents(owner);
                Weapon bracer=(Weapon)new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Bracer().identify(false);
                check(bracer.collect(owner.belongings.backpack),"native physical bracer acquired in diagnostic fixture");
                equip(r,owner,bracer,CoopEquipment.PRIMARY);
                RingOfKing ring=(RingOfKing)new RingOfKing().identify(false);
                check(ring.collect(owner.belongings.backpack),"native physical royal ring");
                equip(r,owner,ring,CoopEquipment.RING);
            }
            owner.upLevel(march?29:6);peer.upLevel(6);
            if(ringBranch)owner.belongings.getItem(RingOfKing.class).applyEnchantment(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking());
            else ((Weapon)owner.belongings.weapon).enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking());
            if(march){
                int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=20;
                check(r.party.ledger().registerBoss(20,0,54321),"fixture native crown boss receipt");
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),owner.pos);
                int id=-1;
                for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(slot).visibleHeaps)if(item.cell==owner.pos)id=item.itemHandle;
                act(r,owner,Kind.PICKUP_ITEM,id,0,true);
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
                check(r.party.crownUnlocked(),"actual one physical crown has been claimed");
            }
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll mob=audit?new AuditedGnoll():new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll();
            mob.HP=mob.HT=500;mob.defenseSkill=0;mob.pos=center;mob.state=mob.SLEEPING;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(mob,90f);
            r.party.refreshVision();return center;
        }
        private static void rank(CoopGeneratedRun r,Hero owner,Talent talent,int pts){
            int id=talent.ordinal()+1;
            act(r,owner,Kind.UPGRADE_TALENT,id,1,false);
            for(int n=0;n<pts;n++){
                act(r,owner,Kind.UPGRADE_TALENT,id,n,true);
                check(owner.pointsInTalent(talent)==n+1,"actual native point consumed");
            }
        }
        static void meal(CoopGeneratedRun r,int slot){
            Hero owner=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            rank(r,owner,Talent.ENCHANT_MEAL,2);rank(r,owner,Talent.RUNE_BLADE,2);
            act(r,peer,Kind.UPGRADE_TALENT,Talent.ENCHANT_MEAL.ordinal()+1,0,false);
            Item food=owner.belongings.getItem(Food.class);
            check(food!=null,"native food in starter inventory");
            act(r,owner,Kind.EAT_RATION,handle(r,owner,food),0,true);
            check(owner.buff(MEAL)!=null&&owner.buff(MEAL).left==5&&peer.buff(MEAL)==null,
                    "only owning native Princess receives five enchanted meal proc uses");
            for(int n=0;n<3;n++)StoneChoiceSmoke.frames(r);
            boolean hasMetric=false;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(owner).rows)
                if(row.metric.equals("5")&&row.name.equals(owner.buff(MEAL).name()))hasMetric=true;
            check(hasMetric&&owner.buff(MEAL).left==5,"native private remaining-charge display is side effect free");
        }
        private static void blade(CoopGeneratedRun r,int slot,int cell){
            Hero owner=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            AuditedGnoll mob=(AuditedGnoll)Actor.findChar(cell);
            int hp=mob.HP,charge=owner.buff(MEAL).left;
            long before=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
            act(r,owner,Kind.ATTACK,peer.id(),0,false);
            check(mob.HP==hp&&owner.buff(MEAL).left==charge,"default no friendly melee or meal proc");
            for(int n=0;n<3&&mob.runeHits==0;n++)act(r,owner,Kind.ATTACK,mob.id(),0,true);
            check(mob.runeHits==1&&mob.runeRequested==2&&mob.runeOwner==owner&&mob.HP<hp,
                    "exact original Rune Blade magical packet with actual native wand class and owning source");
            check(r.party.combatStats().run(slot).dealt-before==hp-mob.HP&&r.party.combatStats().run(1-slot).dealt==other,
                    "real physical and magical contribution credited only to owning seat");
            check(owner.buff(MEAL)!=null&&owner.buff(MEAL).left==charge-1&&peer.buff(MEAL)==null,
                    "native actual enchanted melee consumed exactly one own meal proc");
            Weapon weapon=(Weapon)owner.belongings.weapon;
            RingOfKing ring=owner.belongings.getItem(RingOfKing.class);
            Weapon.Enchantment weaponEffect=weapon.enchantment,ringEffect=ring.enchantment;
            weapon.enchant(null);ring.applyEnchantment(null);
            hp=mob.HP;
            for(int n=0;n<3&&mob.HP==hp;n++)act(r,owner,Kind.ATTACK,mob.id(),0,true);
            check(mob.HP<hp&&mob.runeHits==1&&owner.buff(MEAL).left==charge-1,
                    "actual ordinary hit without either native rune does not proc or consume meal");
            weapon.enchant(weaponEffect);ring.applyEnchantment(ringEffect);
            for(int n=0;n<20&&owner.buff(MEAL)!=null;n++)act(r,owner,Kind.ATTACK,mob.id(),0,true);
            check(owner.buff(MEAL)==null&&peer.buff(MEAL)==null&&mob.runeHits==5,
                    "exact five genuine enchantment procs exhaust meal, still native Rune Blade");
            int hits=mob.runeHits;
            for(int n=0;n<3&&mob.runeHits==hits;n++)act(r,owner,Kind.ATTACK,mob.id(),0,true);
            check(mob.runeHits==hits+1&&owner.buff(MEAL)==null,"ordinary native Rune Blade persists after meal expires");
            StoneChoiceSmoke.frames(r);
        }
        private static void march(CoopGeneratedRun r,int slot){
            Hero owner=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            Armor peerArmor=peer.belongings.armor;
            act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,4,0,false);
            act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(owner.belongings.armor instanceof PrincessArmor&&peer.belongings.armor==peerArmor,"actual native class armor evolution");
            rank(r,owner,Talent.SPEEDUP,2);rank(r,owner,Talent.RUN_ATTACK,4);rank(r,owner,Talent.DELAY_TACTIC,3);
            rank(r,owner,Talent.HEROIC_ENERGY,1);
            ClassArmor armor=(ClassArmor)owner.belongings.armor;
            armor.charge=100f;
            float charge=armor.charge,cost=owner.armorAbility.chargeUse(owner),baseline=owner.speed();
            // Real ability: invalid target version cannot consume charge.
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,owner.pos,0,false);
            check(armor.charge==charge,"invalid target mode has no charge cost");
            act(r,owner,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(Math.abs(armor.charge-(charge-cost))<.001f&&owner.cooldown()==1f,
                    "original single action and native adjusted charge");
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward.Forward f=owner.buff(FORWARD);
            check(f!=null&&f.left==3&&Math.abs(f.speed-.75f)<.001f&&Math.abs(owner.speed()-baseline*1.75f)<.001f&&peer.buff(FORWARD)==null,
                    "actual native staged speed and hit counter from own talents");
            int old=owner.pos,dest=-1;
            for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=old+delta;
                if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                        &&r.floor.getTransition(c)==null&&Actor.findChar(c)==null){dest=c;break;}}
            check(dest>=0,"safe actual movement");
            act(r,owner,Kind.CELL,dest,0,true);
            check(owner.pos==dest&&Math.abs(f.speed-.8f)<.001f&&Math.abs(owner.speed()-baseline*1.8f)<.001f
                    &&owner.cooldown()<1f&&f.left==3,"native movement increases march speed and spends original accelerated time");
            for(int n=0;n<12;n++){int next=owner.pos==dest?old:dest;act(r,owner,Kind.CELL,next,0,true);}
            check(f.left==3&&Math.abs(f.speed-1.25f)<.001f&&Math.abs(owner.speed()-baseline*2.25f)<.001f,"actual repeated movement reaches but cannot exceed original SPEEDUP cap");
            if(owner.pos!=old)act(r,owner,Kind.CELL,old,0,true);
            StoneChoiceSmoke.frames(r);
            check(f.desc().contains("125")||f.desc().contains("125.0"),"native description derives actual owner SPEEDUP rank");
        }
        private static void marchBattle(CoopGeneratedRun r,int slot,int cell){
            Hero owner=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            Char mob=Actor.findChar(cell);check(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll,"native target");
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward.Forward f=owner.buff(FORWARD);
            check(f!=null&&f.left==3&&owner.peekAttackDelay()>0,"attack time query does not consume or fabricate free strike");
            boolean free=false;
            for(int n=0;n<30&&!free;n++){
                act(r,owner,Kind.ATTACK,mob.id(),0,true);
                free=owner.cooldown()==0f;
            }
            check(free&&f.left==3&&peer.buff(FORWARD)==null,"actual native free attack probability in driver, no hit counter spent");
            CoopFirstShopSmoke.moveFixture(r,peer,owner.pos-r.floor.width());r.party.refreshVision();
            int hp=owner.HP;
            act(r,peer,Kind.ATTACK,owner.id(),0,false);
            check(f.left==3&&owner.HP==hp&&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow.class)==null,"blocked friendly strike leaves march charge intact");
            CoopWandAreaSmoke.allowFriendlyFire(r);
            // A level-7 peer can legitimately miss a level-30 Princess many times.
            // Use the native Lucky Coin tracker to ensure the fixture actually delivers physical hits.
            Buff.affect(peer,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100f);
            act(r,peer,Kind.ATTACK,owner.id(),0,true);
            check(f.left==2&&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow.class)!=null,
                    "actual consensual attacker takes original delay-tactic Slow and only defender charge spent");
            float accelerated=owner.speed(),multiplier=1+f.speed;
            for(int n=0;n<2;n++){
                Buff.affect(peer,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100f);
                act(r,peer,Kind.ATTACK,owner.id(),0,true);
            }
            check(owner.buff(FORWARD)==null&&Math.abs(owner.speed()-accelerated/multiplier)<.001f,"native 3-hit march counter expires and original speed restored");
            CoopWandAreaSmoke.disableFriendlyFire(r,owner);
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean march=Boolean.parseBoolean(args[1]),ringBranch=Boolean.parseBoolean(args[2]);
            String mode=args[3];boolean actual=args.length>5&&args[5].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-princess-starter-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[4]))){
                    com.watabou.utils.Bundle b=store.read(),proof=b.getBundle("marchProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        Hero owner=r.party.heroes()[slot];
                        check(actual&&owner.heroClass==HeroClass.PRINCESS&&owner.belongings.armor instanceof PrincessArmor
                                &&owner.pointsInTalent(Talent.SPEEDUP)==2&&owner.pointsInTalent(Talent.RUN_ATTACK)==4&&owner.pointsInTalent(Talent.DELAY_TACTIC)==3
                                &&owner.buff(MEAL)!=null&&owner.buff(MEAL).left==proof.getInt("meal"),"fresh JVM genuine diagnostic native class and talents");
                        check(owner.buff(FORWARD)!=null&&owner.buff(FORWARD).left==proof.getInt("left")&&Math.abs(owner.buff(FORWARD).speed-proof.getFloat("speed"))<.001f
                                &&Math.abs(((ClassArmor)owner.belongings.armor).charge-proof.getFloat("charge"))<.001f,"fresh JVM exact owner armor charge and native forward buff");
                        marchBattle(r,slot,proof.getInt("cell"));
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&slot==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                    actual&&slot==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                int cell=fixture(r,slot,march,ringBranch,!mode.equals("write"));meal(r,slot);
                if(march){
                    march(r,slot);
                    if(mode.equals("write")){
                        check(actual,"actual diagnostic class startup needed for genuine Princess save");
                        Hero owner=r.party.heroes()[slot];com.watabou.utils.Bundle b=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                        proof.put("cell",cell);proof.put("meal",owner.buff(MEAL).left);proof.put("left",owner.buff(FORWARD).left);
                        proof.put("speed",owner.buff(FORWARD).speed);proof.put("charge",((ClassArmor)owner.belongings.armor).charge);b.put("marchProof",proof);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[4]))){store.write(b);}
                    }else marchBattle(r,slot,cell);
                }else blade(r,slot,cell);
            }
            System.out.println("PASS native Princess starter and/or march seat="+slot+" march="+march+" ring="+ringBranch+" actual="+actual+" "+mode);
        }
    }

    public static final class CombatmasterGlyphSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor> EARTH=
                com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire> FIRE=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding> BLEED=
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison> POISON=
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class;
        private static void hit(Char from,Char to){
            Buff.affect(from,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class);
            check(from.attack(to,1f,0f,1f,DamageTag.PHYSICAL,DamageTag.MELEE),"actual native successful hit");
        }
        private static Armor.Glyph glyph(String type){
            return type.equals("earth")?new Entanglement():type.equals("thorn")?new Thorns():new Repulsion();
        }
        public static int fixture(CoopGeneratedRun r,int seat,String type,boolean pvp){
            int cell=CombatmasterSmoke.fixture(r,seat,false);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            act(r,owner,Kind.CHOOSE_SUBCLASS,HeroSubClass.COMBATMASTER.ordinal()+1,0,true);
            check(owner.subClass==HeroSubClass.COMBATMASTER&&peer.subClass!=HeroSubClass.COMBATMASTER,"physical mask and actual subclass");
            // Genuine native armor and Arcana, high enough in this fixture to
            // make the native defensive proc deterministic without replacing it.
            owner.belongings.armor.level(10);
            owner.belongings.armor.inscribe(glyph(type));
            if(type.equals("thorn"))owner.belongings.weapon.level(5);
            RingOfArcana arcana=(RingOfArcana)new RingOfArcana().identify(false);
            arcana.level(type.equals("earth")?10:3);
            check(arcana.collect(owner.belongings.backpack),"physical native Arcana");
            equip(r,owner,arcana,CoopEquipment.MISC);
            owner.HP=owner.HT=1000;peer.HP=peer.HT=1000;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)Actor.findChar(cell);
            check(mob!=null,"actual native target");
            if(type.equals("earth"))mob.HP=mob.HT=1000;
            if(type.equals("repel")||pvp){
                int[] line=CoopWandAreaSmoke.line(r);
                CoopFirstShopSmoke.moveFixture(r,owner,line[0]);
                if(pvp){
                    mob.destroyWithoutRewards();CoopFirstShopSmoke.moveFixture(r,peer,line[1]);cell=line[1];
                }else{
                    mob.pos=line[1];cell=mob.pos;
                }
            }
            r.party.refreshVision();
            check(com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.coopEffect(false,glyph(type).getClass().getSimpleName())==glyph(type).getClass(),
                    "actual audited ordinary and royal inscription pool");
            return cell;
        }
        /** All five original random Entanglement plants, on real attack procs.
         * Only test RNG is fixed per native attack; no alternate plant pool. */
        private static int earth(CoopGeneratedRun r,int seat,Char mob){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int[] seen={0};
            CoopDM300Smoke.event(r,()->{
                for(long seed=0;seed<150;seed++){
                    Buff.detach(owner,EARTH);Buff.detach(owner,FrostImbue.class);
                    Buff.detach(mob,Blindness.class);Buff.detach(mob,Cripple.class);
                    Buff.detach(mob,Frost.class);Buff.detach(mob,Chill.class);
                    Buff.detach(mob,Vertigo.class);
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire flame=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)r.floor.blobs.get(FIRE);
                    hit(mob,owner);
                    check(owner.buff(EARTH)!=null&&owner.buff(EARTH).getLevel()>20&&peer.buff(EARTH)==null,
                            "native defensive Entanglement creates personal earthroot armor");
                    int shield=owner.buff(EARTH).getLevel();
                    com.watabou.utils.Random.pushGenerator(seed);
                    try{hit(owner,mob);}finally{com.watabou.utils.Random.popGenerator();}
                    check(owner.buff(EARTH)!=null&&owner.buff(EARTH).getLevel()==shield-(5+com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth())/2,
                            "actual native combatmaster plant proc consumes original shield amount");
                    if(mob.buff(Blindness.class)!=null&&mob.buff(Cripple.class)!=null)seen[0]|=1;
                    flame=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)r.floor.blobs.get(FIRE);
                    if(flame!=null&&flame.provenOwnerAt(mob.pos)==owner)seen[0]|=2;
                    if(owner.buff(FrostImbue.class)!=null){
                        check(peer.buff(Frost.class)==null&&peer.buff(Chill.class)==null,"other seat protected from owner's native Icecap");
                        seen[0]|=4;
                    }
                    if(mob.buff(POISON)!=null){
                        check(mob.buff(POISON).responsibleChar(mob)==owner,"native Sorrowmoss poison owner");
                        seen[0]|=8;
                    }
                    if(mob.buff(Vertigo.class)!=null)seen[0]|=16;
                    check(mob.isAlive(),"native target survives fixture");
                    if(seen[0]==31&&flame!=null&&flame.provenOwnerAt(mob.pos)==owner
                            &&mob.buff(POISON)!=null&&mob.buff(POISON).responsibleChar(mob)==owner)break;
                }
            });
            check(seen[0]==31,"all five native random plants from actual attacks: "+seen[0]);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire flame=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)r.floor.blobs.get(FIRE);
            check(flame!=null&&flame.provenOwnerAt(mob.pos)==owner&&mob.buff(POISON)!=null
                    &&mob.buff(POISON).responsibleChar(mob)==owner,"native fire and poison both settled before persistence");
            return seen[0];
        }
        public static void guaranteeNextHit(Char from){
            Buff.prolong(from,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100f);
        }
        public static void precharge(CoopGeneratedRun r,int seat,int cell){
            Hero owner=r.party.heroes()[seat];Char mob=Actor.findChar(cell);
            CoopDM300Smoke.event(r,()->{hit(mob,owner);check(owner.buff(EARTH)!=null&&owner.buff(EARTH).getLevel()>20,"native defensive shield fixture");});
        }
        private static void thorn(CoopGeneratedRun r,int seat,Char mob){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopDM300Smoke.event(r,()->{
                hit(mob,h);
                check(mob.buff(BLEED)!=null&&mob.buff(BLEED).responsibleChar(mob)==h&&peer.buff(BLEED)==null,
                        "defensive Thorns bleed actual defender, not acting monster/primary");
                float defense=mob.buff(BLEED).level();
                check(defense>=14,"native level-scaled defensive bleeding");
                Buff.detach(mob,BLEED);
                hit(h,mob);
                check(mob.buff(BLEED)!=null&&mob.buff(BLEED).level()>0&&mob.buff(BLEED).responsibleChar(mob)==h,
                        "actual combatmaster offensive bleed owner");
            });
        }
        private static void repel(CoopGeneratedRun r,int seat,Char mob){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopDM300Smoke.event(r,()->{
                int hp=mob.HP,oldPos=mob.pos,peerPos=peer.pos;
                long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                hit(mob,h);
                check(mob.pos!=oldPos&&mob.HP<=hp-h.lvl/2&&peer.pos==peerPos,
                        "original reactive native displacement and combatmaster half-level non-armor damage");
                check(r.party.combatStats().run(seat).dealt-before==hp-mob.HP&&r.party.combatStats().run(1-seat).dealt==other,
                        "reactive native damage credited to actual defending owner");
            });
        }
        private static void pvp(CoopGeneratedRun r,int seat,String type){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int start=peer.pos,hp=peer.HP,own=h.HP;
            act(r,peer,Kind.ATTACK,h.id(),0,false);
            check(peer.pos==start&&peer.HP==hp&&h.HP==own,"default friendly attack cannot trigger reactive glyph");
            CoopWandAreaSmoke.allowFriendlyFire(r);
            CoopDM300Smoke.event(r,()->hit(peer,h));
            if(type.equals("thorn")){
                check(peer.buff(BLEED)!=null&&peer.buff(BLEED).responsibleChar(peer)==h,"consented native defensive bleed own source");
                int old=peer.HP;
                CoopWandAreaSmoke.disableFriendlyFire(r,h);
                for(int i=0;i<100&&peer.buff(BLEED)!=null;i++)CoopWandAreaSmoke.next(r);
                check(peer.buff(BLEED)==null&&peer.HP==old,"withdrawal suppresses stored glyph bleeding");
            }else check(peer.pos!=start&&peer.HP<=hp-h.lvl/2,"consented physical repulsion and native subclass damage");
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1],mode=args[2];boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-combatmaster-glyph-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle b=store.read();int target=b.getInt("glyphProofTarget");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        Char mob=(Char)Actor.findById(target);
                        check(actual&&h.heroClass==HeroClass.PRINCESS&&h.subClass==HeroSubClass.COMBATMASTER&&mob!=null
                                &&h.belongings.armor.glyph.getClass()==glyph(type).getClass()&&mob.pos==b.getInt("glyphProofCell"),
                                "fresh JVM original class glyph and settled displacement");
                        if(type.equals("earth")){
                            check(h.buff(EARTH)!=null&&h.buff(EARTH).getLevel()==b.getInt("glyphProofShield")&&peer.buff(EARTH)==null,"native personal earthroot capacity restored");
                            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire flame=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)r.floor.blobs.get(FIRE);
                            check(flame!=null&&flame.provenOwnerAt(mob.pos)==h&&mob.buff(POISON)!=null&&mob.buff(POISON).responsibleChar(mob)==h,"restored native planted fire and poison caster");
                        }
                        if(type.equals("thorn")){
                            check(mob.buff(BLEED)!=null&&mob.buff(BLEED).responsibleChar(mob)==h,"restored native bleed owner");
                            int hp=mob.HP;long total=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                            for(int i=0;i<100&&hp==mob.HP;i++)CoopWandAreaSmoke.next(r);
                            check(mob.HP<hp&&r.party.combatStats().run(seat).dealt-total==hp-mob.HP&&r.party.combatStats().run(1-seat).dealt==other,
                                    "actual restored bleed damages monster only credited to owner");
                        }
                        StoneChoiceSmoke.frames(r);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                    actual&&seat==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                int cell=fixture(r,seat,type,mode.equals("pvp"));
                Char mob=Actor.findChar(cell);Hero h=r.party.heroes()[seat];
                if(mode.equals("pvp"))pvp(r,seat,type);
                else if(type.equals("earth"))earth(r,seat,mob);
                else if(type.equals("thorn"))thorn(r,seat,mob);
                else repel(r,seat,mob);
                StoneChoiceSmoke.frames(r);
                if(mode.equals("write")){
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("glyphProofTarget",mob.id());b.put("glyphProofCell",mob.pos);
                    b.put("glyphProofShield",h.buff(EARTH)==null?0:h.buff(EARTH).getLevel());
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(b);}
                }
            }
            System.out.println("PASS native Combatmaster glyph "+type+" "+mode+" seat="+seat+" actual="+actual);
        }
    }

    public static final class CombatmasterSmoke {
        public static int fixture(CoopGeneratedRun r,int slot,boolean audit){
            int cell=PrincessStarterSmoke.fixture(r,slot,false,false,audit);
            Hero owner=r.party.heroes()[slot];
            owner.upLevel(13);
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=10;
            check(r.party.ledger().registerBoss(10,0,98765),"physical mask receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),owner.pos);
            int id=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(slot).visibleHeaps)if(heap.cell==owner.pos)id=heap.itemHandle;
            act(r,owner,Kind.PICKUP_ITEM,id,0,true);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.masteryUnlocked(),"native mastery unlocked");
            check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(owner.belongings.backpack),"native talent inspiration");
            return cell;
        }
        private static void choose(CoopGeneratedRun r,Hero owner,int desired,int expected,boolean valid){
            act(r,owner,Kind.CHOOSE_FIGHT_STANCE,desired,expected,valid);
            if(valid)check(owner.cooldown()==0&&owner.buff(FightStance.class).stance==desired&&owner.buff(FightStance.class).duration==0,"native instantaneous stance selection");
        }
        private static void prepare(CoopGeneratedRun r,int seat){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            act(r,owner,Kind.CHOOSE_SUBCLASS,HeroSubClass.BERSERKER.ordinal()+1,0,false);
            act(r,owner,Kind.CHOOSE_SUBCLASS,HeroSubClass.COMBATMASTER.ordinal()+1,0,true);
            check(owner.subClass==HeroSubClass.COMBATMASTER&&owner.buff(FightStance.class)!=null&&peer.buff(FightStance.class)==null,"native subclass and owner-only buff");
            Item inspiration=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class);
            act(r,owner,Kind.USE_INSPIRATION,handle(r,owner,inspiration),3,true);
            for(Talent t:new Talent[]{Talent.FLUENT,Talent.STANCE_MASTERY,Talent.INELEMENT})PrincessStarterSmoke.rank(r,owner,t,3);
            act(r,peer,Kind.CHOOSE_FIGHT_STANCE,1,0,false);
            act(r,peer,Kind.UPGRADE_TALENT,Talent.FLUENT.ordinal()+1,0,false);
        }
        private static void combat(CoopGeneratedRun r,int seat,int cell){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            FightStance stance=owner.buff(FightStance.class);
            choose(r,owner,0,0,false);choose(r,owner,1,2,false);
            choose(r,owner,1,0,true);
            check(owner.buff(Haste.class)!=null&&owner.buff(FightStance.Stabilize.class)!=null&&peer.buff(Haste.class)==null,"balance to invasion grants native Fluent haste");
            Char target=Actor.findChar(cell);
            check(target!=null,"native target");
            // A real equipped glyph contributes native extra magic with party attribution.
            Armor armor=owner.belongings.armor;
            armor.inscribe(new AntiMagic());
            long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            int hp=target.HP;
            PrincessStarterSmoke.AuditedGnoll mob=target instanceof PrincessStarterSmoke.AuditedGnoll?(PrincessStarterSmoke.AuditedGnoll)target:null;
            // At +0 native AntiMagic can roll zero, and the Gnoll can
            // independently absorb the entire physical roll. A zero packet
            // is not evidence of HP damage. Keep exercising real attacks
            // until both HP loss and a positive auditable glyph packet occur.
            for(int n=0;n<20&&(target.HP==hp||mob!=null&&(mob.runeHits==0||mob.runeRequested<=0));n++)
                act(r,owner,Kind.ATTACK,target.id(),0,true);
            check(target.HP<hp,"actual invasion attack");
            if(mob!=null)check(mob.runeHits>0&&mob.runeRequested>0&&mob.runeOwner==owner&&r.party.combatStats().run(seat).dealt-dealt==hp-target.HP&&other==r.party.combatStats().run(1-seat).dealt,
                    "native AntiMagic extra packet and damage credited solely to owner");
            armor.inscribe(new Potential());
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand ownWand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
            check(ownWand.collect(owner.belongings.backpack),"physical own wand for native Potential");
            ownWand.curCharges=0;ownWand.partialCharge=0;
            for(int n=0;n<4&&ownWand.curCharges+ownWand.partialCharge<.5f;n++)act(r,owner,Kind.ATTACK,target.id(),0,true);
            check(ownWand.curCharges+ownWand.partialCharge>=.5f,"native Potential actual melee replenishes own wand");
            // Attack may let native Stabilize expire. Establish a fresh pair when required.
            choose(r,owner,0,1,true);
            check(owner.buff(Recharging.class)!=null,"invasion to balance native recharge");
            if(owner.buff(FightStance.Coordination.class)==null)choose(r,owner,1,0,true);
            check(owner.buff(FightStance.Coordination.class)!=null&&owner.buff(Daze.class)==null&&peer.buff(FightStance.Coordination.class)==null,
                    "rapid switch induces personal Coordination without Daze at Fluent rank3");
            choose(r,owner,2,stance.stance,false);
            for(int n=0;n<20&&owner.buff(FightStance.Coordination.class)!=null;n++)act(r,owner,Kind.WAIT,-1,0,true);
            check(owner.buff(FightStance.Coordination.class)==null,"actual native cooldown expires");
            if(stance.stance!=0){
                choose(r,owner,0,stance.stance,true);
                for(int n=0;n<10&&owner.buff(FightStance.Stabilize.class)!=null;n++)act(r,owner,Kind.WAIT,-1,0,true);
            }
            choose(r,owner,2,0,true);
            check(owner.shielding()>=20&&peer.shielding()<20,"native Fluent balance to parry shield");
            float base=Armor.Glyph.genericProcChanceMultiplier(owner),peerBase=Armor.Glyph.genericProcChanceMultiplier(peer);
            for(int n=0;n<40&&owner.buff(FightStance.Focus.class)==null;n++)act(r,owner,Kind.WAIT,-1,0,true);
            check(owner.buff(FightStance.Focus.class)!=null&&peer.buff(FightStance.Focus.class)==null&&stance.duration>=20&&stance.duration<30,
                    "native personal parry Focus uses true owner mastery rank (20 not 30 turns)");
            check(Math.abs(Armor.Glyph.genericProcChanceMultiplier(owner)-base-.99f)<.001f&&Math.abs(Armor.Glyph.genericProcChanceMultiplier(peer)-peerBase)<.001f,
                    "native INELEMENT elapsed threshold and exact personal glyph multiplier");
            StoneChoiceSmoke.frames(r);
            check(r.driver.journal().snapshot(seat).fightStance==2&&r.driver.journal().snapshot(1-seat).fightStance==-1,
                    "owner-only native frame projection");
        }
        private static void finish(CoopGeneratedRun r,int seat){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            choose(r,owner,0,2,true);
            check(owner.buff(FightStance.Focus.class)==null&&owner.buff(ArtifactRecharge.class)!=null&&peer.buff(ArtifactRecharge.class)==null,
                    "native leave parry removes Focus and recharges own artifact");
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-combatmaster-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    com.watabou.utils.Bundle b=store.read();float duration=b.getFloat("stanceProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        Hero owner=r.party.heroes()[seat];CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        check(actual&&owner.heroClass==HeroClass.PRINCESS&&owner.subClass==HeroSubClass.COMBATMASTER
                                &&owner.pointsInTalent(Talent.FLUENT)==3&&owner.pointsInTalent(Talent.STANCE_MASTERY)==3&&owner.pointsInTalent(Talent.INELEMENT)==3
                                &&owner.buff(FightStance.class).stance==2&&owner.buff(FightStance.class).duration==duration&&owner.buff(FightStance.Focus.class)!=null,
                                "fresh JVM actual native subclass, talents, stance duration and Focus");
                        finish(r,seat);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                    actual&&seat==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                int cell=fixture(r,seat,!mode.equals("write"));prepare(r,seat);combat(r,seat,cell);
                if(mode.equals("write")){
                    check(actual,"diagnostic only native class gate required");
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("stanceProof",r.party.heroes()[seat].buff(FightStance.class).duration);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(b);}
                }else finish(r,seat);
            }
            System.out.println("PASS native Combatmaster stance talents and glyphs seat="+seat+" "+mode+" actual="+actual);
        }
    }


    /** A fixed seed selects each ORIGINAL native random branch; no filtered
     * replacement effect pool, fake victim buffs, or replayed RNG result. */
    public static final class UnstableSmoke {
        private static long seed(int count,int branch,boolean rare){
            for(long n=1;n<10000;n++){
                long seed=n*1234567L;
                com.watabou.utils.Random.pushGenerator(seed);
                try{
                    if(com.watabou.utils.Random.Int(count)==branch&&(!rare||com.watabou.utils.Random.Int(20)==0))return seed;
                }finally{com.watabou.utils.Random.popGenerator();}
            }
            throw new AssertionError("native random branch seed "+branch);
        }
        private static int grass(CoopGeneratedRun r){
            int n=0;
            for(int cell:r.floor.map)
                if(cell==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS||
                        cell==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.FURROWED_GRASS)n++;
            return n;
        }
        private static void assertOwned(Char mob,Hero h,Class<? extends Buff> type){
            Buff buff=mob.buff(type);
            check(buff instanceof Char.DeathAttribution&&((Char.DeathAttribution)buff).responsibleChar(mob)==h,
                    "actual native owned "+type.getSimpleName()+" effect");
        }
        private static void ordinary(CoopGeneratedRun r,int seat,Char mob,Char edge,int branch){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Weapon weapon=(Weapon)h.belongings.weapon;
            Unstable unstable=(Unstable)weapon.enchantment;
            int hp=peer.HP,enemyHP=mob.HP,edgeHP=edge.HP,pos=mob.pos,oldGrass=grass(r);
            int selfHP=h.HP=h.HT/2;
            if(branch==2){
                // Native Blooming needs a genuinely plantable cell.
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(mob.pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            }
            if(branch==14){
                // Sleeping enemy witnesses still have an actual native FOV.
                edge.fieldOfView=new boolean[r.floor.length()];
                r.floor.updateFieldOfView(edge,edge.fieldOfView);
                check(edge.fieldOfView[mob.pos]||edge.fieldOfView[h.pos],"native enemy witness sees attack");
            }
            if(branch==5)mob.HP=1;
            if(branch==4)Buff.affect(h,Kinetic.ConservedDamage.class).setBonus(7);
            long own=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            com.watabou.utils.Random.pushGenerator(seed(16,branch,false));
            int result;
            Weapon.Enchantment.forceProc(unstable);
            try{result=unstable.proc(weapon,h,mob,20);}
            finally {
                Weapon.Enchantment.clearForcedProc(unstable);
                com.watabou.utils.Random.popGenerator();
            }
            switch(branch){
                case 0:assertOwned(mob,h,Burning.class);break;
                case 1:check(h.buff(Blocking.BlockBuff.class)!=null&&h.shielding()>0,"native random Blocking owner barrier");break;
                case 2:check(grass(r)>oldGrass,"native random Blooming plants actual terrain");break;
                case 3:check(mob.buff(Chill.class)!=null,"native random Chilling");break;
                case 4:check(result==27&&h.buff(Kinetic.KineticTracker.class)!=null&&h.buff(Kinetic.ConservedDamage.class)==null,
                        "native random Kinetic spends conserved damage exactly once");break;
                case 5:
                    check(mob.buff(Corrupting.CorruptingTracker.class)!=null,"native random Corrupting tracker");
                    mob.damage(result,h,DamageTag.PHYSICAL,DamageTag.MELEE);
                    check(Corruption.ownerFor(mob)==h&&CoopParty.summonOwner(mob)==h,"native random lethal conversion owner");
                    break;
                case 6:check(mob.pos!=pos,"native random Elastic actual displacement");break;
                case 7:check(h.buff(Grim.GrimTracker.class)!=null,"native random Grim attacker tracker");break;
                case 8:check(mob.buff(Lucky.LuckProc.class)!=null,"native random Lucky target tracker");break;
                case 9:check(edge.HP<edgeHP,"native random Shocking conductive target");break;
                case 10:check(h.HP>selfHP,"native random Vampiric heals actual attacker");break;
                case 11:check(edge.HP<edgeHP,"native random Sweeping secondary target");break;
                case 12:assertOwned(mob,h,Poison.class);break;
                case 13:
                    check(h.buff(Vorpal.VorpalTracker.class)!=null,"native random Vorpal damage tracker");
                    mob.damage(result,h,DamageTag.PHYSICAL,DamageTag.MELEE);
                    assertOwned(mob,h,Bleeding.class);break;
                case 14:check(edge.buff(Terror.class)!=null&&edge.buff(Terror.class).object==h.id(),"native random Eldritch actual witness fear");break;
                case 15:check(mob.HP<enemyHP&&weapon.enchantment==unstable&&!weapon.hasCrystalEnchantment(),"native random Crystal bonus without changing physical Unstable source");break;
                default:throw new AssertionError("ordinary branch "+branch);
            }
            check(peer.HP==hp&&peer.buff(Terror.class)==null&&peer.buff(Vertigo.class)==null&&peer.buff(Burning.class)==null
                    &&peer.buff(Poison.class)==null&&peer.buff(Blocking.BlockBuff.class)==null&&r.party.combatStats().run(1-seat).dealt==other
                    &&r.party.combatStats().run(seat).dealt>=own,"actual random proc default protects peer and preserves owner accounting");
        }
        private static void rune(CoopGeneratedRun r,int seat,Char mob,Char edge,int branch){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Weapon weapon=(Weapon)h.belongings.weapon;
            int hp=peer.HP,edgeHP=edge.HP,pos=edge.pos;
            int selfHP=h.HP=h.HT/2;
            // Real native weapon mark hook. Each random branch is isolated,
            // then true ATTACK/ZAP tested independently through the authority.
            RuneMark.markAttack(h,mob,false,weapon.enchantment);
            RuneMark mark=RuneMark.forHero(mob,h);
            check(mark!=null&&mark.times==2&&mark.enchantments.containsKey(Unstable.class),"actual native Unstable mark and physical source");
            if(branch==5)edge.HP=1;
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=6;
            com.watabou.utils.Random.pushGenerator(seed(18,branch,branch==6||branch==9||branch==11));
            try { RuneMark.exploreForCoop(h,mob,RunemageSmoke.wand(h,0)); }
            finally {
                com.watabou.utils.Random.popGenerator();
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            }
            switch(branch){
                case 0:
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity field=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class);
                    check(field!=null&&field.provenOwnerAt(mob.pos)==h&&field.provenOwnerAt(edge.pos)==h&&field.provenOwnerAt(peer.pos)==h,
                            "native random electrical field on ALL original cells with caster provenance, even where ally is safe");break;
                case 1:assertOwned(mob,h,Burning.class);assertOwned(edge,h,Burning.class);break;
                case 2:check(h.buff(Barrier.class)!=null&&h.shielding()==12,"native random shield six per affected enemy");break;
                case 3:check(mob.buff(Roots.class)!=null&&edge.buff(Roots.class)!=null,"native random roots radius2");break;
                case 4:check(mob.buff(Chill.class)!=null&&edge.buff(Chill.class)!=null,"native random chill radius2");break;
                case 5:check(!edge.isAlive()&&h.buff(Kinetic.ConservedDamage.class)!=null&&h.buff(Kinetic.ConservedDamage.class).damageBonus()==6,"native random kill stores six damage only for owner");break;
                case 6:check(mob.buff(Doom.class)!=null||edge.buff(Doom.class)!=null,"native random 1/20 Doom");break;
                case 7:check(edge.pos!=pos,"native random rune displacement");break;
                case 8:check(mob.buff(Grim.GrimTracker.class)!=null&&edge.buff(Grim.GrimTracker.class)!=null,"native random Grim application");break;
                case 9:check(mob.buff(Lucky.LuckProc.class)!=null||edge.buff(Lucky.LuckProc.class)!=null,"native random 1/10 Luck");break;
                case 10:
                    check(h.buffs(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight.CharAwareness.class).size()==2,
                            "native random owner awareness per enemy");break;
                case 11:check(h.HP>=selfHP+6,"native random 1/10 owner healing");break;
                case 12:check(edge.HP==edgeHP-9,"native random six physical plus three magical damage");break;
                case 13:assertOwned(mob,h,Corrosion.class);assertOwned(edge,h,Corrosion.class);break;
                case 14:assertOwned(mob,h,Poison.class);assertOwned(edge,h,Poison.class);break;
                case 15:assertOwned(mob,h,Bleeding.class);assertOwned(edge,h,Bleeding.class);break;
                case 16:check(mob.buff(Vertigo.class)!=null&&edge.buff(Vertigo.class)!=null,"native random Eldritch direct fear");break;
                case 17:check(((RunemageSmoke.RuneAuditGnoll)edge).lastRune==4&&edge.HP==edgeHP-4,"native random Crystal rounds original 33% bonus");break;
                default:throw new AssertionError("rune branch "+branch);
            }
            check(mark.times==1&&peer.HP==hp&&peer.buff(Roots.class)==null&&peer.buff(Chill.class)==null
                    &&peer.buff(Bleeding.class)==null&&peer.buff(Burning.class)==null&&peer.buff(Poison.class)==null&&peer.buff(Vertigo.class)==null
                    &&peer.buff(Doom.class)==null&&peer.buff(Barrier.class)==null&&peer.buff(Kinetic.ConservedDamage.class)==null
                    &&h.buff(RuneMark.RuneSurge.class)!=null&&peer.buff(RuneMark.RuneSurge.class)==null,
                    "actual full random rune default protection and personal activation");
        }
        private static void pvp(CoopGeneratedRun r,int seat,Char mob,int branch){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopWandAreaSmoke.allowFriendlyFire(r);
            int peerHP=peer.HP;
            CoopDM300Smoke.event(r,()->{
                RuneMark.markAttack(h,mob,false,((Weapon)h.belongings.weapon).enchantment);
                com.watabou.utils.Random.pushGenerator(seed(18,branch,false));
                try{RuneMark.exploreForCoop(h,mob,RunemageSmoke.wand(h,0));}
                finally{com.watabou.utils.Random.popGenerator();}
            });
            Class<? extends Buff> type=branch==1?Burning.class:branch==13?Corrosion.class:branch==14?Poison.class:Bleeding.class;
            if(branch==0){
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity field=
                        (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class);
                check(field!=null&&field.provenOwnerAt(peer.pos)==h,"native consented Unstable electricity source");
                // At least one actual native field tick must apply paralysis or
                // damage before consent is withdrawn.
                for(int n=0;n<100&&peer.buff(Paralysis.class)==null&&peer.HP==peerHP;n++)CoopWandAreaSmoke.next(r);
                check(peer.HP<peerHP||peer.buff(Paralysis.class)!=null,"actual consented random field contacts partner");
            }else assertOwned(peer,h,type);
            CoopWandAreaSmoke.disableFriendlyFire(r,peer);
            peerHP=peer.HP;
            for(int n=0;n<100&&(branch==0||peer.buff(type)!=null);n++)CoopWandAreaSmoke.next(r);
            check(peer.HP==peerHP&&(branch==0||peer.buff(type)==null),"revoked permission blocks continuing owned random rune hazard");
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            boolean rune=args[1].equals("rune");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unstable-"),"0.3.2fix1",1006);
            if(args[1].equals("pvp")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int branch=Integer.parseInt(args[2]),cell=RunemageAdvancedSmoke.fixture(r,seat,"unstable",false);
                    pvp(r,seat,Actor.findChar(cell),branch);
                    System.out.println("PASS native Unstable consent/revocation seat="+seat+" branch="+branch);
                }
            }else if(args[2].equals("all"))for(int branch=0;branch<(rune?18:16);branch++)run(seat,rune,branch);
            else run(seat,rune,Integer.parseInt(args[2]));
        }
        private static void run(int seat,boolean rune,int branch)throws Exception{
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int cell=RunemageAdvancedSmoke.fixture(r,seat,"unstable",false);
                Hero h=r.party.heroes()[seat];
                Char mob=Actor.findChar(cell),edge=RunemageSmoke.edge(r,cell);
                if(rune&&branch==7)RunemageAdvancedSmoke.prepareElasticRune(r,seat,mob,edge);
                else if(!rune&&branch==6){
                    int[] line=CoopWandAreaSmoke.line(r);
                    CoopFirstShopSmoke.moveFixture(r,h,line[0]);mob.pos=line[1];r.party.refreshVision();
                }else if(!rune&&branch==11){
                    edge.pos=CoopTransitionSmoke.adjacent(r.floor,h.pos);r.party.refreshVision();
                }
                else if(!rune&&(branch==9||branch==14)){
                    int near=mob.pos+1;
                    check(r.floor.passable[near]&&Actor.findChar(near)==null,"adjacent conductive or sweeping target");
                    edge.pos=near;r.party.refreshVision();
                }
                CoopDM300Smoke.event(r,()->{
                    if(rune)rune(r,seat,mob,edge,branch);else ordinary(r,seat,mob,edge,branch);
                });
                StoneChoiceSmoke.frames(r);
            }
            System.out.println("PASS native full Unstable "+(rune?"rune":"ordinary")+" branch="+branch+" seat="+seat);
        }
    }

    public static final class RunemageAdvancedSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity> ELECTRIC=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class;
        private static final Class<Bleeding> BLEED=Bleeding.class;
        private static final Class<Corruption> CONVERT=Corruption.class;
        private static Weapon.Enchantment enchant(String e){
            switch(e){
                case "vorpal":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal();
                case "elastic":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic();
                case "shocking":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking();
                case "corrupting":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting();
                case "unstable":return new Unstable();
                default:throw new AssertionError("test effect "+e);
            }
        }
        public static int fixture(CoopGeneratedRun r,int seat,String type,boolean kill){
            int cell=RunemageSmoke.fixture(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            RunemageSmoke.prepare(r,h);
            h.belongings.weapon.level(5);
            ((Weapon)h.belongings.weapon).enchant(enchant(type));
            h.belongings.getItem(RingOfKing.class).applyEnchantment(null);
            RingOfArcana arcana=(RingOfArcana)new RingOfArcana().identify(false);
            arcana.level(type.equals("elastic")||type.equals("unstable")?3:10);
            check(arcana.collect(h.belongings.backpack),"physical native Arcana");
            equip(r,h,arcana,CoopEquipment.MISC);
            h.HP=h.HT=1000;peer.HP=peer.HT=1000;
            RunemageSmoke.RuneAuditGnoll mob=(RunemageSmoke.RuneAuditGnoll)Actor.findChar(cell);
            RunemageSmoke.RuneAuditGnoll edge=RunemageSmoke.edge(r,cell);
            if(type.equals("elastic")){
                int[] line=CoopWandAreaSmoke.line(r);
                CoopFirstShopSmoke.moveFixture(r,h,line[0]);
                mob.pos=line[1];cell=line[1];
            }
            if(type.equals("shocking")){
                // Genuine visible adjoining secondary target, in the native arc
                // range even before its rank-three Rune Blast.
                int width=r.floor.width(),near=cell+1;
                check(r.floor.passable[near]&&Actor.findChar(near)==null,"adjoining native target cell");
                edge.pos=near;
            }
            if(kill)mob.HP=1;
            else if(type.equals("corrupting")||type.equals("unstable"))mob.HP=mob.HT=1500;
            r.party.refreshVision();
            check(com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.coopEffect(true,enchant(type).getClass().getSimpleName())==enchant(type).getClass(),
                    "reviewed original rune available in actual pool");
            Buff.prolong(h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100f);
            return cell;
        }
        private static void mark(CoopGeneratedRun r,int seat,Char mob,String type){
            Hero h=r.party.heroes()[seat];
            int before=mob.HP,oldPos=mob.pos;long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            Char edge=RunemageSmoke.edge(r,mob.pos);int edgeHP=edge.HP;
            act(r,h,Kind.ATTACK,mob.id(),0,true);
            RuneMark mark=RuneMark.forHero(mob,h);
            check(mark!=null&&mark.times==2&&mark.enchantments.size()==1&&mark.enchantments.containsKey(enchant(type).getClass()),
                    "actual native weapon attack, original owner-specific rune");
            if(type.equals("vorpal")){
                check(mob.HP==before&&mob.buff(BLEED)!=null&&mob.buff(BLEED).level()>0&&mob.buff(BLEED).responsibleChar(mob)==h,
                        "native Vorpal replaces immediate hit with delayed owner bleed");
            }else if(type.equals("elastic"))check(mob.pos!=oldPos,"normal native enchantment physically pushes");
            else if(type.equals("shocking"))check(edge.HP<edgeHP&&r.party.combatStats().run(seat).dealt-dealt==before-mob.HP+edgeHP-edge.HP
                    &&r.party.combatStats().run(1-seat).dealt==other,"original secondary lightning from real attack and owner accounting");
            else if(type.equals("unstable"))check(mob.isAlive()&&mob.alignment==Char.Alignment.ENEMY,"native random ordinary hit remains live for follow-up");
            else check(mob.HP<before&&mob.alignment==Char.Alignment.ENEMY,"nonlethal Corrupting hit remains native enemy");
        }
        public static int prepareElasticRune(CoopGeneratedRun r,int seat,Char mob,Char edge){
            Hero h=r.party.heroes()[seat];
            int[] line=CoopWandAreaSmoke.line(r);
            CoopFirstShopSmoke.moveFixture(r,h,line[0]);
            mob.pos=line[2];edge.pos=line[3];r.party.refreshVision();
            return edge.pos;
        }
        private static void blast(CoopGeneratedRun r,int seat,Char mob,Char edge,String type){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int hp=peer.HP,oldPos=edge.pos;
            if(type.equals("elastic"))oldPos=prepareElasticRune(r,seat,mob,edge);
            int charge=RunemageSmoke.wand(h,0).curCharges;
            RunemageSmoke.zap(r,h,0,mob.pos);
            check(RuneMark.forHero(mob,h)!=null&&RuneMark.forHero(mob,h).times==1
                    &&RunemageSmoke.wand(h,0).curCharges+RunemageSmoke.wand(h,0).partialCharge<=charge-.5f,
                    "real native zap consumes one mark activation and charges minus actual refund");
            if(type.equals("vorpal")){
                check(edge.buff(BLEED)!=null&&edge.buff(BLEED).level()==6f&&edge.buff(BLEED).responsibleChar(edge)==h
                        &&peer.buff(BLEED)==null&&peer.HP==hp,
                        "native rune bleeding exact 4+2n and owner, no peer effect");
            }else if(type.equals("shocking")){
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity electricity=
                        (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(ELECTRIC);
                check(electricity!=null&&electricity.provenOwnerAt(edge.pos)==h&&electricity.provenOwnerAt(mob.pos)==h&&peer.HP==hp,
                        "original native electrical field on enemies, caster provenance and no friendly damage");
            }else if(type.equals("unstable")){
                check(h.buff(RuneMark.RuneSurge.class)!=null&&peer.buff(RuneMark.RuneSurge.class)==null&&peer.HP==hp,
                        "native random rune activates personal surge and protects peer");
            }else if(type.equals("elastic")){
                check(edge.pos!=oldPos&&peer.HP==hp&&mob instanceof RunemageSmoke.RuneAuditGnoll
                        &&((RunemageSmoke.RuneAuditGnoll)mob).ownerId==h.id(),
                        "real RuneMark pushes secondary enemy, center native wand packet and peer protected");
            }
        }
        private static void doom(CoopGeneratedRun r,int seat,Char mob,Char edge){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int hp=peer.HP;
            // Probe actual native mark explosions with isolated random scopes,
            // preserving the 1/20 Doom roll rather than forcing the buff.
            // Attacks create each mark through the original weapon.
            for(int seed=0;seed<100&&edge.buff(Doom.class)==null;seed++){
                if(RuneMark.forHero(mob,h)==null){
                    Buff.prolong(h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100f);
                    act(r,h,Kind.ATTACK,mob.id(),0,true);
                }
                CoopConsumableSmoke.waitDue(r,h);
                Wand wand=RunemageSmoke.wand(h,0);
                // Isolated fixture replenishes only when empty to let each
                // deterministic probe pay the original actual wand cost.
                if(wand.curCharges<=0){wand.curCharges=wand.maxCharges;wand.partialCharge=0;}
                int charge=wand.curCharges;long spent=h.actionSpendCount();
                com.watabou.utils.Random.pushGenerator(seed);
                try{RunemageSmoke.zap(r,h,0,mob.pos);}
                finally{com.watabou.utils.Random.popGenerator();}
                check(h.actionSpendCount()>spent&&wand.curCharges+wand.partialCharge<=charge-.5f,
                        "native scheduled wand action and original net charge on Doom probe");
                check(mob.isAlive()&&edge.isAlive(),"native low-level fixture survives repeated mark explosions");
            }
            check(edge.buff(Doom.class)!=null&&peer.buff(Doom.class)==null&&peer.HP==hp,
                    "original random Corrupting rune Doom on native area target, never an ally by default");
        }
        private static void convertedAttack(CoopGeneratedRun r,int seat,Char ally,Char enemy){
            int initial=enemy.HP;
            for(int seed=0;seed<16&&enemy.HP==initial;seed++){
                int hp=enemy.HP;long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                com.watabou.utils.Random.pushGenerator(seed);
                try{
                    Buff.affect(ally,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class);
                    check(ally.attack(enemy,1f,0f,1f,DamageTag.PHYSICAL,DamageTag.MELEE),"true converted mob attacks real enemy");
                }finally{com.watabou.utils.Random.popGenerator();}
                check(r.party.combatStats().run(seat).dealt-before==hp-enemy.HP&&r.party.combatStats().run(1-seat).dealt==other,
                        "actual settled damage, including native armor absorption, credits owner");
            }
            check(enemy.HP<initial,"genuine converted attack penetrates native enemy armor");
        }
        private static void convert(CoopGeneratedRun r,int seat,Char mob,Char edge){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            act(r,h,Kind.ATTACK,mob.id(),0,true);
            check(mob.alignment==Char.Alignment.ALLY&&mob.buff(CONVERT)!=null&&Corruption.ownerFor(mob)==h
                    &&CoopParty.summonOwner(mob)==h&&mob.HP==mob.HT,"native lethal Corrupting conversion and full healing actual owner");
            check(r.driver.journal().snapshot(seat).entity(mob.id()).summonOwnerSlot==seat,"public actual converted owner");
            CoopDM300Smoke.event(r,()->{
                convertedAttack(r,seat,mob,edge);
                Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class);
                check(h.attack(edge,1f,0f,1f,DamageTag.PHYSICAL,DamageTag.MELEE),"actual nonlethal Corrupting attack");
                check(edge.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting.CorruptingTracker.class)!=null,"native temporary lethal tracker");
                edge.damage(100000,peer,DamageTag.PHYSICAL,DamageTag.MELEE);
                check(!edge.isAlive()&&edge.buff(CONVERT)==null,"another seat's unrelated lethal hit cannot hijack pending Corrupting conversion");
            });
        }
        private static void pvp(CoopGeneratedRun r,int seat,Char mob,Char edge,String type){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(type.equals("elastic")){
                int[] line=CoopWandAreaSmoke.line(r);
                CoopFirstShopSmoke.moveFixture(r,h,line[0]);CoopFirstShopSmoke.moveFixture(r,peer,line[1]);r.party.refreshVision();
                int pos=peer.pos,hp=peer.HP;
                act(r,h,Kind.ATTACK,peer.id(),0,false);
                check(peer.pos==pos&&peer.HP==hp,"default no hostile peer displacement");
                CoopWandAreaSmoke.allowFriendlyFire(r);
                act(r,h,Kind.ATTACK,peer.id(),0,true);
                check(peer.pos!=pos&&RuneMark.forHero(peer,h)!=null,"consented actual native Elastic push and own mark");
                CoopWandAreaSmoke.disableFriendlyFire(r,peer);
                hp=peer.HP;
                act(r,h,Kind.ZAP_WAND,handle(r,h,RunemageSmoke.wand(h,0)),peer.pos,false);
                check(peer.HP==hp,"revoked friendly target cannot trigger marked enemy cast");
                return;
            }
            mark(r,seat,mob,type);blast(r,seat,mob,edge,type);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            if(type.equals("shocking")){
                int hp=peer.HP;
                Buff.prolong(h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100f);
                act(r,h,Kind.ATTACK,mob.id(),0,true);
                check(peer.HP<hp,"consented native chain connects to peer");
            }
            RunemageSmoke.zap(r,h,1,mob.pos);
            if(type.equals("vorpal"))check(peer.buff(BLEED)!=null&&peer.buff(BLEED).responsibleChar(peer)==h,"consented native rune bleed owner");
            else{
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity field=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(ELECTRIC);
                check(field!=null&&field.provenOwnerAt(peer.pos)==h,"consented native electrical field at peer");
            }
            CoopWandAreaSmoke.disableFriendlyFire(r,peer);int hp=peer.HP;
            for(int n=0;n<35;n++)CoopWandAreaSmoke.next(r);
            check(peer.HP==hp&&(type.equals("shocking")||peer.buff(BLEED)==null),
                    "revoked consent blocks ongoing native owner field or bleed");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1],mode=args[2];boolean actual=args.length>4&&args[4].equals("actual"),convertMode=type.equals("convert");
            String effect=convertMode?"corrupting":type;
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-advanced-runes-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle b=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat];Char mob=(Char)Actor.findById(b.getInt("proof_mob")),edge=(Char)Actor.findById(b.getInt("proof_edge"));
                        check(actual&&h.heroClass==HeroClass.PRINCESS&&h.subClass==HeroSubClass.RUNEMAGE&&mob!=null,"fresh native owner class");
                        if(convertMode){
                            check(Corruption.ownerFor(mob)==h&&CoopParty.summonOwner(mob)==h
                                    &&r.driver.journal().snapshot(seat).entity(mob.id()).summonOwnerSlot==seat,"restored true corrupted actor owner");
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll fresh=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll();
                            fresh.pos=CoopTransitionSmoke.adjacent(r.floor,mob.pos);fresh.HP=fresh.HT=500;fresh.defenseSkill=0;
                            fresh.state=fresh.SLEEPING;com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(fresh,90f);
                            CoopDM300Smoke.event(r,()->convertedAttack(r,seat,mob,fresh));
                        }else{
                            check(edge!=null&&edge.pos==b.getInt("proof_edge_pos"),"restored real area target or displacement");
                            if(type.equals("vorpal"))check(edge.buff(BLEED)!=null&&edge.buff(BLEED).responsibleChar(edge)==h,"fresh native rune bleed source");
                            if(type.equals("shocking")){
                                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity field=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(ELECTRIC);
                                check(field!=null&&field.provenOwnerAt(edge.pos)==h,"restored native electric field provenance");
                            }
                            if(type.equals("unstable")){
                                RuneMark restored=RuneMark.forHero(mob,h);
                                check(h.belongings.weapon instanceof Weapon&&((Weapon)h.belongings.weapon).enchantment instanceof Unstable
                                        &&restored!=null&&restored.times==1&&restored.enchantments.containsKey(Unstable.class),
                                        "fresh JVM exact physical random enchant and remaining owner rune");
                                int hp=r.party.heroes()[1-seat].HP;
                                RunemageSmoke.zap(r,h,1,mob.pos);
                                check(RuneMark.forHero(mob,h)==null&&r.party.heroes()[1-seat].HP==hp,
                                        "restored random mark actually detonates with owner isolation");
                            }
                            if(type.equals("corrupting"))check(edge.buff(Doom.class)!=null,"restored actual native rune Doom");
                            if(type.equals("vorpal")||type.equals("shocking")){
                                int hp=edge.HP,combined=mob.HP+edge.HP;
                                long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                                for(int n=0;n<100&&edge.HP==hp;n++)CoopWandAreaSmoke.next(r);
                                check(edge.HP<hp&&r.party.combatStats().run(seat).dealt-before==combined-mob.HP-edge.HP
                                        &&r.party.combatStats().run(1-seat).dealt==other,"native saved effect ticks on actual enemies credit only old owner");
                            }
                        }
                        StoneChoiceSmoke.frames(r);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.PRINCESS:HeroClass.WARRIOR,actual?HeroClass.PRINCESS:HeroClass.MAGE)){
                int cell=fixture(r,seat,effect,convertMode);
                Char mob=Actor.findChar(cell),edge=RunemageSmoke.edge(r,cell);
                if(convertMode)convert(r,seat,mob,edge);
                else if(mode.equals("pvp"))pvp(r,seat,mob,edge,effect);
                else{
                    mark(r,seat,mob,effect);blast(r,seat,mob,edge,effect);
                    if(effect.equals("corrupting"))doom(r,seat,mob,edge);
                }
                StoneChoiceSmoke.frames(r);
                if(mode.equals("write")){
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("proof_mob",mob.id());b.put("proof_edge",edge.id());b.put("proof_edge_pos",edge.pos);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(b);}
                }
            }
            System.out.println("PASS native advanced rune "+type+" "+mode+" seat="+seat+" actual="+actual);
        }
    }

    public static final class RunemageSmoke {
        public static final class RuneAuditGnoll extends com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll {
            public int packets,lastRune,ownerId;
            @Override public void damage(int amount,Object source,DamageTag... tags){
                if(source==com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon.INSTANCE){
                    packets++;lastRune=amount;
                    Char owner=CoopParty.active().combatStats().originFor(this,source);
                    ownerId=owner==null?0:owner.id();
                }
                super.damage(amount,source,tags);
            }
        }
        static void starter(CoopGeneratedRun r,Hero h){
            if(h.heroClass!=HeroClass.PRINCESS){
                h.heroClass=HeroClass.PRINCESS;h.talents.clear();Talent.initClassTalents(h);
                Weapon bracer=(Weapon)new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Bracer().identify(false);
                check(bracer.collect(h.belongings.backpack),"physical native bracer");equip(r,h,bracer,CoopEquipment.PRIMARY);
                RingOfKing ring=(RingOfKing)new RingOfKing().identify(false);
                check(ring.collect(h.belongings.backpack),"physical native royal ring");equip(r,h,ring,CoopEquipment.RING);
            }
            if(h.lvl<20)h.upLevel(20-h.lvl);
            ((Weapon)h.belongings.weapon).enchant(new Blocking());
            h.belongings.getItem(RingOfKing.class).applyEnchantment(new Chilling());
            for(int lvl=0;lvl<2;lvl++){
                Wand wand=(Wand)new WandOfMagicMissile().identify(false);wand.level(lvl);wand.curCharges=wand.maxCharges;
                check(wand.collect(h.belongings.backpack),"distinct physical native wands");
            }
            check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(h.belongings.backpack),"actual talent inspiration");
        }
        public static int fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int cell=CoopWandAreaSmoke.blastCenter(r),width=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,owner,cell-1);
            CoopFirstShopSmoke.moveFixture(r,peer,cell-width-1);
            starter(r,owner);starter(r,peer);
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=10;
            check(r.party.ledger().registerBoss(10,0,83412),"fixture native Tengu receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),owner.pos);
            int id=-1;for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==owner.pos)id=heap.itemHandle;
            act(r,owner,Kind.PICKUP_ITEM,id,0,true);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.masteryUnlocked(),"native mastery unlocked");
            RuneAuditGnoll mob=new RuneAuditGnoll();mob.HP=mob.HT=500;mob.defenseSkill=0;mob.pos=cell;mob.state=mob.SLEEPING;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(mob,90f);
            // Additional genuine mob exactly two cells away, beyond rank 0/1 blast.
            com.watabou.utils.PathFinder.buildDistanceMap(cell,r.floor.passable,2);
            int outer=-1;
            for(int i=0;i<r.floor.length();i++)if(com.watabou.utils.PathFinder.distance[i]==2&&r.floor.passable[i]
                    &&!r.floor.pit[i]&&r.floor.traps.get(i)==null&&r.floor.getTransition(i)==null&&Actor.findChar(i)==null){outer=i;break;}
            check(outer>=0,"rank3 radius2 native target");
            RuneAuditGnoll edge=new RuneAuditGnoll();edge.HP=edge.HT=500;edge.defenseSkill=0;edge.pos=outer;edge.state=edge.SLEEPING;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(edge,90f);
            r.party.refreshVision();return cell;
        }
        public static Wand wand(Hero h,int level){
            for(Item item:h.belongings)if(item.getClass()==WandOfMagicMissile.class&&item.level()==level)return (Wand)item;
            throw new AssertionError("physical wand missing "+level);
        }
        static RuneAuditGnoll edge(CoopGeneratedRun r,int center){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs)if(mob instanceof RuneAuditGnoll&&mob.pos!=center)return (RuneAuditGnoll)mob;
            throw new AssertionError("outer target missing");
        }
        private static void prepare(CoopGeneratedRun r,Hero h){
            act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.RUNEMAGE.ordinal()+1,0,true);
            Item inspiration=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class);
            act(r,h,Kind.USE_INSPIRATION,handle(r,h,inspiration),3,true);
            for(Talent t:new Talent[]{Talent.DARKMARK,Talent.RUNE_BLAST,Talent.RUNE_SURGE})PrincessStarterSmoke.rank(r,h,t,3);
            check(h.subClass==HeroSubClass.RUNEMAGE,"native subclass selected");
        }
        private static void mark(CoopGeneratedRun r,Hero h,RuneAuditGnoll mob){
            for(int n=0;n<4&&RuneMark.forHero(mob,h)==null;n++)act(r,h,Kind.ATTACK,mob.id(),0,true);
            RuneMark mark=RuneMark.forHero(mob,h);
            check(mark!=null&&mark.times==2&&mark.enchantments.size()==2&&mark.enchantments.containsKey(Blocking.class)&&mark.enchantments.containsKey(Chilling.class)
                    &&mob.buff(Hex.class)!=null&&mob.buff(Vulnerable.class)!=null&&mob.buff(Weakness.class)!=null,
                    "actual normal native hit accumulates two physical runes and three DARKMARK debuffs");
        }
        private static void zap(CoopGeneratedRun r,Hero h,int level,int cell){
            act(r,h,Kind.ZAP_WAND,handle(r,h,wand(h,level)),cell,true);
        }
        private static void beforeSave(CoopGeneratedRun r,int seat,int cell){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];RuneAuditGnoll mob=(RuneAuditGnoll)Actor.findChar(cell),edge=edge(r,cell);
            prepare(r,owner);prepare(r,peer);
            // Turn/skill legitimacy, same mob separate marks, owner-based charge/rewards.
            act(r,owner,Kind.ATTACK,peer.id(),0,false);
            mark(r,owner,mob);
            int before=mob.packets;
            zap(r,peer,0,cell);
            check(mob.packets==before&&RuneMark.forHero(mob,owner).times==2&&peer.buff(RuneMark.RuneSurge.class)==null,
                    "peer's ordinary wand hits marked mob without stealing or consuming another player's mark");
            mark(r,peer,mob);
            check(RuneMark.forHero(mob,owner)!=RuneMark.forHero(mob,peer),"two owner marks on the same native mob");
            float base=Weapon.Enchantment.genericProcChanceMultiplier(owner),peerBase=Weapon.Enchantment.genericProcChanceMultiplier(peer);
            int peerHP=peer.HP,peerShield=peer.shielding(),peerPackets=edge.packets;
            long other=r.party.combatStats().run(1-seat).dealt;
            Wand charge=wand(owner,1);charge.curCharges=1;charge.partialCharge=0;
            Wand peerCharge=wand(peer,1);peerCharge.curCharges=1;peerCharge.partialCharge=0;
            zap(r,owner,0,cell);
            int expected=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth()/2*2;
            check(mob.packets==before+1&&mob.lastRune==expected&&mob.ownerId==owner.id()&&edge.packets==peerPackets+1&&edge.ownerId==owner.id()&&edge.lastRune==expected,
                    "actual native rank3 radius2 and exact rune damage packet attributed to owner");
            check(RuneMark.forHero(mob,owner).times==1&&RuneMark.forHero(mob,peer).times==2
                    &&mob.buff(Chill.class)!=null&&edge.buff(Chill.class)!=null&&owner.shielding()>=12
                    &&peer.HP==peerHP&&peer.shielding()<=peerShield&&peer.buff(Chill.class)==null,
                    "native independent two-hit counters, 6 shield per victim, chilled enemies only");
            check(charge.curCharges+charge.partialCharge>=1.5f&&peerCharge.curCharges+peerCharge.partialCharge<1.5f,
                    "actual Rune Blast half charge goes to own physical wand only");
            check(owner.buff(RuneMark.RuneSurge.class)!=null&&peer.buff(RuneMark.RuneSurge.class)==null
                    &&Math.abs(Weapon.Enchantment.genericProcChanceMultiplier(owner)-base*2)<.001f
                    &&Math.abs(Weapon.Enchantment.genericProcChanceMultiplier(peer)-peerBase)<.001f
                    &&r.party.combatStats().run(1-seat).dealt==other,
                    "native 100 percent own RuneSurge multiplier, no partner reward");
            StoneChoiceSmoke.frames(r);
            check(r.driver.journal().snapshot(seat).entity(mob.id()).runeMarkOwners==3,
                    "same mob public dual mark bitmask on visible entities");
        }
        private static void afterSave(CoopGeneratedRun r,int seat,int cell,boolean different){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];RuneAuditGnoll mob=(RuneAuditGnoll)Actor.findChar(cell);
            check(owner.subClass==HeroSubClass.RUNEMAGE&&peer.subClass==HeroSubClass.RUNEMAGE&&owner.pointsInTalent(Talent.RUNE_BLAST)==3
                    &&RuneMark.forHero(mob,owner).times==1&&RuneMark.forHero(mob,peer).times==2&&owner.buff(RuneMark.RuneSurge.class)!=null,
                    "native state prior to final blast");
            int packets=mob.packets,expected=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth()/2*2;
            check(wand(owner,different?1:0).curCharges>0,"legitimate remaining charge for second physical wand cast");
            zap(r,owner,different?1:0,cell);
            check(mob.packets==packets+1&&mob.lastRune==expected+(different?10:0)&&mob.ownerId==owner.id()
                    &&RuneMark.forHero(mob,owner)==null&&RuneMark.forHero(mob,peer).times==2,
                    "exact native second blast same/different physical wand and separate owner mark");
            zap(r,peer,0,cell);
            check(mob.packets==packets+2&&mob.lastRune==expected&&mob.ownerId==peer.id()&&RuneMark.forHero(mob,peer).times==1
                    &&peer.buff(RuneMark.RuneSurge.class)!=null,"partner may independently activate own mark");
            StoneChoiceSmoke.frames(r);
            check(r.driver.journal().snapshot(seat).entity(mob.id()).runeMarkOwners==(1<<(1-seat)),"owner mask after independent consumption");
        }
        private static void hazards(CoopGeneratedRun r,int seat,int cell){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            RuneAuditGnoll mob=(RuneAuditGnoll)Actor.findChar(cell),edge=edge(r,cell);
            prepare(r,owner);
            ((Weapon)owner.belongings.weapon).enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing());
            owner.belongings.getItem(RingOfKing.class).applyEnchantment(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous());
            for(int n=0;n<4&&RuneMark.forHero(mob,owner)==null;n++)act(r,owner,Kind.ATTACK,mob.id(),0,true);
            check(RuneMark.forHero(mob,owner)!=null&&RuneMark.forHero(mob,owner).enchantments.size()==2,"native harmful runes");
            int hp=peer.HP;
            zap(r,owner,0,cell);
            Burning burning=edge.buff(Burning.class);Poison poison=edge.buff(Poison.class);
            check(burning!=null&&poison!=null&&burning.responsibleChar(edge)==owner&&poison.responsibleChar(edge)==owner
                    &&peer.HP==hp&&peer.buff(Burning.class)==null&&peer.buff(Poison.class)==null,
                    "radius2 native burning and delayed venom take exact owner source, safe by default");
            CoopWandAreaSmoke.allowFriendlyFire(r);
            zap(r,owner,1,cell);
            check(peer.buff(Burning.class)!=null&&peer.buff(Poison.class)!=null
                    &&peer.buff(Burning.class).responsibleChar(peer)==owner&&peer.buff(Poison.class).responsibleChar(peer)==owner,
                    "consensual native radius2 effects actually reach partner");
            CoopWandAreaSmoke.disableFriendlyFire(r,peer);
            hp=peer.HP;
            long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            for(int n=0;n<12&&(peer.buff(Burning.class)!=null||peer.buff(Poison.class)!=null);n++)act(r,peer,Kind.WAIT,-1,0,true);
            check(peer.HP==hp&&peer.buff(Burning.class)==null&&peer.buff(Poison.class)==null,
                    "revoked consent cancels future attributed rune DoTs");
            check(r.party.combatStats().run(seat).dealt>dealt&&r.party.combatStats().run(1-seat).dealt==other,
                    "genuine continuing enemy damage credited to actual runemage only");
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean different=Boolean.parseBoolean(args[1]);
            String mode=args[2];boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-runemage-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle b=store.read();int cell=b.getInt("runeProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        check(actual&&r.party.heroes()[0].heroClass==HeroClass.PRINCESS&&r.party.heroes()[1].heroClass==HeroClass.PRINCESS,
                                "fresh JVM genuine native Princess classes");
                        afterSave(r,seat,cell,different);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.PRINCESS:HeroClass.WARRIOR,actual?HeroClass.PRINCESS:HeroClass.MAGE)){
                int cell=fixture(r,seat);
                if(mode.equals("hazards")){hazards(r,seat,cell);System.out.println("PASS native Runemage DoTs and FF revocation seat="+seat);return;}
                beforeSave(r,seat,cell);
                if(mode.equals("write")){
                    check(actual,"diagnostic-only class gate");
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("runeProof",cell);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(b);}
                }else afterSave(r,seat,cell,different);
            }
            System.out.println("PASS native Runemage dual owner and physical wand identity seat="+seat+" different="+different+" "+mode+" actual="+actual);
        }
    }

    public static final class PrincessArmorSmoke {
        public static int fixture(CoopGeneratedRun r,int seat,boolean taboo,boolean killOnly){
            int cell=PrincessStarterSmoke.fixture(r,seat,true,false,false);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            // Controlled native damage fixture: infinite accuracy is not armor bypass.
            // A real upgraded bracer prevents low random damage minus Gnoll DR from
            // falsely failing the guaranteed-kill/refund test (including TCP).
            if(!taboo) owner.belongings.weapon().level(10);
            CoopTransitionSmoke.clearThreats(r);
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=10;
            check(r.party.ledger().registerBoss(10,0,97311),"physical native Tengu receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),owner.pos);
            int id=-1;for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==owner.pos)id=heap.itemHandle;
            act(r,owner,Kind.PICKUP_ITEM,id,0,true);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.masteryUnlocked()&&r.party.crownUnlocked(),"actual native Crown and Tengu receipts");
            check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(owner.belongings.backpack),"actual T4 inspiration");
            RingOfHaste haste=(RingOfHaste)new RingOfHaste().identify(false),peerHaste=(RingOfHaste)new RingOfHaste().identify(false);
            check(haste.collect(owner.belongings.backpack)&&peerHaste.collect(peer.belongings.backpack),"physical two private haste rings");
            equip(r,owner,haste,CoopEquipment.MISC);equip(r,peer,peerHaste,CoopEquipment.MISC);
            RunemageSmoke.RuneAuditGnoll mob=new RunemageSmoke.RuneAuditGnoll();mob.HT=500;mob.HP=killOnly?1:500;mob.defenseSkill=0;
            mob.pos=cell;mob.state=mob.SLEEPING;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(mob,90f);
            r.party.refreshVision();
            int radius=taboo?4:2;
            boolean[] explodable=new boolean[r.floor.length()];
            com.watabou.utils.BArray.not(r.floor.solid,explodable);
            com.watabou.utils.BArray.or(r.floor.flamable,explodable,explodable);
            com.watabou.utils.PathFinder.buildDistanceMap(cell,explodable,radius);
            int outer=-1;
            for(int i=0;i<r.floor.length();i++)if(com.watabou.utils.PathFinder.distance[i]==radius&&r.floor.passable[i]&&owner.fieldOfView[i]
                    &&!r.floor.pit[i]&&r.floor.traps.get(i)==null&&r.floor.getTransition(i)==null&&Actor.findChar(i)==null
                    &&!r.floor.adjacent(owner.pos,i)){outer=i;break;}
            check(outer>=0,"visible non-adjacent native mob");
            RunemageSmoke.RuneAuditGnoll edge=new RunemageSmoke.RuneAuditGnoll();edge.HT=edge.HP=500;edge.defenseSkill=0;edge.pos=outer;edge.state=edge.SLEEPING;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(edge,90f);
            r.party.refreshVision();return cell;
        }
        /** The actual Crown selection happens through the native authority.
         * Only the initial charge is a fixture for the exact 100% branch. */
        public static void prechargeTaboo(CoopGeneratedRun r,int seat){
            Hero owner=r.party.heroes()[seat];
            act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            ((ClassArmor)owner.belongings.armor).charge=100f;
        }
        private static void prepare(CoopGeneratedRun r,int seat,boolean taboo){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            act(r,owner,Kind.CHOOSE_SUBCLASS,(taboo?HeroSubClass.RUNEMAGE:HeroSubClass.COMBATMASTER).ordinal()+1,0,true);
            RingOfHaste haste=owner.belongings.getItem(RingOfHaste.class),peerHaste=peer.belongings.getItem(RingOfHaste.class);
            int initial=haste.buffedLvl(),peerLevel=peerHaste.buffedLvl();
            float base=RingOfHaste.speedMultiplier(owner),peerBase=RingOfHaste.speedMultiplier(peer);
            PrincessStarterSmoke.rank(r,owner,Talent.RING_BOND,3);
            check(haste.buffedLvl()==initial+3&&peerHaste.buffedLvl()==peerLevel
                    &&Math.abs(RingOfHaste.speedMultiplier(owner)-base*(float)Math.pow(1.175,3))<.001f
                    &&Math.abs(RingOfHaste.speedMultiplier(peer)-peerBase)<.001f,"actual native RING_BOND only owner's lower ring and speed");
            RingOfKing royal=owner.belongings.getItem(RingOfKing.class);
            remove(r,owner,royal);
            check(haste.buffedLvl()==initial,"native royal ring must be worn");
            equip(r,owner,royal,CoopEquipment.RING);
            check(haste.buffedLvl()==initial+3,"native royal ring re-equip restores bonus");
            act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,4,0,false);
            act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,taboo?2:3,0,true);
            check(owner.belongings.armor instanceof PrincessArmor,
                    "native physical crown evolves the owner's princess armor");
            check(taboo?owner.armorAbility instanceof TabooMagic:owner.armorAbility instanceof KingBlade,"actual requested native ability");
            Item inspiration=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class);
            act(r,owner,Kind.USE_INSPIRATION,handle(r,owner,inspiration),4,true);
            for(Talent t:taboo?new Talent[]{Talent.ELEMENT_CURSE,Talent.AFFLICTED_ILLNESS,Talent.SPREAD_PAIN}
                    :new Talent[]{Talent.KING_GAZE,Talent.KING_POWER,Talent.KING_MIGHT})PrincessStarterSmoke.rank(r,owner,t,4);
            act(r,peer,Kind.TARGET_ARMOR_ABILITY,owner.pos,0,false);
        }
        private static void taboo(CoopGeneratedRun r,int seat,int cell){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            ClassArmor armor=(ClassArmor)owner.belongings.armor;RunemageSmoke.RuneAuditGnoll mob=(RunemageSmoke.RuneAuditGnoll)Actor.findChar(cell),
                    edge=RunemageSmoke.edge(r,cell);
            // Physically strike the target to create an actual native rune mark.
            for(int n=0;n<4&&RuneMark.forHero(mob,owner)==null;n++)act(r,owner,Kind.ATTACK,mob.id(),0,true);
            check(RuneMark.forHero(mob,owner)!=null,"real mark on target");
            armor.charge=100f;
            float cost=owner.armorAbility.chargeUse(owner);
            int hp=peer.HP,packets=mob.packets;
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,owner.pos,0,false);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,peer.pos,0,false);
            check(armor.charge==100f,"native ally excluded even with room consent");
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            check(Math.abs(armor.charge-(100f-cost))<.001f&&owner.cooldown()==1f
                    &&RuneMark.forHero(mob,owner)==null&&mob.packets==packets+1&&mob.ownerId==owner.id(),
                    "exact native charge/time and own rune detonation");
            for(Char enemy:new Char[]{mob,edge}){
                check(enemy.buff(Weakness.class)!=null&&enemy.buff(Vulnerable.class)!=null&&enemy.buff(Hex.class)!=null&&enemy.buff(Roots.class)!=null&&enemy.buff(Cripple.class)!=null
                        &&(enemy.buff(Burning.class)!=null||enemy.buff(Chill.class)!=null)&&enemy.buff(Poison.class)!=null&&enemy.buff(Bleeding.class)!=null
                        &&enemy.buff(Poison.class).responsibleChar(enemy)==owner&&enemy.buff(Bleeding.class).responsibleChar(enemy)==owner,
                        "actual native full-charge spread and all rank4 debuffs, poison and bleed proven source");
            }
            check(peer.HP==hp&&peer.buff(Poison.class)==null&&peer.buff(Bleeding.class)==null&&peer.buff(Weakness.class)==null,
                    "native spell excludes allied players");
            CoopWandAreaSmoke.disableFriendlyFire(r,peer);
            float outer=edge.buff(Weakness.class).cooldown(),left=armor.charge;
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            check(armor.charge<left&&edge.buff(Weakness.class).cooldown()<=outer&&mob.buff(Weakness.class).cooldown()>outer,
                    "partial-charge native second cast cannot spread or refresh neighboring mob");
            StoneChoiceSmoke.frames(r);
        }
        private static void king(CoopGeneratedRun r,int seat,int cell){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            ClassArmor armor=(ClassArmor)owner.belongings.armor;RunemageSmoke.RuneAuditGnoll mob=(RunemageSmoke.RuneAuditGnoll)Actor.findChar(cell),edge=RunemageSmoke.edge(r,cell);
            armor.charge=100f;
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,edge.pos,0,false);
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,peer.pos,0,false);
            check(armor.charge==100f,"nonadjacent or allied target rejected");
            int hp=mob.HP;long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            mob.defenseSkill=Integer.MAX_VALUE;
            float cost=owner.armorAbility.chargeUse(owner);
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            check(mob.HP<hp&&mob.HP>0&&Math.abs(armor.charge-(100f-cost))<.001f&&owner.cooldown()==1f
                    &&owner.buff(MindVision.class)!=null&&peer.buff(MindVision.class)==null
                    &&mob.buff(KingBlade.Disarm.class)!=null&&edge.buff(KingBlade.Disarm.class)!=null&&peer.buff(KingBlade.Disarm.class)==null,
                    "native guaranteed hit even extreme defense, fixed action, living target disarm and owner gaze");
            check(r.party.combatStats().run(seat).dealt-dealt==hp-mob.HP&&r.party.combatStats().run(1-seat).dealt==other,
                    "actual King's Blade damage credited to owner");
            check(edge.attackProc(peer,10,DamageTag.PHYSICAL)==0,"native disarm suppresses actual ordinary mob physical attack against allies");
            mob.HP=1; // controlled kill-path fixture, not a player grant.
            // A real remaining charge budget (native first strike cost=50).
            CoopFirstShopSmoke.untilDue(r,owner);
            float charge=armor.charge;
            act(r,owner,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            check(!mob.isAlive()&&Math.abs(armor.charge-(charge-cost+20f))<.001f
                    &&edge.buff(KingBlade.Disarm.class)!=null,"native guaranteed kill refunds exact rank4 twenty charge and refreshes other visible disarm: alive="+mob.isAlive()+" charge="+armor.charge+" before="+charge+" cost="+cost+" disarm="+edge.buff(KingBlade.Disarm.class));
            StoneChoiceSmoke.frames(r);
        }
        private static void restored(CoopGeneratedRun r,int seat,boolean taboo,com.watabou.utils.Bundle proof){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(owner.heroClass==HeroClass.PRINCESS&&owner.belongings.armor instanceof PrincessArmor&&owner.pointsInTalent(Talent.RING_BOND)==3
                    &&owner.belongings.getItem(RingOfHaste.class).buffedLvl()==3&&peer.belongings.getItem(RingOfHaste.class).buffedLvl()==0
                    &&Math.abs(((ClassArmor)owner.belongings.armor).charge-proof.getFloat("charge"))<.001f,
                    "fresh JVM exact actual class armor charge and native owner ring bonus");
            Char edge=Actor.findChar(proof.getInt("edge"));
            check(edge instanceof RunemageSmoke.RuneAuditGnoll,"restored native outer enemy");
            if(taboo){
                check(owner.armorAbility instanceof TabooMagic&&owner.pointsInTalent(Talent.ELEMENT_CURSE)==4&&owner.pointsInTalent(Talent.AFFLICTED_ILLNESS)==4
                        &&owner.pointsInTalent(Talent.SPREAD_PAIN)==4&&edge.buff(Bleeding.class)!=null&&edge.buff(Poison.class)!=null
                        &&edge.buff(Bleeding.class).responsibleChar(edge)==owner&&edge.buff(Poison.class).responsibleChar(edge)==owner,
                        "fresh JVM actual spell and persistent native DoTs source");
                long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                for(int n=0;n<5;n++)act(r,owner,Kind.WAIT,-1,0,true);
                check(r.party.combatStats().run(seat).dealt>dealt&&r.party.combatStats().run(1-seat).dealt==other,
                        "restored native enemy damage attributed to actual owner");
            }else{
                check(owner.armorAbility instanceof KingBlade&&owner.pointsInTalent(Talent.KING_GAZE)==4&&owner.pointsInTalent(Talent.KING_POWER)==4
                        &&owner.pointsInTalent(Talent.KING_MIGHT)==4&&owner.buff(MindVision.class)!=null&&edge.buff(KingBlade.Disarm.class)!=null,
                        "fresh JVM native King's Blade ranks, gaze and disarm");
                check(((RunemageSmoke.RuneAuditGnoll)edge).attackProc(peer,10,DamageTag.PHYSICAL)==0,
                        "restored native disarm still prevents ordinary physical damage to allies");
            }
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean taboo=Boolean.parseBoolean(args[1]);
            String mode=args.length>2?args[2]:"live";boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-princess-armor-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle b=store.read(),proof=b.getBundle("princessArmorProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        restored(r,seat,taboo,proof);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                    actual&&seat==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                int cell=fixture(r,seat,taboo,false);prepare(r,seat,taboo);
                if(taboo)taboo(r,seat,cell);else king(r,seat,cell);
                if(mode.equals("write")){
                    check(actual,"genuine diagnostic class startup required");
                    Hero owner=r.party.heroes()[seat];
                    com.watabou.utils.Bundle b=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    proof.put("charge",((ClassArmor)owner.belongings.armor).charge);
                    proof.put("edge",RunemageSmoke.edge(r,cell).pos);
                    b.put("princessArmorProof",proof);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(b);}
                }
            }
            System.out.println("PASS native Princess armor + ring bond seat="+seat+" taboo="+taboo+" actual="+actual+" "+mode);
        }

    }

    public static final class RoyalStoneChoiceSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString> RUNE=
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString.RuneString1> SPENT=
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString.RuneString1.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment> STONE=
                com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.class;
        public static void fixture(CoopGeneratedRun r,int seat,int rank,boolean shuffled,boolean royal){
            StoneChoiceSmoke.fixture(r,seat,rank,shuffled);
            for(Hero h:r.party.heroes()){
                check(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString().quantity(3).identify(false).collect(h.belongings.backpack),"actual physical rune strings");
                if(royal){
                    // Native item and STR_RUNE were acquired before switching the
                    // diagnostic fixture. This legacy metamorph test starts other classes.
                    h.heroClass=HeroClass.PRINCESS;
                    RingOfKing ring=(RingOfKing)new RingOfKing().identify(false);
                    h.belongings.ring=ring;ring.activate(h);
                    ring.applyEnchantment(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting());
                    ring.applyGlyph(new Obfuscation());
                }
            }
            r.party.refreshVision();
        }
        private static Item target(Hero h,boolean royal,boolean weapon){
            return royal?h.belongings.getItem(RingOfKing.class):weapon?h.belongings.getItem(Shortsword.class):h.belongings.getItem(LeatherArmor.class);
        }
        private static String effect(Item target,boolean weapon){
            Object e=target instanceof RingOfKing?(weapon?((RingOfKing)target).enchantment:((RingOfKing)target).glyph):
                    weapon?((Weapon)target).enchantment:((Armor)target).glyph;
            return e==null?"":e.getClass().getSimpleName();
        }
        private static void paid(Hero h,Hero peer,boolean rune){
            check(count(h,RUNE)==(rune?2:3)&&count(peer,RUNE)==3&&count(h,SPENT)==(rune?1:0)&&count(peer,SPENT)==0
                    &&count(h,STONE)==(rune?3:2)&&count(peer,STONE)==3,"one exact consumed source; rune string alone yields one spent physical unit");
        }
        private static void unchanged(Hero peer,boolean royal,boolean weapon){
            check(effect(target(peer,royal,weapon),weapon).equals(weapon?"Projecting":"Obfuscation"),"peer unchanged native effect");
        }
        private static void checkQuality(Hero h,boolean weapon,String key,int q){
            Class<?> type=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.coopEffect(weapon,key);
            Class<?>[] pool=weapon?Weapon.Enchantment.qualityPool(h.randomMode,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,q):
                    Armor.Glyph.qualityPool(h.randomMode,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,q);
            check(java.util.Arrays.asList(pool).contains(type),"native quality position "+q+" for "+key);
        }
        private static void begin(CoopGeneratedRun r,int seat,int rank,boolean royal,boolean rune,boolean weapon){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Item gear=target(h,royal,weapon),source=rune?h.belongings.getItem(RUNE):h.belongings.getItem(STONE);
            Kind kind=!royal?Kind.STONE_ENCHANT:weapon?Kind.ROYAL_RUNE_ENCHANT:Kind.ROYAL_RUNE_GLYPH;
            act(r,h,kind,handle(r,h,source),handle(r,peer,target(peer,royal,weapon)),false);
            act(r,h,kind,handle(r,peer,rune?peer.belongings.getItem(RUNE):peer.belongings.getItem(STONE)),handle(r,h,gear),false);
            check(count(h,RUNE)==3&&count(h,STONE)==3&&count(h,SPENT)==0,"foreign handles do not consume native source");
            String old=effect(gear,weapon),other=royal?effect(gear,!weapon):"";
            act(r,h,kind,handle(r,h,source),handle(r,h,gear),true);
            paid(h,peer,rune);unchanged(peer,royal,weapon);
            check(h.cooldown()==1f,"original single turn");
            if(royal)check(other.equals(effect(gear,!weapon)),"the other royal rune branch is preserved");
            if(rank==0){
                check(r.party.pendingStone(h)==null&&!effect(gear,weapon).equals(old),"instant native random inscription");
                StoneChoiceSmoke.assertPool(h,weapon,effect(gear,weapon));
            }else{
                com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection selection=r.party.pendingStone(h);
                check(selection!=null&&selection.royal==royal&&selection.weapon==weapon&&selection.rank==rank
                        &&selection.currentTarget(r.party,h)==gear&&effect(gear,weapon).equals(old)
                        &&r.party.pendingStone(peer)==null,"native old exact effect and private physical target");
                String[] options=selection.choices();
                check(new java.util.HashSet<>(java.util.Arrays.asList(options)).size()==3&&!java.util.Arrays.asList(options).contains(old),"distinct native options exclude old type");
                for(String type:options)StoneChoiceSmoke.assertPool(h,weapon,type);
                // Ordinary and royal glyph use [random,common,uncommon];
                // the native royal weapon uses [common,uncommon,random].
                if(!h.randomMode){
                    checkQuality(h,weapon,options[royal&&weapon?0:1],0);
                    checkQuality(h,weapon,options[royal&&weapon?1:2],1);
                }
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(seat),mate=r.driver.journal().snapshot(1-seat);
                check(frame.stoneChoiceRoyal==royal&&frame.stoneChoiceTarget==handle(r,h,gear)&&mate.stoneChoices().length==0&&!mate.stoneChoiceRoyal,
                        "private native royal branch wire and exact handle");
                com.badlogic.gdx.utils.JsonValue forged=new JsonReader().parse(CoopNativeProtocol.frame(frame,true,r.party.inputs().lastSequence(seat)));
                forged.remove("stoneChoiceRoyal");forged.addChild("stoneChoiceRoyal",new com.badlogic.gdx.utils.JsonValue(!royal));
                boolean rejected=false;
                try{CoopNativeClient.validateFrame(forged,seat);}catch(IllegalArgumentException expected){rejected=true;}
                check(rejected,"mismatched private royal target branch rejected by wire validator");
            }
            StoneChoiceSmoke.frames(r);
        }
        private static void finish(CoopGeneratedRun r,int seat,int rank,boolean royal,boolean rune,boolean weapon){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection selection=r.party.pendingStone(h);
            check(selection!=null&&selection.royal==royal&&selection.weapon==weapon&&selection.rank==rank,"native selection restored");
            Item gear=selection.currentTarget(r.party,h);check(gear==target(h,royal,weapon),"same exact physical owner target");
            int token=r.party.pendingReadToken(h),chosen=rank==1?2:3,forbidden=rank==1?3:2;
            String[] options=selection.choices();
            if(rank<3)act(r,h,Kind.RESOLVE_PENDING_SCROLL,forbidden,token,false);
            act(r,h,Kind.RESOLVE_PENDING_SCROLL,chosen,token+1,false);
            act(r,h,Kind.CANCEL_PENDING_SCROLL,-1,token,false);
            check(!r.party.inputs().submit(1-seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.RESOLVE_PENDING_SCROLL,chosen,token),"peer cannot resolve token");
            check(java.util.Arrays.equals(options,r.party.pendingStone(h).choices()),"invalid request does not reroll");
            act(r,h,Kind.RESOLVE_PENDING_SCROLL,chosen,token,true);
            paid(h,peer,rune);unchanged(peer,royal,weapon);
            check(h.cooldown()==0&&r.party.pendingStone(h)==null&&gear.coopStoneTargetToken()==0&&options[chosen-1].equals(effect(gear,weapon)),
                    "exact selected native effect applied once, no extra time");
            if(royal){
                RingOfKing ring=(RingOfKing)gear;
                if(weapon)check(((Weapon)h.belongings.weapon).hasEnchant(ring.enchantment.getClass(),h)&&ring.getWeapon().level()==ring.truelevel(),"native owner's actual ring enchant projection");
                else check(h.glyphLevel(ring.glyph.getClass())==ring.truelevel()&&h.belongings.armor.hasGlyph(ring.glyph.getClass(),h),"native owner's actual ring glyph scaling");
                check(effect(gear,!weapon).equals(weapon?"Obfuscation":"Projecting"),"native other ring branch remains unchanged");
            }
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);boolean royal=Boolean.parseBoolean(args[2]),
                    rune=Boolean.parseBoolean(args[3]),weapon=Boolean.parseBoolean(args[4]),random=Boolean.parseBoolean(args[5]);
            String mode=args[6];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-royal-stone-choice-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[7]))){
                    com.watabou.utils.Bundle b=store.read(),proof=b.getBundle("royalChoiceProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                        paid(h,peer,rune);check(h.pointsInTalent(Talent.STR_RUNE)==rank&&h.randomMode==random,"restored real original native rank and random partition");
                        if(royal)for(Hero member:r.party.heroes())member.heroClass=HeroClass.PRINCESS;
                        if(rank>0){
                            check(java.util.Arrays.equals(proof.getStringArray("choices"),r.party.pendingStone(h).choices()),"fresh JVM pending native candidates unchanged");
                            finish(r,seat,rank,royal,rune,weapon);
                        }else check(proof.getString("effect").equals(effect(target(h,royal,weapon),weapon)),"fresh JVM exact random native effect");
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                fixture(r,seat,rank,random,royal);begin(r,seat,rank,royal,rune,weapon);
                if(mode.equals("write")){
                    Hero h=r.party.heroes()[seat];
                    com.watabou.utils.Bundle proof=new com.watabou.utils.Bundle();
                    if(rank>0)proof.put("choices",r.party.pendingStone(h).choices());
                    else proof.put("effect",effect(target(h,royal,weapon),weapon));
                    // Restore the initial classes of this legacy metamorph fixture.
                    // Preserve exact ring, paid unit, target
                    // marker, STR_RUNE rank and actual original talent tree.
                    if(royal){r.party.heroes()[0].heroClass=HeroClass.WARRIOR;r.party.heroes()[1].heroClass=HeroClass.MAGE;}
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("royalChoiceProof",proof);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[7]))){store.write(b);}
                }else if(rank>0)finish(r,seat,rank,royal,rune,weapon);
            }
            System.out.println("PASS native royal/rune string candidate seat="+seat+" rank="+rank+" royal="+royal+" rune="+rune+" weapon="+weapon+" shuffled="+random+" "+mode);
        }
    }

    /** Exercise the newly admitted damage-over-time effects through actual
     * native melee, not synthetic damage or manually attached victim buffs. */
    public static final class StoneEffectSmoke {
        private static Weapon.Enchantment enchant(String mode){
            if(mode.equals("burn"))return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing();
            if(mode.equals("poison"))return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous();
            return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.CorrosionEnchanted();
        }
        private static Buff dot(Hero victim,String mode){
            if(mode.equals("burn"))return victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class);
            if(mode.equals("poison"))return victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class);
            return victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class);
        }
        private static void revoke(CoopGeneratedRun r,Hero owner,Hero peer,String mode){
            Buff effect=dot(peer,mode);
            check(effect instanceof Char.DeathAttribution&&((Char.DeathAttribution)effect).responsibleChar(peer)==owner,"native persistent physical enchant provenance");
            int hp=peer.HP;long before=r.party.combatStats().run(r.party.slotOf(owner)).dealt;
            CoopWandAreaSmoke.disableFriendlyFire(r,peer);
            for(int i=0;i<300&&dot(peer,mode)!=null;i++)CoopWandAreaSmoke.next(r);
            check(dot(peer,mode)==null&&peer.HP>=hp&&r.party.combatStats().run(r.party.slotOf(owner)).dealt==before,
                    "revoked consent cancels still-active player-sourced native DoT");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-stone-effect-"),"0.3.2fix1",1006);
            if(phase.equals("read")){
                try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    revoke(r,r.party.heroes()[seat],r.party.heroes()[1-seat],mode);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                StoneEnchantSmoke.fixture(r,seat);
                Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                owner.upLevel(15);peer.upLevel(15); // native diagnostic levels; no HP overrides in saved run
                int c=CoopWandAreaSmoke.blastCenter(r);
                owner.pos=c-2;peer.pos=c-1;r.party.refreshVision();
                Weapon weapon=owner.belongings.getItem(Shortsword.class);
                weapon.enchant(enchant(mode));
                equip(r,owner,weapon,CoopEquipment.PRIMARY);
                act(r,owner,Kind.ATTACK,peer.id(),0,false);
                check(dot(peer,mode)==null,"default FF blocks the primary attack and its proc");
                CoopWandAreaSmoke.allowFriendlyFire(r);
                Weapon.Enchantment.forceProc(weapon.enchantment);
                try{
                    for(int i=0;i<12&&dot(peer,mode)==null;i++)act(r,owner,Kind.ATTACK,peer.id(),0,true);
                }finally{Weapon.Enchantment.clearForcedProc(weapon.enchantment);}
                check(dot(peer,mode)!=null&&((Char.DeathAttribution)dot(peer,mode)).responsibleChar(peer)==owner,
                        "actual consensual melee created the native attributed effect");
                if(phase.equals("write"))try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){st.write(r.checkpoint());}
                else revoke(r,owner,peer,mode);
            }
            System.out.println("PASS native enchanted melee DoT owner/consent "+mode+" "+phase+" seat="+seat);
        }
    }

    public static final class StoneSpecialSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean armor=Boolean.parseBoolean(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-stone-special-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                StoneEnchantSmoke.fixture(r,seat);
                Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                Class<com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment> sourceType=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.class;
                Item target=armor?h.belongings.getItem(LeatherArmor.class):h.belongings.getItem(Shortsword.class);
                Item source=h.belongings.getItem(sourceType);
                if(mode.equals("curse")){
                    // Native inverse-rank negative talent fixture, never unlock
                    // its unrelated effects or class gate in production.
                    h.talents.get(0).put(Talent.CURSEDMAN,0);
                    check(h.pointsNegative(Talent.CURSEDMAN)>0&&peer.pointsNegative(Talent.CURSEDMAN)==0,"actual owner negative rank");
                    act(r,h,Kind.STONE_ENCHANT,handle(r,h,source),handle(r,h,target),true);
                    check(target.cursed&&(armor?((Armor)target).glyph.curse():((Weapon)target).enchantment.curse()),"native CURSEDMAN overwrites effect and sets curse flag");
                }else{
                    h.talents.get(1).put(Talent.KEBI,2);
                    // Find the original 1-in-5 rare replacement on a common
                    // or uncommon initial roll, using the actual native pool.
                    long seed=1;
                    for(;seed<1000;seed++){
                        com.watabou.utils.Random.pushGenerator(seed);
                        boolean rare;
                        try{
                            int q=com.watabou.utils.Random.chances(armor?Armor.Glyph.typeChances:Weapon.Enchantment.typeChances);
                            Class<?>[] pool=armor?Armor.Glyph.qualityPool(false,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,q):
                                    Weapon.Enchantment.qualityPool(false,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,q);
                            int n=0;
                            for(Class<?> c:pool)if(com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.coopEffect(!armor,c.getSimpleName())!=null
                                    &&!c.getSimpleName().equals(armor?"Obfuscation":"Projecting"))n++;
                            com.watabou.utils.Random.Int(n);
                            rare=q<2&&com.watabou.utils.Random.Int(5)==1;
                        }finally{com.watabou.utils.Random.popGenerator();}
                        if(rare)break;
                    }
                    check(seed<1000,"native KEBI conditional rare roll fixture");
                    CoopConsumableSmoke.waitDue(r,h);
                    com.watabou.utils.Random.pushGenerator(seed);
                    try{act(r,h,Kind.STONE_ENCHANT,handle(r,h,source),handle(r,h,target),true);}
                    finally{com.watabou.utils.Random.popGenerator();}
                    check(java.util.Arrays.asList(armor?Armor.Glyph.rare:Weapon.Enchantment.rare).contains(armor?((Armor)target).glyph.getClass():
                            ((Weapon)target).enchantment.getClass()),"actual KEBI rare replacement on native action");
                }
                check(h.cooldown()==1f&&count(h,sourceType)==2&&count(peer,sourceType)==3&&r.party.pendingStone(h)==null,
                        "one action and exact physical resource debit in special native branch");
            }
            System.out.println("PASS native stone special "+mode+" armor="+armor+" seat="+seat);
        }
    }


    /** The specialist production gate remains closed. "actual" is an external
     * diagnostic admission of the untouched native class, not a shipped gate. */
    public static final class SlimeBaseSpringSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health> HEALTH=
                com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class;
        private static int amount(Char h){
            return h.buff(HEALTH)==null?0:Integer.parseInt(h.buff(HEALTH).iconTextDisplay());
        }
        private static void rank(CoopGeneratedRun r,Hero h,Talent t,int points){
            PrincessStarterSmoke.rank(r,h,t,points);
        }
        public static void fixture(CoopGeneratedRun r,int seat,boolean spring){
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(owner.heroClass!=HeroClass.SLIMEGIRL){
                owner.heroClass=HeroClass.SLIMEGIRL;
                owner.talents.clear();Talent.initClassTalents(owner);
                owner.belongings.armor=new SlimeArmor();owner.belongings.armor.identify(false);
                owner.STR=9;owner.updateHT(true);
            }else{
                check(owner.STR==9&&owner.HT==25&&owner.belongings.armor instanceof SlimeArmor
                        &&owner.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpearOfConqueror
                        &&owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SlimeBall.class).quantity()==2
                        &&owner.quickSlots().getItem(0)==owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SlimeBall.class),
                        "genuine native slime starter, HT, equipment, physical missile and quick slot");
            }
            check(owner.belongings.armor.isPermanentlyBound(),"native bound SlimeArmor");
            owner.upLevel(29);peer.upLevel(10);
            check(owner.HT==199&&owner.belongings.armor.tier==5&&owner.belongings.armor.level()==5
                    &&owner.belongings.armor.STRReq()==9,"native level-scaled personal body armor at lvl30");
            int center=CoopWandAreaSmoke.blastCenter(r),width=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,owner,center-1);
            CoopFirstShopSmoke.moveFixture(r,peer,center-width-1);
            check(new ClothArmor().identify(false).collect(owner.belongings.backpack),"physical ordinary replacement armor");
            if(spring){
                int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=20;
                check(r.party.ledger().registerBoss(20,0,51790),"fixture genuine boss receipt");
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),owner.pos);
                int id=-1;
                for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==owner.pos)id=heap.itemHandle;
                act(r,owner,Kind.PICKUP_ITEM,id,0,true);
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
                check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(owner.belongings.backpack),"exact native inspiration");
            }
            owner.buff(Hunger.class).affectHunger(-100f);
            owner.HP=owner.HT-100;peer.HP=12;
            r.party.refreshVision();
        }
        public static void prepareOriginal(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];
            // Subclass itself remains unavailable. This fixture only supplies the
            // native prerequisite for actual tier-three UPGRADE_TALENT actions.
            h.subClass=HeroSubClass.WATERSLIME;Talent.initSubclassTalents(h);
            h.updateHT(true);
            rank(r,h,Talent.ORIGINAL_MONSTER,3);
        }
        private static void meals(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],other=r.party.heroes()[1-seat];
            rank(r,h,Talent.RESILIENT_MEAL,2);rank(r,h,Talent.TOUGH_MEAL,2);
            act(r,other,Kind.UPGRADE_TALENT,Talent.RESILIENT_MEAL.ordinal()+1,0,false);
            act(r,h,Kind.EQUIP_ITEM,handle(r,h,h.belongings.getItem(ClothArmor.class)),CoopEquipment.ARMOR,false);
            Item food=h.belongings.getItem(Food.class);
            check(food!=null&&food.quantity()==1,"physical native starter ration");
            h.HP=h.HT-100;
            act(r,h,Kind.EAT_RATION,handle(r,h,food),0,true);
            check(!h.belongings.backpack.contains(food)&&h.buff(Talent.ResilientArmor.class).left==5
                    &&amount(h)==15&&other.buff(Talent.ResilientArmor.class)==null&&amount(other)==0,
                    "native meal: exactly one food, five defensive hits and 15 treatment, other seat unaffected");
            // Deterministic native hit fixture (no direct buff consumption).
            // Exercise Char.attack, armor DR and actual Hero.defenseProc.
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll enemy=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll(){
                @Override public int attackSkill(Char target){return Char.INFINITE_ACCURACY;}
                @Override public int damageRoll(){return 1;}
            };
            enemy.pos=h.pos+1;
            check(enemy.attack(other),"native peer hit");
            check(h.buff(Talent.ResilientArmor.class).left==5,"peer defense never consumes own armor charges");
            for(int i=4;i>0;i--){
                check(enemy.attack(h),"native owner hit");
                check(h.buff(Talent.ResilientArmor.class).left==i,"actual native defensive hit count on owner");
            }
            check(enemy.attack(h),"fifth native owner hit");
            check(h.buff(Talent.ResilientArmor.class)==null,"fifth actual owner defense detaches the buff");
            h.buff(HEALTH).detach();
            prepareOriginal(r,seat);
            check(Math.abs(RingOfElements.resist(h,Burning.class)-1f)<.001f,"rank3 alone is not elemental protection");
            check(new Food().collect(h.belongings.backpack),"one physical second native ration");
            h.HP=h.HT-100;
            act(r,h,Kind.EAT_RATION,handle(r,h,h.belongings.getItem(Food.class)),0,true);
            check(amount(h)==22&&h.buff(Talent.ResilientArmor.class).left==5
                    &&Math.abs(RingOfElements.resist(h,Burning.class)-.67f)<.001f
                    &&Math.abs(RingOfElements.resist(other,Burning.class)-1f)<.001f,
                    "original monster exact x1.5 floor and personal 33% resistance");
            int prior=amount(h);
            int cell=h.pos;
            check(r.floor.adjacent(cell,other.pos),"adjacency fixture");
            int next=-1;for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=cell+offset;if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                        &&r.floor.getTransition(c)==null&&Actor.findChar(c)==null){next=c;break;}
            }
            act(r,h,Kind.CELL,next,0,true);
            check(h.pos==next&&h.buff(HEALTH)!=null&&amount(h)<=prior,"rank3 actual moving owner preserves treatment");
        }
        public static void choose(CoopGeneratedRun r,int seat){
            choose(r,seat,false);
        }
        private static void choose(CoopGeneratedRun r,int seat,boolean heroic){
            Hero h=r.party.heroes()[seat];
            check(r.party.canChooseArmorAbility(h,2)&&r.party.canChooseArmorAbility(h,3),"new native RapidWaterfall and MadSlime crowns are selectable");
            Armor old=h.belongings.armor;
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(h.belongings.armor.getClass()==SlimeGirlArmor.class&&h.belongings.armor.isPermanentlyBound()
                    &&h.belongings.armor.trueLevel()==old.trueLevel()&&h.belongings.armor.tier==old.tier
                    &&h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell,
                    "genuine native bound body upgrade and correct ability");
            Item replacement=h.belongings.getItem(ClothArmor.class);
            check(!r.party.canTransferClassArmor(h,replacement)&&!CoopEquipment.canUnequip(h,h.belongings.armor),
                    "bound class armor cannot transfer or unequip");
            act(r,h,Kind.TRANSFER_CLASS_ARMOR,handle(r,h,replacement),handle(r,h,h.belongings.armor),false);
            act(r,h,Kind.UNEQUIP_ITEM,handle(r,h,h.belongings.armor),0,false);
            Item inspiration=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class);
            act(r,h,Kind.USE_INSPIRATION,handle(r,h,inspiration),4,true);
            rank(r,h,Talent.POTENT_HEALING,4);rank(r,h,Talent.MASS_HEALING,4);
            rank(r,h,heroic?Talent.HEROIC_ENERGY:Talent.EFFICIENT_HEALING,4);
        }
        private static void cast(CoopGeneratedRun r,int seat,boolean downed){
            Hero h=r.party.heroes()[seat],other=r.party.heroes()[1-seat];
            check(h.armorAbility!=null&&other.armorAbility==null,"only owner ability");
            if(h.buff(HEALTH)!=null)h.buff(HEALTH).detach();
            if(other.buff(HEALTH)!=null)other.buff(HEALTH).detach();
            h.HP=h.HT-100;other.HP=12;
            ClassArmor armor=(ClassArmor)h.belongings.armor;armor.charge=100;
            if(downed){
                r.party.defeat(other);r.party.refreshVision();
                // Defeat invalidates the prior input epoch: settle it before
                // submitting the survivor's actual cast.
                r.driver.advanceOne();
            } // terminal HP fixture, real rescue state
            else act(r,other,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            CoopFirstShopSmoke.untilDue(r,h);
            long otherSpend=other.actionSpendCount(),before=h.actionSpendCount();
            float charge=armor.charge,cost=h.pointsInTalent(Talent.HEROIC_ENERGY)==4?30f:50f;
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(Math.abs(armor.charge-(charge-cost))<.001f&&h.cooldown()==1f
                    &&h.actionSpendCount()==before+1&&other.actionSpendCount()==otherSpend
                    &&amount(h)==67,"actual native exact one turn, 50 charge and 45 x1.5 treatment");
            if(downed)check(r.party.incapacitated(other)&&other.HP==0&&amount(other)==0,"Spring cannot bypass native coop rescue");
            else check(amount(other)==67,"mass healing grants equal treatment to one living ally");
        }
        private static void selection(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],other=r.party.heroes()[1-seat];
            check(amount(other)>0,"peer has actual cast treatment");
            int next=-1;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=other.pos+offset;
                if(r.floor.insideMap(cell)&&r.floor.passable[cell]&&!r.floor.pit[cell]&&r.floor.getTransition(cell)==null
                        &&r.floor.traps.get(cell)==null&&Actor.findChar(cell)==null){next=cell;break;}
            }
            check(next>=0,"safe peer movement cell");
            act(r,other,Kind.CELL,next,0,true);
            for(int i=0;i<3&&other.buff(HEALTH)!=null;i++)act(r,other,Kind.WAIT,-1,0,true);
            check(other.buff(HEALTH)==null,"native rank0 recipient movement interrupts treatment");
            CoopFirstShopSmoke.moveFixture(r,other,CoopTransitionSmoke.adjacent(r.floor,h.pos));
            if(h.buff(HEALTH)!=null)h.buff(HEALTH).detach();
            int cell=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=h.pos+off;
                if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                        &&r.floor.getTransition(c)==null&&Actor.findChar(c)==null){cell=c;break;}
            }
            check(cell>=0,"safe other ally cell");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat low=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
            low.alignment=Char.Alignment.ALLY;low.HT=6;low.HP=1;low.pos=cell;
            low.state=low.SLEEPING;com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(low,90f);
            r.party.refreshVision();other.HP=12;
            CoopFirstShopSmoke.untilDue(r,h);
            ((ClassArmor)h.belongings.armor).charge=100;
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(amount(h)==67&&amount(low)==67&&amount(other)==0,
                    "native Mass Healing selects only one ally by absolute HP, not percentage");
        }
        private static void restored(CoopGeneratedRun r,int seat,com.watabou.utils.Bundle proof){
            Hero h=r.party.heroes()[seat],other=r.party.heroes()[1-seat];
            check(h.heroClass==HeroClass.SLIMEGIRL&&h.belongings.armor instanceof SlimeGirlArmor&&h.belongings.armor.isPermanentlyBound()
                    &&h.pointsInTalent(Talent.ORIGINAL_MONSTER)==3&&h.pointsInTalent(Talent.EFFICIENT_HEALING)==4
                    &&amount(h)==proof.getInt("self")&&amount(other)==proof.getInt("peer")
                    &&Math.abs(((ClassArmor)h.belongings.armor).charge-proof.getFloat("charge"))<.001f,
                    "fresh JVM real class, points, bound physical armor and actual treatment pools");
            int hp=h.HP,peerHP=other.HP;
            int hAmount=amount(h),otherAmount=amount(other);
            for(int n=0;n<3;n++)act(r,h,Kind.WAIT,-1,0,true);
            check(h.HP>hp&&other.HP>peerHP&&hAmount-amount(h)>=6&&otherAmount-amount(other)>=6,
                    "restored scheduled caster speed on personal and ally Health, never primary global; HP="+hp+"->"+h.HP+" peerHP="+peerHP+"->"+other.HP+" own amount="+hAmount+"->"+amount(h)+" peer amount="+otherAmount+"->"+amount(other));
            StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-base-spring-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    com.watabou.utils.Bundle checkpoint=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(checkpoint)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        restored(r,seat,checkpoint.getBundle("slimeSpringProof"));
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                    actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                fixture(r,seat,true);meals(r,seat);choose(r,seat,mode.equals("heroic"));cast(r,seat,mode.equals("downed"));
                if(mode.equals("selection"))selection(r,seat);
                StoneChoiceSmoke.frames(r);
                if(mode.equals("write")){
                    check(actual,"genuine class diagnostic start for saved test");
                    Hero h=r.party.heroes()[seat],other=r.party.heroes()[1-seat];
                    com.watabou.utils.Bundle cp=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    proof.put("self",amount(h));proof.put("peer",amount(other));proof.put("charge",((ClassArmor)h.belongings.armor).charge);
                    cp.put("slimeSpringProof",proof);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(cp);}
                }
            }
            System.out.println("PASS native slime base + bound Spring owner="+seat+" actual="+actual+" mode="+mode);
        }
    }


    /** Original MadSlime crown; native authority damage, hunger and personal armor/buffs. */
    public static final class MadSlimeSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge.ChallengeArena> ARENA=
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge.ChallengeArena.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing> HEALING=
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier> BARRIER=
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class;
        public static int fixture(CoopGeneratedRun r,int seat){
            SlimeBaseSpringSmoke.fixture(r,seat,true);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int victim=-1;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=h.pos+offset;
                if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                        &&r.floor.getTransition(c)==null&&Actor.findChar(c)==null){victim=c;break;}
            }
            check(victim>0,"safe adjacent original target cell");
            CoopWandAreaSmoke.rat(r,victim,31,31);
            return victim;
        }
        public static void chooseCrown(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];
            Armor old=h.belongings.armor;
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
            check(h.belongings.armor instanceof SlimeGirlArmor&&h.belongings.armor.isPermanentlyBound()
                    &&h.belongings.armor.trueLevel()==old.trueLevel()
                    &&h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime,
                    "physical original bound body native evolution");
        }
        public static void choose(CoopGeneratedRun r,int seat,String mode){
            chooseCrown(r,seat);
            Hero h=r.party.heroes()[seat];
            Item inspiration=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class);
            act(r,h,Kind.USE_INSPIRATION,handle(r,h,inspiration),4,true);
            if(!mode.equals("base")){
                PrincessStarterSmoke.rank(r,h,Talent.NO_PICK,1);
                PrincessStarterSmoke.rank(r,h,Talent.FOOD_BONUS,4);
                PrincessStarterSmoke.rank(r,h,mode.equals("heroic")?Talent.HEROIC_ENERGY:Talent.DELICIOUS_DIGESTION,4);
                PrincessStarterSmoke.rank(r,h,Talent.RESILIENT_MEAL,2);
                PrincessStarterSmoke.rank(r,h,Talent.TOUGH_MEAL,2);
            }
        }
        static void cast(CoopGeneratedRun r,int seat,int target,String mode){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            ClassArmor armor=(ClassArmor)h.belongings.armor;
            Char enemy=Actor.findChar(target);
            check(enemy instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat&&enemy.HP==31&&h.fieldOfView[target],"real visible adjacent native enemy");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos,0,false);
            act(r,h,Kind.TARGET_ARMOR_ABILITY,peer.pos,0,false);
            act(r,peer,Kind.TARGET_ARMOR_ABILITY,target,0,false);
            Invisibility unseen=Buff.affect(enemy,Invisibility.class,5f);
            check(enemy.invisible>0,"actual concealed target fixture");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,false);
            unseen.detach();
            Buff.affect(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy.Blazing.class);
            act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,false);
            enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy.Blazing.class).detach();
            CoopFirstShopSmoke.untilDue(r,h);
            h.HP=h.HT-100;peer.HP=12;
            Hunger hunger=h.buff(Hunger.class),otherHunger=peer.buff(Hunger.class);
            hunger.affectHunger(hunger.hunger()-400);otherHunger.affectHunger(otherHunger.hunger()-200);
            armor.charge=mode.equals("under")?99f:100f;
            float before=armor.charge,cost=mode.equals("heroic")?54f:mode.equals("bonus")?(float)(90*Math.pow(.84,4)):90f;
            check(Math.abs(h.armorAbility.chargeUse(h)-cost)<.001f,"native pre-cast full charge/rank discount "+mode);
            long count=h.actionSpendCount(),peerCount=peer.actionSpendCount();
            long dealt=r.party.combatStats().run(seat).dealt,otherDealt=r.party.combatStats().run(1-seat).dealt;
            int otherBefore=otherHunger.hunger(),otherHP=peer.HP,actualVictimHP=enemy.HP+enemy.shielding();
            act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,true);
            check(!enemy.isAlive()&&r.party.combatStats().run(seat).dealt-dealt==actualVictimHP
                    &&r.party.combatStats().run(1-seat).dealt==otherDealt,"actual 1314 native devour vs actual effective HP attributed only to caster hp="+enemy.HP+" owner dealt="+(r.party.combatStats().run(seat).dealt-dealt)+" peer dealt="+(r.party.combatStats().run(1-seat).dealt-otherDealt));
            check(Math.abs(armor.charge-(before-cost))<.001f&&h.cooldown()==1f
                    &&h.actionSpendCount()==count+1&&peer.actionSpendCount()==peerCount,
                    "one native action and actual personal charge cost "+mode+" charge="+armor.charge+" cooldown="+h.cooldown());
            check(hunger.hunger()==(mode.equals("base")?150:100)&&otherHunger.hunger()==otherBefore&&peer.HP==otherHP,
                    "native 250/300 personal hunger and no peer HP or hunger advance: "+hunger.hunger()+"/"+otherHunger.hunger());
            if(mode.equals("base")){
                check(h.buff(ARENA)==null&&h.buff(HEALING)==null&&h.buff(BARRIER)==null,"base cast does not invent talent effects");
            }else{
                check(h.buff(ARENA)!=null&&h.buff(ARENA).coopArenaCells().length>0
                        &&Integer.parseInt(h.buff(ARENA).iconTextDisplay())==100
                        &&h.buff(HEALING)!=null&&h.shielding()==h.HT/4
                        &&h.buff(Talent.ResilientArmor.class).left==5
                        &&h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class)!=null,
                        "native food bonus arena, four ranks, healing, shield and actual owner food talents");
            }
            check(peer.buff(ARENA)==null&&peer.buff(HEALING)==null&&peer.buff(BARRIER)==null&&peer.buff(Talent.ResilientArmor.class)==null,
                    "no meal buffs or arena copied to peer");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,false);
            check(Math.abs(armor.charge-(before-cost))<1.0f,"no duplicate devour charge");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],phase=args[2];
            boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mad-slime-"),"0.3.2fix1",1006);
            if(phase.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle cp=store.read(),proof=cp.getBundle("madSlimeProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(cp)){
                        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                        check(h.heroClass==HeroClass.SLIMEGIRL&&h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime
                                &&h.belongings.armor instanceof SlimeGirlArmor&&h.belongings.armor.isPermanentlyBound()
                                &&Math.abs(((ClassArmor)h.belongings.armor).charge-proof.getFloat("charge"))<.001f
                                &&h.HP==proof.getInt("hp")&&h.shielding()==proof.getInt("shield")&&h.buff(HEALING)!=null
                                &&h.buff(ARENA)!=null&&java.util.Arrays.equals(h.buff(ARENA).coopArenaCells(),proof.getIntArray("arena"))
                                &&h.buff(Hunger.class).hunger()==proof.getInt("hunger")&&peer.buff(ARENA)==null
                                &&r.party.combatStats().run(seat).dealt==proof.getLong("dealt"),
                                "fresh original class, HP, charge, personal hunger, native persistent arena and credited damage");
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        int hp=h.HP;
                        for(int n=0;n<3;n++)act(r,h,Kind.WAIT,-1,0,true);
                        check(h.HP>hp,"fresh JVM actually advances retained native healing");
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                    actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                int target=fixture(r,seat);choose(r,seat,mode);cast(r,seat,target,mode);
                StoneChoiceSmoke.frames(r);
                if(phase.equals("write")){
                    check(actual&&!mode.equals("base"),"real class and native buff checkpoint diagnostic");
                    Hero h=r.party.heroes()[seat];
                    com.watabou.utils.Bundle cp=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    proof.put("charge",((ClassArmor)h.belongings.armor).charge);proof.put("hp",h.HP);
                    proof.put("shield",h.shielding());proof.put("arena",h.buff(ARENA).coopArenaCells());
                    proof.put("hunger",h.buff(Hunger.class).hunger());proof.put("dealt",r.party.combatStats().run(seat).dealt);
                    cp.put("madSlimeProof",proof);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(cp);}
                }
            }
            System.out.println("PASS MadSlime native seat="+seat+" mode="+mode+" phase="+phase+" actual="+actual);
        }
    }


    /** Original RapidWaterfall, retained Blob actor and private actual source. */
    public static final class RapidWaterSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater> WATER=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater water(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater)r.floor.blobs.get(WATER);
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire fire(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
        }
        public static int fixture(CoopGeneratedRun r,int seat){
            SlimeBaseSpringSmoke.fixture(r,seat,true);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,center);
            CoopFirstShopSmoke.moveFixture(r,peer,center-w);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental elemental=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
            elemental.pos=center+1;elemental.HP=elemental.HT=100;elemental.state=elemental.PASSIVE;
            r.floor.mobs.add(elemental);Actor.add(elemental);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(center-1,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP);
            r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap().hide(),center-1);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(center+w,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS);
            r.party.refreshVision();
            return center;
        }
        public static void choose(CoopGeneratedRun r,int seat,int rank){
            Hero h=r.party.heroes()[seat];
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            check(h.belongings.armor instanceof SlimeGirlArmor&&h.belongings.armor.isPermanentlyBound()
                    &&h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall,
                    "real native bound Waterfall crown evolution");
            Item inspiration=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class);
            act(r,h,Kind.USE_INSPIRATION,handle(r,h,inspiration),4,true);
            if(rank>0){
                PrincessStarterSmoke.rank(r,h,Talent.VIOLENT_STORM,rank);
                PrincessStarterSmoke.rank(r,h,Talent.HOLY_BATH,rank);
                PrincessStarterSmoke.rank(r,h,Talent.HEROIC_ENERGY,rank);
            }
            act(r,h,Kind.UPGRADE_TALENT,Talent.NEW_TRAP.ordinal()+1,0,false);
        }
        static void launch(CoopGeneratedRun r,int seat,int center,int rank){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            act(r,peer,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            CoopFirstShopSmoke.untilDue(r,h);
            int w=r.floor.width();
            // Existing genuine native Fire blob, created by controlled fixture
            // just before the skill (no fake water state).
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.seedFromCast(center+w,10,h));
            ClassArmor armor=(ClassArmor)h.belongings.armor;armor.charge=100f;
            float cost=rank==4?21f:35f;
            long time=h.actionSpendCount(),other=peer.actionSpendCount();
            check(Math.abs(h.armorAbility.chargeUse(h)-cost)<.001f,"exact native waterfall charge");
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            int vol=(int)(5*(1+.25f*rank));
            check(water(r)!=null&&water(r).volume==9*vol
                    &&water(r).provenOwnerAt(center)==h&&water(r).provenOwnerAt(center+1)==h
                    &&Math.abs(armor.charge-(100f-cost))<.001f&&h.cooldown()==1f
                    &&h.actionSpendCount()==time+1&&peer.actionSpendCount()==other,
                    "real native symmetric seed + provenance + exact charge/tick, value="+(water(r)==null?-1:water(r).volume));
            for(int slot=0;slot<2;slot++){
                int[] hz=r.driver.journal().snapshot(slot).hazards();
                boolean got=false;
                for(int i=0;i<hz.length;i+=2)if(hz[i]==center&&(hz[i+1]&(1<<30))!=0)got=true;
                check(got,"native water particle hazard shared only visible to each slot "+slot);
            }
        }
        static void evolve(CoopGeneratedRun r,int seat,int center,int rank){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int peerCell=peer.pos,hp=peer.HP;
            Char elemental=Actor.findChar(center+1);
            check(elemental instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental,
                    "actual original fiery mob and position before delayed water actor");
            long output=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            int enemyHP=elemental.HP;
            for(int i=0;i<500;i++){
                Actor due=r.driver.due();
                if(due==water(r)){CoopTransitionSmoke.advance(r);break;}
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            int expected=rank==4?center+3:center+2;
            check(r.floor.water[center]&&r.floor.water[center-1]&&r.floor.water[center+r.floor.width()]
                    &&r.floor.traps.get(center-1)==null&&fire(r).cur[center+r.floor.width()]==0,
                    "actual scheduled water conversion of ordinary floor, trap and fire");
            check(elemental.pos==expected&&elemental.HP==enemyHP-1
                    &&r.party.combatStats().run(seat).dealt-output==1
                    &&r.party.combatStats().run(1-seat).dealt==other,
                    "actual owner-directed native push and one fiery HP, no collision damage: cell="+elemental.pos+" expected="+expected+" HP "+enemyHP+" -> "+elemental.HP);
            check(peer.pos==peerCell&&peer.HP==hp,"no teammate move or damage");
            StoneChoiceSmoke.frames(r);
        }
        static void mixed(CoopGeneratedRun r,int seat){
            int center=fixture(r,seat),w=r.floor.width();
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            choose(r,seat,0);
            if(peer.heroClass!=HeroClass.SLIMEGIRL){
                peer.heroClass=HeroClass.SLIMEGIRL;peer.talents.clear();Talent.initClassTalents(peer);
                peer.belongings.armor=new SlimeArmor();peer.belongings.armor.identify(false);
                peer.STR=9;peer.updateHT(true);
            }
            act(r,peer,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            CoopFirstShopSmoke.untilDue(r,h);
            ((ClassArmor)h.belongings.armor).charge=100f;
            ((ClassArmor)peer.belongings.armor).charge=100f;
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(water(r).provenOwnerAt(center)==h,"first true cast owns the center");
            act(r,peer,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(water(r).cur[center]>0&&water(r).provenOwnerAt(center)==null
                    &&water(r).provenOwnerAt(center+w)==h&&water(r).provenOwnerAt(center-2*w)==peer,
                    "actual overlapping casts retain both unique regions and unproven shared cell");
            CoopTransitionSmoke.clearThreats(r);
            int shared=center+1;
            check(water(r).cur[shared]>0&&water(r).provenOwnerAt(shared)==null&&Actor.findChar(shared)==null,
                    "actual mixed water cell");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental elemental=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
            elemental.HP=elemental.HT=100;elemental.pos=shared;elemental.state=elemental.PASSIVE;
            r.floor.mobs.add(elemental);Actor.add(elemental);
            r.party.refreshVision();
            long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            for(int i=0;i<500;i++){
                Actor due=r.driver.due();
                if(due==water(r)){CoopTransitionSmoke.advance(r);break;}
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            check(elemental.pos==shared&&elemental.HP==99&&r.party.combatStats().run(0).dealt==a
                    &&r.party.combatStats().run(1).dealt==b,"mixed water applies native environmental HP without inventing directional caster or credit");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String phase=args[2];
            boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rapid-water-"),"0.3.2fix1",1006);
            if(phase.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle cp=store.read(),v=cp.getBundle("rapidProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(cp)){
                        Hero h=r.party.heroes()[seat];
                        int center=v.getInt("center");
                        check(h.heroClass==HeroClass.SLIMEGIRL&&water(r).id()==v.getInt("id")&&water(r).volume==v.getInt("volume")
                                &&water(r).provenOwnerAt(center)==h&&Math.abs(((ClassArmor)h.belongings.armor).charge-v.getFloat("charge"))<.001f,
                                "fresh JVM native Blob identity, exact volume, source, charge");
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        evolve(r,seat,center,rank);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&(seat==0||phase.equals("mixed"))?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                    actual&&(seat==1||phase.equals("mixed"))?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                if(phase.equals("mixed")){mixed(r,seat);System.out.println("PASS actual dual cast mixed provenance seat="+seat);return;}
                int center=fixture(r,seat);choose(r,seat,rank);launch(r,seat,center,rank);
                if(phase.equals("write")){
                    check(actual,"real original starter diagnostic");
                    com.watabou.utils.Bundle cp=r.checkpoint(),v=new com.watabou.utils.Bundle();
                    v.put("center",center);v.put("id",water(r).id());v.put("volume",water(r).volume);
                    v.put("charge",((ClassArmor)r.party.heroes()[seat].belongings.armor).charge);cp.put("rapidProof",v);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(cp);}
                }else evolve(r,seat,center,rank);
            }
            System.out.println("PASS RapidWaterfall actual native scheduled owner water seat="+seat+" rank="+rank+" phase="+phase+" actual="+actual);
        }
    }


    /** Native WaterSlime specialist; production class/subclass gates remain
     * closed. Diagnostic admission uses only the two scratch gate overlays. */
    public static final class WaterSlimeSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus> MUCUS=
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus.class;
        public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus owned(CoopGeneratedRun r,Hero h){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m.getClass()==MUCUS&&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus)m).summonOwner()==h)
                    return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus)m;
            return null;
        }
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual,boolean choose){
            SlimeBaseSpringSmoke.fixture(r,seat,false);
            Hero h=r.party.heroes()[seat];
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=10;
            check(r.party.ledger().registerBoss(10,0,97310),"fixture native Tengu boss receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),h.pos);
            int handle=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==h.pos)handle=heap.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,handle,0,true);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.masteryUnlocked(),"actual physical mask claim");
            if(choose||!actual){
                check(r.party.canChooseSubclass(h,HeroSubClass.WATERSLIME),"production native specialist verified after physical mask");
                act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.WATERSLIME.ordinal()+1,0,true);
            }
            if(choose||!actual)check(h.subClass==HeroSubClass.WATERSLIME&&h.HT==214,"native level30 water body before ranks");
            check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(h.belongings.backpack),
                    "physical tier3 inspiration for all specialist ranks");
        }
        public static void choosePeer(CoopGeneratedRun r,int seat){
            Hero peer=r.party.heroes()[1-seat];
            act(r,peer,Kind.CHOOSE_SUBCLASS,HeroSubClass.WATERSLIME.ordinal()+1,0,true);
            check(peer.subClass==HeroSubClass.WATERSLIME,"second actual owner independently uses shared native mask");
        }
        public static void ranks(CoopGeneratedRun r,int seat,int revival){
            Hero h=r.party.heroes()[seat];
            act(r,h,Kind.USE_INSPIRATION,handle(r,h,h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class)),3,true);
            PrincessStarterSmoke.rank(r,h,Talent.WATER_BODY,3);
            PrincessStarterSmoke.rank(r,h,Talent.WATER_REGENERATION,3);
            PrincessStarterSmoke.rank(r,h,Talent.WATER_REVIVAL,revival);
            check(h.HT==259&&h.pointsInTalent(Talent.WATER_REVIVAL)==revival,"native actual rank3 body 200% of level, exact revival rank");
        }
        /** Actual native attack pipeline and zero attack damage isolate exact
         * pre-damage split cost from the ordinary hit. */
        public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus split(CoopGeneratedRun r,int seat,int revival){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll hitter=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll(){
                @Override public int attackSkill(Char target){return Char.INFINITE_ACCURACY;}
                @Override public int damageRoll(){return 0;}
            };
            hitter.pos=h.pos+1;
            h.HP=100;peer.HP=peer.HT;
            check(hitter.attack(peer)&&owned(r,h)==null&&peer.buff(Talent.SlimeMucusCooldown.class)==null,"other defense never creates mucus");
            check(hitter.attack(h),"actual native hit to water slime");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus mucus=owned(r,h);
            check(mucus!=null&&mucus.HP==10&&h.HP==100-(revival==3?5:10)
                    &&peer.HP==peer.HT&&Actor.findCharById(mucus.id())==mucus&&r.floor.mobs.contains(mucus)
                    &&mucus.summonOwner()==h&&r.floor.distance(h.pos,mucus.pos)<=4,
                    "native exact split HP cost, 10HP registered summon, legal radius and correct owner; HP="+h.HP);
            Talent.SlimeMucusCooldown cooldown=h.buff(Talent.SlimeMucusCooldown.class);
            check(cooldown!=null&&cooldown.cooldown()>=29&&cooldown.cooldown()<=30,"native 30-turn cooldown, same hit may reduce it");
            float cd=cooldown.cooldown();h.damage(1,hitter,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
            check(cooldown.cooldown()<cd,"native owner incoming damage reduces only its cooldown");
            cd=cooldown.cooldown();peer.damage(1,hitter,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
            check(cooldown.cooldown()==cd,"secondary damage cannot reduce other seat's cooldown");
            check(hitter.attack(h)&&owned(r,h)==mucus,"cooldown blocks repeat split");
            // Match exact same native RNG sequence on the summon and its actual owner.
            int expected,got;
            com.watabou.utils.Random.pushGenerator(609531L);try{expected=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus().drRoll()+h.drRoll()/2;}finally{com.watabou.utils.Random.popGenerator();}
            com.watabou.utils.Random.pushGenerator(609531L);try{got=mucus.drRoll();}finally{com.watabou.utils.Random.popGenerator();}
            check(expected==got,"native mucus DR borrows exactly half actual owner, never main hero: "+expected+" vs "+got);
            r.party.refreshVision();return mucus;
        }
        public static void position(CoopGeneratedRun r,Hero h,Hero peer,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus mucus){
            int a=-1,b=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=mucus.pos+off;
                if(!r.floor.insideMap(cell)||!r.floor.passable[cell]||r.floor.pit[cell]||r.floor.traps.get(cell)!=null
                        ||r.floor.getTransition(cell)!=null||Actor.findChar(cell)!=null)continue;
                if(a<0)a=cell;else{b=cell;break;}
            }
            check(a>=0&&b>=0,"two separate adjacent safe interaction cells");
            CoopFirstShopSmoke.moveFixture(r,h,a);CoopFirstShopSmoke.moveFixture(r,peer,b);
            r.party.refreshVision();
        }
        private static void absorb(CoopGeneratedRun r,int seat,int revival,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus mucus){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            position(r,h,peer,mucus);
            act(r,peer,Kind.SLIME_ABSORB,mucus.id(),0,false);
            CoopFirstShopSmoke.untilDue(r,h);
            h.HP=50;int before=h.HP,other=peer.HP,id=mucus.id();
            float t=Actor.absoluteTime(),debt=h.cooldown();long spend=h.actionSpendCount(),peerSpend=peer.actionSpendCount();
            act(r,h,Kind.SLIME_ABSORB,id,0,true);
            int heal=(int)(h.HT*Math.min(.1+.025*revival,.15));
            check(h.HP==before+heal&&peer.HP==other&&Actor.findCharById(id)==null&&!r.floor.mobs.contains(mucus)
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-(t+debt))<.001f&&h.actionSpendCount()==spend+1&&peer.actionSpendCount()==peerSpend,
                    "exact native absorption amount, one real owned entity removed, no time/other HP: HP "+before+"->"+h.HP+" expect "+(before+heal)+", peer "+other+"->"+peer.HP+", time "+t+"->"+Actor.absoluteTime()+", debt "+debt+"->"+h.cooldown()+", spend "+spend+"->"+h.actionSpendCount()+", peer "+peerSpend+"->"+peer.actionSpendCount());
            act(r,h,Kind.SLIME_ABSORB,id,0,false);
            check(h.buff(Talent.SlimeMucusCooldown.class)!=null,"absorption doesn't reset cooldown");
        }
        private static void lowHP(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];
            if(h.buff(Talent.SlimeMucusCooldown.class)!=null)h.buff(Talent.SlimeMucusCooldown.class).detach();
            h.HP=1;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll enemy=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll();
            enemy.pos=h.pos+1;
            h.defenseProc(enemy,0,DamageTag.PHYSICAL);
            h.defenseProc(enemy,0,DamageTag.PHYSICAL);
            check(h.HP==1&&owned(r,h)==null&&h.buff(Talent.SlimeMucusCooldown.class)==null,"no unpaid repeated spawn at one HP");
        }
        private static void decay(CoopGeneratedRun r,int seat,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus mucus){
            int first=mucus.HP,turns=0,id=mucus.id();
            for(int i=0;i<1000&&mucus.isAlive();i++){
                Actor due=r.driver.due();
                if(due==mucus)turns++;
                CoopWandAreaSmoke.next(r);
                if(due==mucus)check(mucus.HP==Math.max(0,first-turns),"native mucus loses exactly one life per own actor tick");
            }
            check(turns==first&&Actor.findCharById(id)==null&&!r.floor.mobs.contains(mucus),
                    "real native natural lifetime and removal, no extra death callback");
        }
        private static void crossFloor(CoopGeneratedRun r,int seat,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus mucus){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level source=r.floor;
            int id=mucus.id(),cell=mucus.pos;
            Hero h=r.party.heroes()[seat];
            CoopFirstShopSmoke.descend(r);
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2&&source!=r.floor
                    &&source.mobs.contains(mucus)&&Actor.findCharById(id)==null&&owned(r,h)==null,
                    "immovable native mucus stays on source floor and cannot be absorbed remotely");
            int hp=mucus.HP;
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition entrance=CoopTransitionSmoke.stair(r.floor,
                    com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(r,entrance);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,entrance);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&r.floor==source
                    &&Actor.findCharById(id)==mucus&&mucus.HP==hp&&mucus.pos==cell&&mucus.summonOwner()==h,
                    "native prior floor retains same entity, exact HP and owner; no travelling duplicate");
        }
        private static void regen(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            h.HP=50;peer.HP=50;
            h.buff(Hunger.class).affectHunger(-100f);peer.buff(Hunger.class).affectHunger(-100f);
            int hp=h.HP,other=peer.HP;
            for(int i=0;i<15;i++)act(r,h,Kind.WAIT,-1,0,true);
            check(h.HP-hp>=4&&peer.HP-other<=2,"actual scheduled owner regeneration at 259HT x1.5%, other native baseline only");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),revival=Integer.parseInt(args[1]);String mode=args[2];
            boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-water-mucus-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle cp=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(cp)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        Hero h=r.party.heroes()[seat];com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus m=owned(r,h);
                        check(m!=null&&m.id()==cp.getInt("mucusId")&&m.HP==cp.getInt("mucusHP")
                                &&h.subClass==HeroSubClass.WATERSLIME&&h.pointsInTalent(Talent.WATER_BODY)==3&&h.pointsInTalent(Talent.WATER_REVIVAL)==revival
                                &&Math.abs(h.buff(Talent.SlimeMucusCooldown.class).cooldown()-cp.getFloat("mucusCd"))<.001f,
                                "fresh JVM exact native entity id, HP, actual ownership, rank and cooldown");
                        absorb(r,seat,revival,m);lowHP(r,seat);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                    actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                fixture(r,seat,actual,true);ranks(r,seat,revival);
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus m=split(r,seat,revival);
                if(mode.equals("write")){
                    check(actual,"genuine native specialist diagnostic start");
                    position(r,r.party.heroes()[seat],r.party.heroes()[1-seat],m);
                    com.watabou.utils.Bundle cp=r.checkpoint();
                    cp.put("mucusId",m.id());cp.put("mucusHP",m.HP);cp.put("mucusCd",r.party.heroes()[seat].buff(Talent.SlimeMucusCooldown.class).cooldown());
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(cp);}
                }else if(mode.equals("decay")){decay(r,seat,m);lowHP(r,seat);regen(r,seat);}
                else if(mode.equals("cross")){crossFloor(r,seat,m);absorb(r,seat,revival,m);}
                else if(mode.equals("downed")){
                    Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                    position(r,h,peer,m);r.party.defeat(h);r.party.refreshVision();
                    check(!m.canAbsorbForCoop(h)&&!m.canAbsorbForCoop(peer)&&r.party.incapacitated(h)&&h.HP==0
                            &&m.isAlive()&&owned(r,h)==m,"fallen owner and other hero cannot use mucus to bypass rescue");
                }
                else{absorb(r,seat,revival,m);lowHP(r,seat);}
                StoneChoiceSmoke.frames(r);
            }
            System.out.println("PASS native WaterSlime split/owner/absorb/lifetime seat="+seat+" revival="+revival+" mode="+mode+" actual="+actual);
        }
    }


    public static final class DarkSlimeSmoke {
        public static void fixture(CoopGeneratedRun r,int seat,int rank,boolean actual){
            SlimeBaseSpringSmoke.fixture(r,seat,false);
            Hero h=r.party.heroes()[seat];
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=10;
            check(r.party.ledger().registerBoss(10,0,87310),"native mastery receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),h.pos);
            int handle=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==h.pos)handle=heap.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,handle,0,true);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.canChooseSubclass(h,HeroSubClass.DARKSLIME),"production native DarkSlime specialist verified after physical mask");
            act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.DARKSLIME.ordinal()+1,0,true);
            check(h.subClass==HeroSubClass.DARKSLIME&&h.HT==159&&h.buff(DarkHook.class)!=null,"native 80% HT and active hook ownership");
            check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(h.belongings.backpack),"physical tier-three inspiration");
            act(r,h,Kind.USE_INSPIRATION,handle(r,h,h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class)),3,true);
            PrincessStarterSmoke.rank(r,h,Talent.POTENT_OOZE,rank);
            PrincessStarterSmoke.rank(r,h,Talent.DARK_GAS,rank);
            PrincessStarterSmoke.rank(r,h,Talent.DARK_LIQUID,rank);
            h.HP=h.HT;
            r.party.heroes()[1-seat].HP=r.party.heroes()[1-seat].HT;
        }
        public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,100);
            r.party.refreshVision();
            return rat;
        }
        private static void attackDefense(CoopGeneratedRun r,int seat,int rank){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target=target(r,seat);
            CoopFirstShopSmoke.moveFixture(r,h,target.pos-1);
            r.party.refreshVision();
            com.watabou.utils.Random.pushGenerator(84957329L);
            try{
                for(int i=0;i<60&&target.buff(Ooze.class)==null;i++)h.attack(target);
                check(target.buff(Ooze.class)!=null&&target.buff(Ooze.class).provenOwner()==h,"real native attack Ooze proc belongs to actual attacker");
                Ooze dose=target.buff(Ooze.class);
                int terrain=r.floor.map[target.pos];
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(target.pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER);
                dose.act();
                if(rank==0)check(target.buff(Ooze.class)==null,"native unranked ooze cleanses in water");
                else{
                    check(target.buff(Ooze.class)==dose,"native trained Ooze persists in water");
                    dose.act();
                    check(Integer.parseInt(dose.iconTextDisplay())==14+rank,"native owner rank controls exact accelerated water depletion");
                    dose.detach();
                }
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(target.pos,terrain);
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll hitter=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll(){
                    @Override public int attackSkill(Char target){return Char.INFINITE_ACCURACY;}
                    @Override public int damageRoll(){return 0;}
                };
                hitter.pos=h.pos+1;
                for(int i=0;i<100;i++)hitter.attack(h);
                check(hitter.buff(Ooze.class)!=null&&hitter.buff(Ooze.class).provenOwner()==h,"real native defenses apply Ooze to attacker with correct owner");
                check(peer.buff(BlobImmunity.class)==null,"only actual dark defender receives gas immunity");
            }finally{com.watabou.utils.Random.popGenerator();}
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas toxic=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas corrosive=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas stench=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.class);
            check((rank>=1)==(toxic!=null)&&(rank>=2)==(corrosive!=null)&&(rank==3)==(stench!=null),"native independent rank gas pools");
            if(rank>0){
                int cell=h.pos;
                check(toxic.provenOwnerAt(cell)==h&&h.buff(BlobImmunity.class)!=null,"native toxic gas proof and self immunity");
                if(rank>=2)check(corrosive.provenCaster()==h,"native corrosive gas proof");
                if(rank>=3)check(stench.provenOwnerAt(cell)==h,"native stench gas proof");
                int mask=0;int[] hazards=CoopWorldJournal.visibleHazards(r.floor,h.fieldOfView);
                for(int i=0;i+1<hazards.length;i+=2)if(hazards[i]==cell)mask=hazards[i+1];
                check((mask&4)!=0&&(rank<2||(mask&1)!=0)&&(rank<3||(mask&8)!=0),"all native gas hazards visible");
                CoopFirstShopSmoke.moveFixture(r,h,cell-1);
                CoopFirstShopSmoke.moveFixture(r,peer,cell);
                int hp=peer.HP;
                toxic.act();if(corrosive!=null)corrosive.act();if(stench!=null)stench.act();
                check(peer.HP==hp&&peer.buff(Corrosion.class)==null&&peer.buff(Paralysis.class)==null,"proven gases cannot affect teammate by default");
                CoopWandAreaSmoke.allowFriendlyFire(r);
                toxic.act();if(corrosive!=null)corrosive.act();if(stench!=null)stench.act();
                check(peer.HP<hp&&(rank<2||peer.buff(Corrosion.class)!=null)&&(rank<3||peer.buff(Paralysis.class)!=null),"actual gas native damage/paralysis only after two-seat consent");
                CoopWandAreaSmoke.disableFriendlyFire(r,peer);
                if(peer.buff(Corrosion.class)!=null)peer.buff(Corrosion.class).detach();
                if(peer.buff(Paralysis.class)!=null)peer.buff(Paralysis.class).detach();
            }
        }
        public static void mixed(CoopGeneratedRun r,int seat,int[] proof){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int c=proof==null?CoopWandAreaSmoke.blastCenter(r):proof[0];
            int a=c-2,b=c+2;
            if(proof==null) {
                for(Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob> type:
                        java.util.Arrays.asList(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class,
                                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class,
                                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.class)){
                    if(r.floor.blobs.get(type)!=null)r.floor.blobs.get(type).fullyClear();
                }
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.seedFromCast(a,40,h));
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.seedFromCast(b,40,peer));
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.seedFromCast(a,40,h));
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.seedFromCast(b,40,peer));
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.seedFromCast(a,40,h));
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.seedFromCast(b,40,peer));
            }
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas toxic=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas corrosion=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas stench=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.class);
            check(toxic.provenOwnerAt(a)==h&&toxic.provenOwnerAt(b)==peer
                    &&corrosion.provenOwnerAt(a)==h&&corrosion.provenOwnerAt(b)==peer
                    &&stench.provenOwnerAt(a)==h&&stench.provenOwnerAt(b)==peer,
                    "all three disjoint native clouds preserve both exact owners within same floor");
            if(proof!=null){
                CoopFirstShopSmoke.moveFixture(r,h,b);CoopFirstShopSmoke.moveFixture(r,peer,a);
                int hp=h.HP,other=peer.HP;
                boolean t=false,g=false,v=false;
                for(int i=0;i<1000&&!(t&&g&&v);i++){
                    Actor due=r.driver.due();t|=due==toxic;g|=due==corrosion;v|=due==stench;
                    CoopWandAreaSmoke.next(r);
                }
                check(t&&g&&v&&h.HP>=hp&&peer.HP>=other&&h.buff(Corrosion.class)==null&&peer.buff(Corrosion.class)==null
                        &&h.buff(Paralysis.class)==null&&peer.buff(Paralysis.class)==null,
                        "fresh JVM disjoint gases from both sources remain safe with default FF");
            }else{
                // Preserve seed cell for a separate JVM without inferring it from a regenerated floor.
                mixedCell=c;
            }
        }
        private static int mixedCell;
        public static void cast(CoopGeneratedRun r,int seat,int rank,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            act(r,h,Kind.DARK_HOOK,peer.pos,0,false);
            check(h.buff(Talent.DarkHookCooldown.class)==null,"default FF rejects teammate before cooldown");
            act(r,peer,Kind.DARK_HOOK,target.pos,0,false);
            Invisibility unseen=Buff.affect(target,Invisibility.class,5f);
            check(target.invisible>0,"actual concealed target fixture");
            act(r,h,Kind.DARK_HOOK,target.pos,0,false);
            check(h.buff(Talent.DarkHookCooldown.class)==null,"concealed target cannot cause cooldown");
            unseen.detach();
            CoopFirstShopSmoke.untilDue(r,h);
            int previous=target.pos,destination=h.pos+1;
            float t=Actor.absoluteTime()+h.cooldown(),peerTime=Actor.absoluteTime()+peer.cooldown();
            long spend=h.actionSpendCount(),otherSpend=peer.actionSpendCount();
            act(r,h,Kind.DARK_HOOK,previous,0,true);
            check(target.pos==destination&&target.buff(Roots.class)!=null
                    &&Math.abs(target.buff(Roots.class).cooldown()-(rank>=1?4:2))<.001f
                    &&(rank<2?target.buff(Ooze.class)==null:target.buff(Ooze.class)!=null&&target.buff(Ooze.class).provenOwner()==h)
                    &&Math.abs(h.buff(Talent.DarkHookCooldown.class).cooldown()-65)<.001f
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-t)<.001f
                    &&Math.abs(Actor.absoluteTime()+peer.cooldown()-peerTime)<.001f
                    &&h.actionSpendCount()==spend+1&&peer.actionSpendCount()==otherSpend,
                    "zero-time native hook, exact pull, root, Ooze, personal cooldown: root="+target.buff(Roots.class).cooldown()+" cd="+h.buff(Talent.DarkHookCooldown.class).cooldown());
            act(r,h,Kind.DARK_HOOK,target.pos,0,false);
        }
        private static void reward(CoopGeneratedRun r,int seat,int rank,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            // Teammate's real kill of this exact rooted enemy still rewards the hook owner.
            target.damage(target.HP+100,peer,DamageTag.PHYSICAL);
            check(!target.isAlive(),"rooted mob died along native death path");
            check((rank==3)==(h.buff(Recharging.class)!=null)&&(rank==3)==(h.buff(ArtifactRecharge.class)!=null)
                    &&(rank!=3)==(h.buff(Talent.DarkHookCooldown.class)!=null)
                    &&peer.buff(Recharging.class)==null&&peer.buff(ArtifactRecharge.class)==null,
                    "native rank3 hook-owner death recharge and refresh, never teammate");
            if(rank==3)check(h.buff(ArtifactRecharge.class).left()==5f,"native artifact recharge five turns");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String phase=args[2];
            boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dark-slime-"),"0.3.2fix1",1006);
            if(phase.equals("read")||phase.equals("mixed-read")){
                try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle cp=st.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(cp)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        Hero h=r.party.heroes()[seat];
                        if(phase.equals("mixed-read")){
                            mixed(r,seat,new int[]{cp.getInt("mixed_cell")});
                            System.out.println("PASS fresh JVM separate gas owners seat="+seat);
                            return;
                        }
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat)Actor.findCharById(cp.getInt("hook_target"));
                        check(target!=null&&target.buff(Roots.class)!=null&&target.buff(DarkHook.HookRoot.class)!=null
                                &&target.buff(Ooze.class).provenOwner()==h&&h.subClass==HeroSubClass.DARKSLIME
                                &&h.pointsInTalent(Talent.DARK_LIQUID)==rank&&target.pos==cp.getInt("hook_cell")
                                &&Math.abs(h.buff(Talent.DarkHookCooldown.class).cooldown()-cp.getFloat("hook_cd"))<.001f,
                                "fresh JVM exact native root receipt, target, Ooze and private hook cooldown");
                        reward(r,seat,rank,target);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                    actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                fixture(r,seat,rank,actual);
                if(phase.equals("gas"))attackDefense(r,seat,rank);
                else if(phase.equals("mixed-write")){
                    mixed(r,seat,null);com.watabou.utils.Bundle cp=r.checkpoint();cp.put("mixed_cell",mixedCell);
                    try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){st.write(cp);}
                }else{
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target=target(r,seat);
                    cast(r,seat,rank,target);
                    if(phase.equals("write")){
                        check(actual&&rank==3,"native diagnostic checkpoint");
                        com.watabou.utils.Bundle cp=r.checkpoint();cp.put("hook_target",target.id());cp.put("hook_cell",target.pos);
                        cp.put("hook_cd",r.party.heroes()[seat].buff(Talent.DarkHookCooldown.class).cooldown());
                        try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){st.write(cp);}
                    }else {
                        reward(r,seat,rank,target);
                        if(phase.equals("cooldown")){
                            check(rank==0,"natural cooldown fixture");
                            Hero h=r.party.heroes()[seat];float started=Actor.absoluteTime();
                            for(int i=0;i<90&&h.buff(Talent.DarkHookCooldown.class)!=null;i++)act(r,h,Kind.WAIT,-1,0,true);
                            check(h.buff(Talent.DarkHookCooldown.class)==null&&Actor.absoluteTime()>=started+64
                                    &&DarkHook.readyForCoop(h),"native cooldown expires on actor schedule, not by other seat actions");
                        }
                    }
                }
            }
            System.out.println("PASS native DarkSlime seat="+seat+" rank="+rank+" phase="+phase+" actual="+actual);
        }
    }

    /** Scheduled original RapidWater conversion and limited physical reward;
     * class/rank fixture only, no shipping permission for ReclaimTrap use. */
    public static final class RapidWaterReclaimSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater> WATER=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater.class;
        static int count(CoopGeneratedRun r){
            int number=0;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:r.floor.heaps.values())
                for(Item item:heap.items)if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.class)
                    number+=item.quantity();
            return number;
        }
        static int[] prepare(CoopGeneratedRun r,Hero caster,Hero peer,int center,boolean mixed){
            java.util.ArrayList<Integer> cells=new java.util.ArrayList<>();
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=center+off;
                if(!r.floor.insideMap(cell)||!r.floor.passable[cell]||r.floor.pit[cell]||Actor.findChar(cell)!=null
                        ||r.floor.getTransition(cell)!=null||r.floor.heaps.get(cell)!=null)continue;
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP);
                r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap().hide(),cell);
                check(r.floor.traps.get(cell)!=null,"real physical trap installed");
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater.seedFromCast(cell,5,caster));
                if(mixed)com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater.seedFromCast(cell,5,peer));
                cells.add(cell);
            }
            check(cells.size()>=5,"at least five actual native traps");
            int[] out=new int[cells.size()];for(int i=0;i<out.length;i++)out[i]=cells.get(i);return out;
        }
        static void evolve(CoopGeneratedRun r,int[] cells,Hero caster,boolean mixed){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater water=RapidWaterSmoke.water(r);
            check(water!=null,"real native scheduled water");
            for(int c:cells)check(water.provenOwnerAt(c)==(mixed?null:caster),"per-cell proven source");
            boolean acted=false;
            for(int i=0;i<500;i++){
                Actor due=r.driver.due();
                if(due==water){
                    com.watabou.utils.Random.pushGenerator(12345L);
                    try{CoopTransitionSmoke.advance(r);}finally{com.watabou.utils.Random.popGenerator();}
                    acted=true;break;
                }
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            check(acted,"actual native Blob turn executes");
            for(int c:cells)check(r.floor.water[c]&&r.floor.traps.get(c)==null,"native shared actual trap conversion");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-water-reclaim-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    check(RapidWaterSmoke.water(r).Reclaim==3&&count(r)==3,"native serialized shared reward cap and physical items");
                    // Remove old fixture items only from test map to install a
                    // second genuine trap wave. Keep persisted native cap.
                    for(int cell=0;cell<r.floor.length();cell++){
                        com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.heaps.get(cell);
                        if(heap!=null&&heap.items.stream().anyMatch(x->x.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.class))
                            r.floor.heaps.remove(cell);
                    }
                    int center=h.pos;
                    int[] cells=prepare(r,h,peer,center,false);evolve(r,cells,h,false);
                    check(RapidWaterSmoke.water(r).Reclaim==3&&count(r)==0,"no additional reward after native fresh JVM cap");
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                SlimeBaseSpringSmoke.fixture(r,seat,true);RapidWaterSmoke.choose(r,seat,0);
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                int center=CoopWandAreaSmoke.blastCenter(r);
                CoopFirstShopSmoke.moveFixture(r,h,center);
                for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                        &&r.floor.distance(c,center)>3&&Actor.findChar(c)==null&&r.floor.traps.get(c)==null){CoopFirstShopSmoke.moveFixture(r,peer,c);break;}
                // Talent gate remains closed for ordinary production clients.
                // Use controlled rank on the genuine crown to test real Blob.
                h.talents.get(3).put(Talent.NEW_TRAP,mode.equals("zero")?0:4);
                check(h.rawTalentPoints(Talent.NEW_TRAP)==(mode.equals("zero")?0:4),"controlled actual rank");
                int before=count(r);check(before==0,"no initial reward fixture");
                boolean mixed=mode.equals("mixed");
                int[] cells=prepare(r,h,peer,center,mixed);evolve(r,cells,h,mixed);
                int expect=mode.equals("zero")||mixed?0:3;
                check(RapidWaterSmoke.water(r).Reclaim==expect&&count(r)==expect,
                        "actual original probability, proven caster and native shared three cap actual="+count(r));
                if(mode.equals("write"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            }
            System.out.println("PASS actual native RapidWater reclaim seat="+seat+" mode="+mode);
        }
    }

    /** Native ReclaimTrap: storage, release, ownership, consent and test-only route. */
    public static final class ReclaimTrapSmoke {
        static Trap trap(String type) {
            switch(type){
                case "grip":return new GrippingTrap();
                case "ooze":return new OozeTrap();
                case "fire":return new BurningTrap();
                case "frost":return new FrostTrap();
                case "shock":return new ShockingTrap();
                case "storm":return new StormTrap();
                case "toxic":return new ToxicTrap();
                case "confusion":return new ConfusionTrap();
                case "corrosion":return new CorrosionTrap();
                case "chill":return new ChillingTrap();
                case "blaze":return new BlazingTrap();
                case "weak":return new WeakeningTrap();
                case "flash":return new FlashingTrap();
                case "rock":return new RockfallTrap();
                case "cursefire":return new CursedFlameTrap();
                case "soulfire":return new SoulScorchTrap();
                default:throw new AssertionError(type);
            }
        }
        static void cast(CoopGeneratedRun r,Hero h,ReclaimTrap spell,int target,boolean valid,float cost){
            for(int i=0;r.driver.due()!=h||r.driver.recovery(r.party.slotOf(h))!=null;i++){
                check(i<1000,"actual personal recovery completes");
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            float before=Actor.absoluteTime()+h.cooldown();
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            float peerBefore=Actor.absoluteTime()+p.cooldown();long spend=h.actionSpendCount();
            CoopItemTransferSmoke.act(r,h,Kind.THROW_ITEM,handle(r,h,spell),target,valid);
            float delta=Actor.absoluteTime()+h.cooldown()-before;
            check(Math.abs(delta-cost)<0.001f,"native action time expected="+cost+" actual="+delta);
            check(Math.abs(Actor.absoluteTime()+p.cooldown()-peerBefore)<0.001f,"other actor clock unchanged");
            check(h.actionSpendCount()-spend==(valid?(long)cost:0),"native spend count");
        }
        static void store(CoopGeneratedRun r,Hero h,Hero peer,ReclaimTrap spell,Trap t,int loc){
            if(t.canBeHidden){
                Level.set(loc,Terrain.SECRET_TRAP);t=r.floor.setTrap(t.hide(),loc);r.party.refreshVision();
                cast(r,h,spell,loc,false,0);
                check(t.active&&spell.quantity()==2&&spell.coopStoredFor(h)==null,"hidden trap no consume");
            }else{
                check(t instanceof RockfallTrap&&!Trap.generationCanBeHidden(t.getClass()),"native always-visible trap");
                Level.set(loc,Terrain.TRAP);t=r.floor.setTrap(t,loc);
            }
            Level.set(loc,Terrain.TRAP);t.reveal();r.party.refreshVision();
            check(spell.coopCanCast(h,loc)&&!spell.coopCanCast(peer,loc),"owner only");
            Class<? extends Trap> type=t.getClass();cast(r,h,spell,loc,true,2);
            check(!t.active&&r.floor.map[loc]==Terrain.INACTIVE_TRAP&&spell.quantity()==2
                &&spell.coopStoredFor(h)==type&&spell.coopStoredFor(peer)==null
                &&peer.buff(ReclaimTrap.ReclaimedTrap.class)==null,"original disarm and personal stored trap");
        }
        static void advanceBlob(CoopGeneratedRun r,Blob b){
            for(int i=0;i<1000;i++){
                Actor due=r.driver.due();if(due==b){CoopTransitionSmoke.advance(r);return;}
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            throw new AssertionError("native blob due");
        }
        static Class<? extends Blob> blobType(String type) {
            switch(type){
                case "fire": case "blaze": return Fire.class;
                case "cursefire": case "soulfire": return CursedFlame.class;
                case "frost": case "chill": return Freezing.class;
                case "shock": case "storm": return Electricity.class;
                case "toxic": return ToxicGas.class;
                case "confusion": return ConfusionGas.class;
                case "corrosion": return CorrosiveGas.class;
                default: throw new AssertionError(type);
            }
        }
        static Hero blobOwner(Blob b,int c){
            if(b instanceof Fire)return ((Fire)b).provenOwnerAt(c);
            if(b instanceof CursedFlame)return ((CursedFlame)b).provenOwnerAt(c);
            if(b instanceof Freezing)return ((Freezing)b).provenOwnerAt(c);
            if(b instanceof Electricity)return ((Electricity)b).provenOwnerAt(c);
            if(b instanceof ToxicGas)return ((ToxicGas)b).provenOwnerAt(c);
            if(b instanceof ConfusionGas)return ((ConfusionGas)b).provenOwnerAt(c);
            if(b instanceof CorrosiveGas)return ((CorrosiveGas)b).provenOwnerAt(c);
            throw new AssertionError(b);
        }
        static boolean blobEffect(String type,Char target,int before){
            switch(type){
                case "fire": case "blaze": return target.buff(Burning.class)!=null;
                case "cursefire":case "soulfire":return target.buff(CursedBurning.class)!=null;
                case "frost":case "chill":return target.buff(Chill.class)!=null||target.buff(Frost.class)!=null;
                case "shock":case "storm":return target.buff(Paralysis.class)!=null;
                case "toxic":return target.HP<before;
                case "confusion":return target.buff(Vertigo.class)!=null;
                case "corrosion":return target.buff(Corrosion.class)!=null;
                default:throw new AssertionError(type);
            }
        }
        static void release(CoopGeneratedRun r,Hero h,Hero peer,ReclaimTrap spell,String type,boolean ff,boolean hitPeer,int c){
            check(spell.coopStoredFor(h)==trap(type).getClass(),"fresh original stored class");
            if(ff){
                for(int seat=0;seat<2;seat++)
                    check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual consent");
                check(r.party.friendlyFire(),"two opt ins");
            }
            boolean single=type.equals("grip")||type.equals("weak")||type.equals("flash");
            int p=single?c:c+r.floor.width();
            if(hitPeer)CoopFirstShopSmoke.moveFixture(r,peer,p);
            Rat rat=hitPeer&&single?null:CoopWandAreaSmoke.rat(r,c,100,100);
            Char target=hitPeer?peer:rat;
            int ratBefore=rat==null?0:rat.HP,peerBefore=peer.HP;
            int ownerSeat=r.party.slotOf(h);
            long ownOut=r.party.combatStats().run(ownerSeat).dealt,peerOut=r.party.combatStats().run(1-ownerSeat).dealt;
            cast(r,h,spell,c,true,1);
            check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&h.buff(ReclaimTrap.ReclaimedTrap.class)==null,"single consumption");
            boolean affect=!hitPeer||ff;
            if(type.equals("grip")){
                check((target.buff(Cripple.class)!=null)==affect,"original cripple consent");
                Bleeding b=target.buff(Bleeding.class);
                if(affect)check(b!=null&&b.responsibleChar(target)==h,"original bleed attribution");
                else check(b==null,"default no peer bleed");
            }else if(type.equals("weak")){
                check((target.buff(Weakness.class)!=null)==affect,"actual native weakness consent");
            }else if(type.equals("flash")){
                check((target.buff(Blindness.class)!=null)==affect&&(target.buff(Cripple.class)!=null)==affect,"native blindness + cripple consent");
                Bleeding b=target.buff(Bleeding.class);
                if(affect)check(b!=null&&b.responsibleChar(target)==h,"actual flash bleed source");
                else check(b==null,"default no flash bleed");
            }else if(type.equals("rock")){
                check(rat.HP<ratBefore&&rat.buff(Paralysis.class)!=null,"native direct rockfall harm");
                check(r.party.combatStats().run(ownerSeat).dealt-ownOut==ratBefore-rat.HP
                    &&r.party.combatStats().run(1-ownerSeat).dealt==peerOut,"native rockfall exact owner output");
                if(hitPeer)check((peer.buff(Paralysis.class)!=null)==affect&&(affect||peer.HP==peerBefore),"actual area rockfall consent");
            }else if(type.equals("ooze")){
                check(rat.buff(Ooze.class)!=null&&rat.buff(Ooze.class).provenOwner()==h,"native enemy ooze ownership");
                check((target.buff(Ooze.class)!=null)==affect,"native ooze consent");
            }else{
                Blob b=blobType(type).cast(r.floor.blobs.get(blobType(type)));
                check(b!=null&&blobOwner(b,c)==h,"actual native seed source");
                if(b instanceof CursedFlame){
                    check(b.cur[c]==(type.equals("cursefire")?2:5),"original cursed flame duration");
                    check(r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),c)!=null,"physical meat on native flame");
                }
                advanceBlob(r,b);
                check(blobEffect(type,rat,ratBefore),"actual blob enemy effect: "+type);
                if(b instanceof CursedFlame){
                    check(rat.HP<ratBefore&&rat.buff(CursedBurning.class).responsibleChar(rat)==h,"actual cursed flame damage and delayed ownership");
                    check(r.party.combatStats().run(ownerSeat).dealt-ownOut==ratBefore-rat.HP&&r.party.combatStats().run(1-ownerSeat).dealt==peerOut,"owner receives exactly actual damage credit");
                    check(r.floor.heaps.get(c)!=null&&r.floor.heaps.get(c).peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.SoulRoastMeat,"original physical soul roast");
                }
                if(type.equals("corrosion"))check(rat.buff(Corrosion.class).responsibleChar(rat)==h,"original corrosion delayed source");
                if(hitPeer&&(b instanceof ToxicGas||b instanceof ConfusionGas||b instanceof CorrosiveGas)){
                    // Original gases act on the previous cur cells, not the
                    // newly diffused cells in off. Observe the next native tick.
                    check(!blobEffect(type,peer,peerBefore),"no premature gas effect");
                    check(b.get(peer.pos)&&blobOwner(b,peer.pos)==h,"actual diffused owner at peer");
                    advanceBlob(r,b);
                }
                if(hitPeer)check(blobEffect(type,peer,peerBefore)==affect,"actual blob consent: "+type);
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1],mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-trap-"),"0.3.2fix1",1006);
            if(mode.equals("read-cloud"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                int c=h.pos+2;Char enemy=Actor.findChar(c);
                Blob b=blobType(type).cast(r.floor.blobs.get(blobType(type)));
                check(enemy instanceof Rat&&b!=null&&blobOwner(b,c)==h,"fresh JVM native hazard source and target");
                int enemyBefore=enemy.HP,peerBefore=peer.HP;
                advanceBlob(r,b);
                check(blobEffect(type,enemy,enemyBefore),"restored native enemy effect");
                if(b instanceof ToxicGas||b instanceof ConfusionGas||b instanceof CorrosiveGas)advanceBlob(r,b);
                check(!blobEffect(type,peer,peerBefore),"restored native peer protection");
                if(type.equals("corrosion"))check(enemy.buff(Corrosion.class).responsibleChar(enemy)==h,"restored corrosion owner");
                if(b instanceof CursedFlame)check(enemy.HP<enemyBefore&&enemy.buff(CursedBurning.class).responsibleChar(enemy)==h,"restored native cursed flame delayed source");
            }else if(mode.equals("read"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                check(spell.quantity()==2&&spell.coopStoredFor(p)==null,"fresh physical owner");
                release(r,h,p,spell,type,false,false,h.pos+2);
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                int c=CoopWandAreaSmoke.blastCenter(r);
                CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2*r.floor.width()+2);
                ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual stack");
                ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                if(mode.equals("gate")||mode.equals("unsupported")){
                    Trap t=mode.equals("gate")?trap(type):new com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap();
                    if(mode.equals("unsupported"))check(!Trap.coopReclaimTypeSupported(t.getClass()),
                            "negative fixture must remain a genuinely unadmitted native trap");
                    Level.set(c-1,Terrain.TRAP);r.floor.setTrap(t,c-1).reveal();r.party.refreshVision();
                    cast(r,h,spell,c-1,false,0);
                    check(t.active&&spell.quantity()==2&&spell.coopStoredFor(h)==null,"closed/unsupported native input cannot cast or consume");
                    System.out.println("PASS native ReclaimTrap "+seat+" "+type+" "+mode);return;
                }
                store(r,h,p,spell,trap(type),c-1);
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){room.write(r.checkpoint());}
                else if(mode.equals("write-cloud")){
                    CoopFirstShopSmoke.moveFixture(r,p,c+r.floor.width());
                    CoopWandAreaSmoke.rat(r,c,100,100);
                    cast(r,h,spell,c,true,1);
                    Blob b=blobType(type).cast(r.floor.blobs.get(blobType(type)));
                    check(b!=null&&blobOwner(b,c)==h&&spell.quantity()==1,"actual hazard before checkpoint");
                    try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){room.write(r.checkpoint());}
                }else release(r,h,p,spell,type,mode.equals("ff"),true,c);
            }
            System.out.println("PASS native ReclaimTrap "+seat+" "+type+" "+mode);
        }
    }


    /** Original native ReclaimTrap darts under the explicit diagnostic-only
     * input route. Both the pending VFX actor and poison provenance are durable. */
    public static final class ReclaimDartSmoke {
        private static Trap trap(boolean poison){return poison
                ?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap()
                :new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap();}
        private static void ff(CoopGeneratedRun r,boolean enabled,int seat){
            if(enabled)for(int i=0;i<2;i++)check(r.party.inputs().submit(i,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual separate consent");
            else check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0),"actual unilateral disable");
            check(r.party.friendlyFire()==enabled,"actual agreed friendly fire");
        }
        private static com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.PendingDart pending(CoopGeneratedRun r,Hero owner,boolean poison){
            check(r.floor.coopPendingDarts.size()==1,"exactly one persistent native VFX dart pending");
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.PendingDart d=r.floor.coopPendingDarts.get(0);
            check(d.ownerId()==(owner==null?0:owner.id())&&d.poison()==poison
                    &&Actor.findById(d.id())==d&&Math.abs(d.cooldown())<.001f,"actual pending owner/type/id/native instant VFX deadline");
            return d;
        }
        private static void next(CoopGeneratedRun r,Actor actor){
            for(int i=0;i<1000;i++){
                Actor due=r.driver.due();
                if(due==actor){
                    com.watabou.utils.Random.pushGenerator(5837L);
                    try{check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual scheduled dart/poison actor");}
                    finally{com.watabou.utils.Random.popGenerator();}
                    return;
                }
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            throw new AssertionError("native pending actor never due");
        }
        private static int hp(Char ch){return ch.HP+ch.shielding();}
        private static void impact(CoopGeneratedRun r,int seat,boolean poison,Char target,Char other,boolean hit,boolean natural){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.PendingDart d=pending(r,natural?null:h,poison);
            int before=hp(target),untouched=hp(other);long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
            check(r.driver.due()==d,"VFX priority executes before another hero action or transition");
            next(r,d);
            check(r.floor.coopPendingDarts.isEmpty()&&Actor.findById(d.id())==null,"one physical pending event retired exactly once");
            check((hp(target)<before)==hit&&hp(other)==untouched,"actual original native damage / no ally damage or silent retarget");
            Poison effect=target.buff(Poison.class);
            check((effect!=null)==(poison&&hit),"actual native poison only after eligible impact");
            if(effect!=null)check(effect.responsibleChar(target)==h,"actual delayed poison owner");
            if(hit&&target instanceof Rat&&!natural)
                check(r.party.combatStats().run(seat).dealt-own==before-hp(target)
                        &&r.party.combatStats().run(1-seat).dealt==mate,"actual original impact credits only the caster");
            if(natural)check(r.party.combatStats().run(seat).dealt==own&&r.party.combatStats().run(1-seat).dealt==mate,"ordinary environmental trap never becomes player damage");
        }
        private static void poisonTick(CoopGeneratedRun r,int seat,Char victim,boolean protectedPeer){
            Hero h=r.party.heroes()[seat];
            Poison poison=victim.buff(Poison.class);
            check(poison!=null&&poison.responsibleChar(victim)==h,"actual persistent poison attribution");
            int hp=hp(victim);long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
            if(protectedPeer)ff(r,false,seat);
            next(r,poison);
            if(protectedPeer)check(hp(victim)==hp&&victim.buff(Poison.class)==null,"actual later consent withdrawal stops proven friendly poison");
            else check(hp(victim)<hp&&r.party.combatStats().run(seat).dealt-own==hp-hp(victim)&&r.party.combatStats().run(1-seat).dealt==mate,
                    "actual later poison tick credited to the original caster");
        }
        private static void save(CoopGeneratedRun r,String path)throws Exception{
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){room.write(r.checkpoint());}
        }
        private static final class DartClient implements AutoCloseable {
            final com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient client;
            final java.util.ArrayList<com.badlogic.gdx.utils.JsonValue> packets=new java.util.ArrayList<>();
            DartClient(int port,int seat,String token){
                client=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient("127.0.0.1",port,"",seat,token);
            }
            void poll(){for(int i=0;i<256;i++){
                com.badlogic.gdx.utils.JsonValue p=client.poll();if(p==null)return;
                check(!"transport_error".equals(p.getString("type")),"actual native wire "+p);packets.add(p);
            }}
            com.badlogic.gdx.utils.JsonValue frame(){return client.latest();}
            com.badlogic.gdx.utils.JsonValue actor(com.badlogic.gdx.utils.JsonValue f,int id){
                if(f!=null)for(com.badlogic.gdx.utils.JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
                return null;
            }
            com.badlogic.gdx.utils.JsonValue spell(com.badlogic.gdx.utils.JsonValue f){
                if(f!=null)for(com.badlogic.gdx.utils.JsonValue i:f.get("inventory"))
                    if("ReclaimTrap".equals(i.getString("knownType","")))return i;
                return null;
            }
            boolean ack(long seq){for(com.badlogic.gdx.utils.JsonValue f:packets)
                if("input_ack".equals(f.getString("type"))&&f.getLong("sequence")==seq)return f.getBoolean("queued");
                return false;
            }
            com.badlogic.gdx.utils.JsonValue launch(long seq,int owner){
                for(com.badlogic.gdx.utils.JsonValue f:packets)if("frame".equals(f.getString("type"))){
                    com.badlogic.gdx.utils.JsonValue e=f.get("event");
                    if("THROW_ITEM".equals(e.getString("kind",""))&&e.getInt("actorId")==owner&&e.getLong("inputSequence")==seq)return f;
                }
                return null;
            }
            com.badlogic.gdx.utils.JsonValue impact(long revision,int target){
                for(com.badlogic.gdx.utils.JsonValue f:packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>revision){
                    com.badlogic.gdx.utils.JsonValue e=actor(f,target);
                    if(e!=null&&e.getInt("hp")<100)return f;
                }
                return null;
            }
            com.badlogic.gdx.utils.JsonValue revision(long revision){
                for(com.badlogic.gdx.utils.JsonValue f:packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==revision)return f;
                return null;
            }
            @Override public void close(){client.close();}
        }
        private static void await(DartClient a,DartClient b,java.util.function.BooleanSupplier condition)throws Exception{
            for(int i=0;i<3000;i++){a.poll();b.poll();if(a.client.ready()&&b.client.ready()&&condition.getAsBoolean())return;Thread.sleep(10);}
            throw new AssertionError("actual dual TCP dart timeout");
        }
        private static void tcp(int seat,boolean poison)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] fixture=new int[4]; // visible cell, original target ID, owner ID, companion ID
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-dart-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopTransitionSmoke.clearThreats(r);
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        h.HP=h.HT=p.HP=p.HT=100;
                        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                        CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w*2+2);
                        ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual private spell");
                        ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                        Trap trap=trap(poison);Level.set(c-1,Terrain.TRAP);r.floor.setTrap(trap,c-1).reveal();r.party.refreshVision();
                        ReclaimTrapSmoke.cast(r,h,spell,c-1,true,2);
                        check(!trap.active&&spell.coopStoredFor(h)==trap.getClass(),"actual stored native dart");
                        for(int i=0;r.driver.due()!=h||r.driver.recovery(seat)!=null;i++){
                            check(i<1000,"actual caster reaches normal input boundary");Actor due=r.driver.due();
                            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                            CoopTransitionSmoke.advance(r);
                        }
                        Rat enemy=CoopWandAreaSmoke.rat(r,c,100,100);Actor.rebaseCoopActor(enemy,1000);
                        r.party.refreshVision();fixture[0]=c;fixture[1]=enemy.id();fixture[2]=h.id();fixture[3]=p.id();
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"actual-reclaim-dart-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native fixture "+failure.get());
                try(DartClient a=new DartClient(server.port(),0,t0);DartClient b=new DartClient(server.port(),1,t1)){
                    DartClient one=seat==0?a:b,other=seat==0?b:a;
                    await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")&&one.frame().getInt("dueSlot")==seat
                            &&one.spell(one.frame())!=null&&a.actor(a.frame(),fixture[1])!=null&&b.actor(b.frame(),fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue row=one.spell(one.frame());
                    check(row.getInt("quantity")==2&&other.spell(other.frame())==null,"actual private owner item on authenticated sockets");
                    long seq=one.client.submit(Kind.THROW_ITEM,row.getInt("handle"),fixture[0]);
                    check(seq>=0,"actual authenticated native launch sent");
                    await(a,b,()->one.ack(seq)&&one.launch(seq,fixture[2])!=null);
                    com.badlogic.gdx.utils.JsonValue launched=one.launch(seq,fixture[2]);long rev=launched.getLong("revision");
                    check(one.actor(launched,fixture[1]).getInt("hp")==100&&one.spell(launched).getInt("quantity")==1,"actual wire launch consumes once before VFX impact");
                    await(a,b,()->one.impact(rev,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue first=one.impact(rev,fixture[1]);long impactRev=first.getLong("revision");
                    await(a,b,()->other.revision(impactRev)!=null);
                    for(DartClient c:new DartClient[]{a,b}){
                        com.badlogic.gdx.utils.JsonValue frame=c.revision(impactRev),enemy=c.actor(frame,fixture[1]);
                        boolean poisoned=false;for(com.badlogic.gdx.utils.JsonValue buff:enemy.get("buffs"))if("Poison".equals(buff.asString()))poisoned=true;
                        check(enemy.getInt("hp")==one.actor(first,fixture[1]).getInt("hp")&&enemy.getInt("hp")<100
                                &&poisoned==poison&&c.actor(frame,fixture[3]).getInt("hp")==100,"actual shared native impact revision, original poison and untouched ally");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual authority failed",failure.get());
            check(!auth.isAlive(),"actual authority finished");
            System.out.println("PASS native reclaim dart actual dual TCP seat="+seat+" poison="+poison);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean poison="poison".equals(args[1]);String mode=args[2];
            if(mode.equals("tcp")){tcp(seat,poison);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-dart-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                if(mode.equals("read-natural")){
                    pending(r,null,false);impact(r,seat,false,p,h,true,true);
                }else{
                    Char enemy=Actor.findChar(h.pos+2);check(enemy instanceof Rat,"actual restored native target");
                    if(mode.equals("read-pending")){
                        ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                        check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&hp(enemy)==100,"actual consumed spell before restored pending impact");
                        impact(r,seat,poison,enemy,p,true,false);
                    }else poisonTick(r,seat,enemy,false);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=100;
                int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2*w+2);
                if(mode.equals("write-natural")||mode.equals("natural")){
                    CoopFirstShopSmoke.moveFixture(r,p,c);
                    Trap t=trap(false);Level.set(c,Terrain.TRAP);r.floor.setTrap(t,c).reveal();
                    CoopDM300Smoke.event(r,()->t.trigger());
                    check(!t.active&&hp(p)==100,"actual natural trap delayed, not synchronous or duplicated");
                    pending(r,null,false);
                    if(mode.equals("write-natural"))save(r,args[3]);else impact(r,seat,false,p,h,true,true);
                }else{
                    ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual physical stack");
                    ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);Trap t=trap(poison);
                    Level.set(c-1,Terrain.TRAP);r.floor.setTrap(t,c-1).hide();r.party.refreshVision();
                    check(t.visible&&t.active&&spell.coopCanCast(h,c-1)&&!spell.coopCanCast(p,c-1),"native non-hideable dart and private capability");
                    if(mode.equals("gate")){
                        ReclaimTrapSmoke.cast(r,h,spell,c-1,false,0);
                        check(t.active&&spell.quantity()==2&&spell.coopStoredFor(h)==null&&r.floor.coopPendingDarts.isEmpty(),"production route remains closed");
                        System.out.println("PASS native reclaim dart "+seat+" "+args[1]+" "+mode);return;
                    }
                    ReclaimTrapSmoke.cast(r,h,spell,c-1,true,2);
                    check(!t.active&&r.floor.map[c-1]==Terrain.INACTIVE_TRAP&&spell.quantity()==2
                            &&spell.coopStoredFor(h)==t.getClass()&&spell.coopStoredFor(p)==null,"actual native storage/disarm/time and private class");
                    boolean revoked=mode.equals("revoked"),ally=mode.equals("safe")||mode.equals("ff")||revoked,
                            fallback=mode.equals("downed"),self=mode.equals("self");
                    if(ally||fallback)CoopFirstShopSmoke.moveFixture(r,p,c);
                    if(fallback){p.HP=1;p.damage(p.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
                        check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual native downed target");}
                    if(self)CoopFirstShopSmoke.moveFixture(r,h,c);
                    Rat enemy=CoopWandAreaSmoke.rat(r,ally||fallback||self?c+w:c,100,100);
                    Char target=ally?p:self?h:enemy,other=ally||self?enemy:p;
                    if(mode.equals("ff")||revoked)ff(r,true,seat);
                    int hp=hp(target),otherHP=hp(other);
                    ReclaimTrapSmoke.cast(r,h,spell,c,true,1);
                    check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&h.buff(ReclaimTrap.ReclaimedTrap.class)==null
                            &&hp(target)==hp&&hp(other)==otherHP&&target.buff(Poison.class)==null,"actual delayed native launch consumes once, no inline damage");
                    pending(r,h,poison);
                    if(revoked)ff(r,false,seat);
                    if(mode.equals("owner-down")){
                        h.HP=1;h.damage(h.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
                        check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual original caster downed after committed native launch");
                    }
                    if(mode.equals("write-pending"))save(r,args[3]);
                    else{
                        impact(r,seat,poison,target,other,!mode.equals("safe")&&!revoked,false);
                        if(poison&&!mode.equals("safe")&&!revoked&&!fallback&&!self){
                            if(mode.equals("write-poison"))save(r,args[3]);
                            else poisonTick(r,seat,target,ally);
                        }
                    }
                }
            }
            System.out.println("PASS native reclaim dart "+seat+" "+args[1]+" "+mode);
        }
    }

    /** Original delayed Rime trap, native fixed gas geometry and level-local
     * persistence with exact caster attribution on both real cloud actors. */
    public static final class ReclaimRimeSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap> TYPE=
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard> BLIZZARD=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.class;
        private static final com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type DOWN=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT,UP=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE;
        private static com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.PendingRime pending(CoopGeneratedRun r,Hero owner){
            check(r.floor.coopPendingRimes.size()==1,"exactly one original native pending Rime record");
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.PendingRime event=r.floor.coopPendingRimes.get(0);
            check(event.ownerId()==(owner==null?0:owner.id())&&Actor.findById(event.id())==event,
                    "actual registered single native pending Rime and caster ID");
            return event;
        }
        private static int prepare(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HP=h.HT=p.HP=p.HT=100;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            Level.set(c+2*w+1,Terrain.WALL);Level.set(c-2*w-2,Terrain.WALL);
            return c;
        }
        private static void noCloud(CoopGeneratedRun r){
            Blob confusion=r.floor.blobs.get(ConfusionGas.class),blizzard=r.floor.blobs.get(BLIZZARD);
            check((confusion==null||confusion.volume==0)&&(blizzard==null||blizzard.volume==0),"no premature or off-floor native cloud release");
        }
        private static void ff(CoopGeneratedRun r,int seat,boolean enabled){
            if(enabled)for(int i=0;i<2;i++)check(r.party.inputs().submit(i,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual individual consent");
            else check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0),"actual consent withdrawal");
            check(r.party.friendlyFire()==enabled,"actual room consent");
        }
        private static void next(CoopGeneratedRun r,Actor actor){
            for(int i=0;i<1000;i++){
                Actor due=r.driver.due();
                if(due==actor){check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native Rime/cloud actor");return;}
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            throw new AssertionError("native Rime or cloud actor never due");
        }
        private static void geometry(CoopGeneratedRun r,Hero owner,int center){
            ConfusionGas g=(ConfusionGas)r.floor.blobs.get(ConfusionGas.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard b=BLIZZARD.cast(r.floor.blobs.get(BLIZZARD));
            check(g!=null&&b!=null&&g.volume==1000&&b.volume==1080,"actual native exact mass of both clouds including center compensation");
            int w=r.floor.width(),nonzero=0;
            for(int c=0;c<r.floor.length();c++){
                int dx=c%w-center%w,dy=c/w-center/w;
                boolean in=Math.abs(dx)<=2&&Math.abs(dy)<=2;
                boolean wall=c==center+2*w+1||c==center-2*w-2;
                int gv=in&&!wall?(c==center?120:40):0;
                int bv=in&&!wall?(c==center?200:40):0;
                check(g.cur[c]==gv&&b.cur[c]==bv,"actual native exact reachable five-by-five seed cell "+c+" g="+g.cur[c]+" b="+b.cur[c]+" expected="+gv+"/"+bv);
                if(gv>0){
                    nonzero++;
                    check(g.provenOwnerAt(c)==owner&&b.provenOwnerAt(c)==owner,"both original clouds retain exact source or environmental origin in every cell");
                }
            }
            check(nonzero==23,"two real blocked cells redistributed to the original center");
        }
        private static void release(CoopGeneratedRun r,Hero owner,int center){
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.PendingRime event=pending(r,owner);
            check(event.cell()==center&&event.cooldown()>=0f&&event.cooldown()<=1.0001f,"original native one-world-tick warning");
            float deadline=Actor.absoluteTime()+event.cooldown();noCloud(r);
            next(r,event);
            check(Math.abs(Actor.absoluteTime()-deadline)<.001f&&r.floor.coopPendingRimes.isEmpty()&&Actor.findById(event.id())==null,
                    "actual native release occurs exactly at persisted deadline and retires once");
            geometry(r,owner,center);
        }
        private static boolean cold(Char ch){return ch.buff(Chill.class)!=null||ch.buff(Frost.class)!=null;}
        private static void effects(CoopGeneratedRun r,int seat,boolean affectPeer,boolean natural,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(c);
            check(enemy instanceof Rat&&p.pos==c+r.floor.width(),"actual original enemy/peer positions inside cloud");
            ConfusionGas g=(ConfusionGas)r.floor.blobs.get(ConfusionGas.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard b=BLIZZARD.cast(r.floor.blobs.get(BLIZZARD));
            check(enemy.buff(Vertigo.class)==null&&p.buff(Vertigo.class)==null&&!cold(enemy)&&!cold(p),"no synthetic pre-applied effects");
            next(r,g);check(enemy.buff(Vertigo.class)!=null&&(p.buff(Vertigo.class)!=null)==affectPeer,"actual native confusion and exact friendly consent");
            // Both original blob actors share a boundary; Blizzard may have
            // resolved already while reaching the confusion actor.
            if(!cold(enemy))next(r,b);
            check(cold(enemy)&&cold(p)==affectPeer,"actual original chilling/freezing and exact friendly consent");
            if(natural)check(g.provenOwnerAt(c)==null&&b.provenOwnerAt(c)==null,"natural gas remains environmental");
        }
        private static void save(CoopGeneratedRun r,String path,int center,int id)throws Exception{
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle root=r.checkpoint();root.put("rime_test_center",center);root.put("rime_test_id",id);room.write(root);
            }
        }
        private static void travel(CoopGeneratedRun r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type type){
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition t=CoopTransitionSmoke.stair(r.floor,type);
            CoopTransitionSmoke.place(r,t);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,t);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual both-vote ordinary stair preserves native pending floor effect");
        }
        private static boolean status(com.badlogic.gdx.utils.JsonValue e,String type){
            if(e==null)return false;
            for(com.badlogic.gdx.utils.JsonValue b:e.get("buffs"))if(type.equals(b.asString()))return true;
            return false;
        }
        private static boolean cloudStatuses(com.badlogic.gdx.utils.JsonValue e){
            return status(e,"Vertigo")&&(status(e,"Chill")||status(e,"Frost"));
        }
        private static com.badlogic.gdx.utils.JsonValue firstBoth(ReclaimDartSmoke.DartClient c,long rev,int target){
            for(com.badlogic.gdx.utils.JsonValue f:c.packets)
                if("frame".equals(f.getString("type"))&&f.getLong("revision")>rev&&cloudStatuses(c.actor(f,target)))return f;
            return null;
        }
        private static boolean quietBoundary(ReclaimDartSmoke.DartClient a,ReclaimDartSmoke.DartClient b,int[] fixture){
            if(a.frame().getLong("revision")!=b.frame().getLong("revision")||a.frame().getBoolean("paused")||b.frame().getBoolean("paused"))return false;
            int due=a.frame().getInt("dueSlot");
            if(due<0||due>1||b.frame().getInt("dueSlot")!=due)return false;
            for(com.badlogic.gdx.utils.JsonValue e:a.frame().get("entities"))if(e.getInt("slot",-1)==due){
                com.badlogic.gdx.utils.JsonValue recovery=e.get("recoveryKind");
                return recovery==null||recovery.isNull();
            }
            return false;
        }
        private static void tcp(int seat)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] fixture=new int[4]; // actual center, enemy, original caster and peer actor IDs
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rime-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        int c=prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual private Rime storage item");
                        ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);Trap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap();
                        Level.set(c-1,Terrain.TRAP);r.floor.setTrap(trap,c-1).reveal();r.party.refreshVision();
                        ReclaimTrapSmoke.cast(r,h,spell,c-1,true,2);
                        check(spell.coopStoredFor(h)==TYPE&&!trap.active,"actual private stored Rime before socket cast");
                        for(int i=0;r.driver.due()!=h||r.driver.recovery(seat)!=null;i++){
                            check(i<1000,"actual owner reaches native input boundary");Actor due=r.driver.due();
                            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                            CoopTransitionSmoke.advance(r);
                        }
                        Rat enemy=CoopWandAreaSmoke.rat(r,c,100,100);Actor.rebaseCoopActor(enemy,1000);
                        r.party.refreshVision();fixture[0]=c;fixture[1]=enemy.id();fixture[2]=h.id();fixture[3]=p.id();
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"actual-rime-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual Rime authority "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);
                    ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient one=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->quietBoundary(a,b,fixture)&&one.frame().getInt("dueSlot")==seat
                            &&one.spell(one.frame())!=null&&a.actor(a.frame(),fixture[1])!=null&&b.actor(b.frame(),fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue row=one.spell(one.frame());
                    check(row.getInt("quantity")==2&&other.spell(other.frame())==null,"actual private physical Rime item");
                    long seq=one.client.submit(Kind.THROW_ITEM,row.getInt("handle"),fixture[0]);
                    check(seq>=0,"authenticated actual native Rime cast");
                    ReclaimDartSmoke.await(a,b,()->one.ack(seq)&&one.launch(seq,fixture[2])!=null);
                    com.badlogic.gdx.utils.JsonValue launched=one.launch(seq,fixture[2]);long rev=launched.getLong("revision");
                    float start=launched.getFloat("time");
                    check(one.spell(launched).getInt("quantity")==1&&!cloudStatuses(one.actor(launched,fixture[1]))
                            &&!status(one.actor(launched,fixture[1]),"Vertigo")&&!status(one.actor(launched,fixture[1]),"Chill"),
                            "actual committed launch consumes only once without immediate Rime effects");
                    for(int i=0;firstBoth(one,rev,fixture[1])==null;i++){
                        check(i<24,"real personal waits reach native one-turn release");
                        ReclaimDartSmoke.await(a,b,()->firstBoth(one,rev,fixture[1])!=null||quietBoundary(a,b,fixture));
                        if(firstBoth(one,rev,fixture[1])!=null)break;
                        int due=a.frame().getInt("dueSlot");
                        ReclaimDartSmoke.DartClient active=due==0?a:b;
                        long before=a.frame().getLong("revision"),wait=active.client.submit(Kind.WAIT,-1,0);
                        check(wait>=0,"actual personal wait");
                        ReclaimDartSmoke.await(a,b,()->active.ack(wait)&&(a.frame().getLong("revision")>before||firstBoth(one,rev,fixture[1])!=null));
                    }
                    com.badlogic.gdx.utils.JsonValue effect=firstBoth(one,rev,fixture[1]);long at=effect.getLong("revision");
                    check(effect.getFloat("time")-start>=1f-.001f,"actual wire status cannot precede original one-turn native timer");
                    ReclaimDartSmoke.await(a,b,()->other.revision(at)!=null);
                    for(ReclaimDartSmoke.DartClient client:new ReclaimDartSmoke.DartClient[]{a,b}){
                        com.badlogic.gdx.utils.JsonValue frame=client.revision(at),enemy=client.actor(frame,fixture[1]),peer=client.actor(frame,fixture[3]);
                        check(cloudStatuses(enemy)&&enemy.getInt("hp")==100&&peer.getInt("hp")==100&&!status(peer,"Vertigo")&&!status(peer,"Chill")&&!status(peer,"Frost"),
                                "same actual native dual cloud status revision and default protected teammate");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual Rime authority failed",failure.get());
            check(!auth.isAlive(),"actual authority finished");
            System.out.println("PASS native ReclaimRime actual dual TCP "+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            if(mode.equals("tcp")){tcp(seat);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-rime-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){
                com.watabou.utils.Bundle root=room.read();int center=root.getInt("rime_test_center"),id=root.getInt("rime_test_id");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat];boolean natural=mode.equals("read-natural")||mode.equals("read-away");
                    if(mode.equals("read-away")){
                        check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2&&r.floor.coopPendingRimes.isEmpty()&&Actor.findById(id)==null,"fresh JVM never registers inactive-floor native pending event");
                        noCloud(r);travel(r,UP);check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==1,"actual return to old native floor");
                        com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.PendingRime d=pending(r,null);
                        check(d.id()==id&&Math.abs(d.cooldown()-1f)<.001f,"restored retained-floor native ID/deadline");
                        release(r,null,center);
                    }else if(mode.equals("read-cloud")){
                        check(r.floor.coopPendingRimes.isEmpty(),"restored completed original release cannot repeat");
                        geometry(r,h,center);effects(r,seat,false,false,center);
                    }else{
                        com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.PendingRime d=pending(r,natural?null:h);
                        check(d.id()==id&&Math.abs(d.cooldown()-1f)<.001f,"exact fresh-JVM pending ID and one-tick native deadline");
                        release(r,natural?null:h,center);effects(r,seat,natural,natural,center);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                int c=prepare(r,seat);boolean natural=mode.equals("natural")||mode.equals("write-natural")||mode.equals("away")||mode.equals("write-away")||mode.equals("removed");
                if(natural){
                    Trap t=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap();
                    Level.set(c,Terrain.TRAP);r.floor.setTrap(t,c).reveal();
                    if(!mode.endsWith("away")&&!mode.equals("removed")){Rat enemy=CoopWandAreaSmoke.rat(r,c,100,100);Actor.rebaseCoopActor(enemy,1000);}
                    CoopDM300Smoke.event(r,()->{t.trigger();t.activate();});
                    check(!t.active,"actual native trap activation disarms once");
                }else{
                    ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual owned ReclaimTrap");
                    ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);Trap t=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap();
                    Level.set(c-1,Terrain.TRAP);r.floor.setTrap(t,c-1).reveal();r.party.refreshVision();
                    check(spell.coopCanCast(h,c-1)&&!spell.coopCanCast(p,c-1),"actual private storage capability");
                    if(mode.equals("gate")){
                        ReclaimTrapSmoke.cast(r,h,spell,c-1,false,0);
                        check(t.active&&spell.quantity()==2&&spell.coopStoredFor(h)==null&&r.floor.coopPendingRimes.isEmpty(),"production spell route stays closed");
                        System.out.println("PASS native ReclaimRime "+seat+" "+mode);return;
                    }
                    ReclaimTrapSmoke.cast(r,h,spell,c-1,true,2);
                    check(!t.active&&spell.quantity()==2&&spell.coopStoredFor(h)==TYPE&&spell.coopStoredFor(p)==null,"actual private one native stored trap");
                    Rat enemy=CoopWandAreaSmoke.rat(r,c,100,100);Actor.rebaseCoopActor(enemy,1000);
                    if(mode.equals("ff")||mode.equals("revoked"))ff(r,seat,true);
                    ReclaimTrapSmoke.cast(r,h,spell,c,true,1);
                    check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&r.driver.recovery(seat)!=null,"actual consumed one native cast with personal recovery, no early stair");
                }
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.PendingRime event=pending(r,natural?null:h);int id=event.id();
                check(event.cell()==c&&Math.abs(event.cooldown()-1f)<.001f,"exact original one world-tick delay");
                noCloud(r);
                if(mode.equals("write-pending")||mode.equals("write-natural"))save(r,args[2],c,id);
                else if(mode.equals("removed")){
                    r.floor.traps.remove(c);Level.set(c,Terrain.EMPTY);next(r,event);
                    check(r.floor.coopPendingRimes.isEmpty()&&Actor.findById(id)==null,"removed natural trap retires its old native event");
                    noCloud(r);
                }else if(mode.endsWith("away")){
                    // Both legal hero decision boundaries before the actual
                    // delayed natural event. The old local timer must freeze.
                    Actor.rebaseCoopActor(h,0);Actor.rebaseCoopActor(p,0);
                    Level old=r.floor;travel(r,DOWN);
                    check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2&&r.floor!=old&&r.floor.coopPendingRimes.isEmpty()&&old.coopPendingRimes.size()==1
                            &&Actor.findById(id)==null,"actual two-party departure retains event only on old floor");noCloud(r);
                    if(mode.equals("write-away"))save(r,args[2],c,id);
                    else{
                        travel(r,UP);check(r.floor==old&&pending(r,null)==event&&event.id()==id&&Math.abs(event.cooldown()-1f)<.001f,"original retained native actor, exact local deadline on return");
                        release(r,null,c);
                    }
                }else{
                    if(mode.equals("revoked"))ff(r,seat,false);
                    if(mode.equals("owner-down")){
                        h.HP=1;h.damage(h.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
                        check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual caster downed after native release commitment");
                    }
                    release(r,natural?null:h,c);
                    if(mode.equals("write-cloud"))save(r,args[2],c,id);
                    else effects(r,seat,natural||mode.equals("ff"),natural,c);
                }
            }
            System.out.println("PASS native ReclaimRime "+seat+" "+mode);
        }
    }

    /** Exact known native armor weight and no hidden glyph, level or peer disclosure. */
    public static final class LeadenProjectionSmoke {
        private static void verify(CoopGeneratedRun r,int seat,LeatherArmor armor){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(owner.belongings.armor==armor,"actual owner equipped native leather armor");
            int handle=handle(r,owner,armor),actual=armor.STRReq();
            int base=armor.STRReq(armor.level())+armor.randomModeSTRReqOffset;
            check(actual>base,"actual native Leaden increases strength requirement");
            CoopWorldJournal.InventoryItem row=ringProjection(r,owner,armor);
            check(row.strengthRequirement==actual&&row.levelKnown&&row.curseKnown,"known owner exact actual weight with Leaden and random offset");
            for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(1-seat).inventory)
                check(i.handle!=handle,"foreign private armor handle never disclosed");
            com.badlogic.gdx.utils.JsonValue own=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(seat),true,0));
            com.badlogic.gdx.utils.JsonValue foreign=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(1-seat),true,0));
            int found=0;
            for(com.badlogic.gdx.utils.JsonValue i:own.get("inventory"))if(i.getInt("handle")==handle){
                check(i.getInt("strengthRequirement")==actual,"exact private wire strength requirement");found++;
            }
            check(found==1,"only actual owned wire item");
            for(com.badlogic.gdx.utils.JsonValue i:foreign.get("inventory"))
                check(i.getInt("handle")!=handle,"no other player item wire leak");
            armor.cursedKnown=false;
            check(ringProjection(r,owner,armor).strengthRequirement==base,"unknown curse must not leak into numerical requirement");
            armor.levelKnown=false;
            check(ringProjection(r,owner,armor).strengthRequirement==armor.STRReq(0),"unknown actual level and offset hidden");
            armor.cursedKnown=true;
            check(ringProjection(r,owner,armor).strengthRequirement==armor.STRReq(0)+(actual-base),"known curse only, level estimate");
            armor.levelKnown=true;
            MagicImmune immune=Buff.affect(owner,MagicImmune.class,10f);
            check(armor.STRReq()==base&&ringProjection(r,owner,armor).strengthRequirement==base,"actual owner magic immunity suspends glyph contribution");
            check(peer.buff(MagicImmune.class)==null,"no teammate magic immunity");
            immune.detach();
            check(ringProjection(r,owner,armor).strengthRequirement==actual,"original known glyph requirement returns");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-leaden-view-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    verify(r,seat,(LeatherArmor)r.party.heroes()[seat].belongings.armor);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);Hero owner=r.party.heroes()[seat];
                LeatherArmor armor=new LeatherArmor();armor.level(3);armor.identify(false);armor.cursed=false;
                armor.randomModeSTRReqOffset=1;
                check(armor.collect(owner.belongings.backpack),"actual physical armor obtained");
                equip(r,owner,armor,CoopEquipment.ARMOR);
                armor.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Leaden());armor.cursed=true;armor.cursedKnown=true;
                RingOfArcana ring=new RingOfArcana();ring.level(4);ring.identify(false);ring.cursed=false;
                check(ring.collect(owner.belongings.backpack),"actual owner Arcana ring");equip(r,owner,ring,CoopEquipment.MISC);
                verify(r,seat,armor);
                if(mode.equals("write"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            }
            System.out.println("PASS owner known native Leaden strength preview "+seat+" "+mode);
        }
    }

    public static final class ReclaimRaySmoke {
        private static Trap ray(boolean grim){
            return grim?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap()
                    :new com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap();
        }
        private static void pending(CoopGeneratedRun r,Hero caster){
            check(r.floor.coopPendingDarts.size()==1,"exactly one native grim VFX pending");
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.PendingDart d=r.floor.coopPendingDarts.get(0);
            check(d.grim()&&!d.poison()&&d.ownerId()==(caster==null?0:caster.id())
                    &&Actor.findById(d.id())==d&&r.driver.due()==d&&Math.abs(d.cooldown())<.001f,"original native instant VFX priority and exact owner");
        }
        private static void resolve(CoopGeneratedRun r,Hero caster,boolean grim){
            if(grim){pending(r,caster);Actor d=r.floor.coopPendingDarts.get(0);ReclaimDartSmoke.next(r,d);
                check(Actor.findById(d.id())==null&&r.floor.coopPendingDarts.isEmpty(),"single physical native grim event retired");}
            else check(r.floor.coopPendingDarts.isEmpty(),"actual disintegration synchronous");
        }
        private static void damage(CoopGeneratedRun r,int seat,boolean grim,Char target,Char other,int before,int untouched,
                                   long ownerBefore,long peerBefore,boolean hit,boolean natural){
            int after=ReclaimDartSmoke.hp(target),loss=before-after;
            if(hit){
                if(grim&&target instanceof Hero)check(loss==90&&after==10,"original 90% hero cap on either seat "+loss);
                else if(grim)check(!target.isAlive()&&loss==before,"original forced-fatal unresistant native mob damage");
                else check(loss>=30+com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth&&loss<=50+com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth,"original magic damage NormalIntRange(30,50) + depth "+loss);
            }else check(loss==0,"actual native immunity/consent prevents damage, no retarget");
            check(ReclaimDartSmoke.hp(other)==untouched,"non-target truly untouched");
            if(natural)check(r.party.combatStats().run(seat).dealt==ownerBefore&&r.party.combatStats().run(1-seat).dealt==peerBefore,"environment is never player credit");
            else if(target instanceof Rat&&hit)
                check(r.party.combatStats().run(seat).dealt-ownerBefore==loss&&r.party.combatStats().run(1-seat).dealt==peerBefore,"only true caster receives actual PvE damage credit "+loss);
        }
        private static void tcp(int seat,boolean grim)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] fixture=new int[3];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-ray-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopTransitionSmoke.clearThreats(r);
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        h.HP=h.HT=p.HP=p.HT=100;
                        int c=CoopWandAreaSmoke.blastCenter(r);
                        CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c);
                        ReclaimDartSmoke.ff(r,true,seat);
                        ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual private spell");
                        ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                        Trap trap=ray(grim);Level.set(c-1,Terrain.TRAP);r.floor.setTrap(trap,c-1).reveal();r.party.refreshVision();
                        ReclaimTrapSmoke.cast(r,h,spell,c-1,true,2);
                        for(int i=0;r.driver.due()!=h||r.driver.recovery(seat)!=null;i++){
                            check(i<1000,"actual owner normal turn");Actor due=r.driver.due();
                            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                            CoopTransitionSmoke.advance(r);
                        }
                        r.party.refreshVision();fixture[0]=c;fixture[1]=h.id();fixture[2]=p.id();
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"actual-reclaim-ray-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);
                    ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient one=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")
                            &&one.frame().getInt("dueSlot")==seat&&one.spell(one.frame())!=null
                            &&a.actor(a.frame(),fixture[2])!=null&&b.actor(b.frame(),fixture[2])!=null);
                    com.badlogic.gdx.utils.JsonValue row=one.spell(one.frame());
                    check(row.getInt("quantity")==2&&other.spell(other.frame())==null,"actual private owner item");
                    long seq=one.client.submit(Kind.THROW_ITEM,row.getInt("handle"),fixture[0]);
                    ReclaimDartSmoke.await(a,b,()->one.ack(seq)&&one.launch(seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launched=one.launch(seq,fixture[1]);
                    long rev=launched.getLong("revision");
                    check(one.spell(launched).getInt("quantity")==1,"exactly one actual wire spell consumed");
                    if(grim){
                        check(one.actor(launched,fixture[2]).getInt("hp")==100,"deferred native VFX not inline");
                        ReclaimDartSmoke.await(a,b,()->one.impact(rev,fixture[2])!=null);
                    }
                    com.badlogic.gdx.utils.JsonValue hit=grim?one.impact(rev,fixture[2]):launched;
                    long hitRev=hit.getLong("revision");ReclaimDartSmoke.await(a,b,()->other.revision(hitRev)!=null);
                    for(ReclaimDartSmoke.DartClient c:new ReclaimDartSmoke.DartClient[]{a,b}){
                        com.badlogic.gdx.utils.JsonValue frame=c.revision(hitRev);
                        int hp=c.actor(frame,fixture[2]).getInt("hp");
                        check((grim?hp==10:hp>=49&&hp<=69)&&c.actor(frame,fixture[1]).getInt("hp")==100,
                                "actual shared wire native magic damage/cap, true unaffected caster "+hp);
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual authority failed",failure.get());
            check(!auth.isAlive(),"actual authority finished");
            System.out.println("PASS native reclaim ray actual dual TCP seat="+seat+" grim="+grim);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean grim="grim".equals(args[1]);String mode=args[2];
            if(mode.equals("tcp")){tcp(seat,grim);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-ray-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                boolean natural=mode.equals("read-natural");
                if(mode.equals("read-stored")){
                    ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                    check(spell.quantity()==2&&spell.coopStoredFor(h)==ray(grim).getClass(),"native original owner selection persisted");
                    Char enemy=Actor.findChar(h.pos+2);check(enemy instanceof Rat,"actual restored ray target");
                    long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
                    ReclaimTrapSmoke.cast(r,h,spell,enemy.pos,true,1);resolve(r,h,grim);
                    damage(r,seat,grim,enemy,p,100,100,own,mate,true,false);
                }else if(mode.equals("read-immune")){
                    check(p.buff(MagicImmune.class)!=null&&p.HP==p.HT&&p.HP>0,"native magic immunity persisted with actual native max HP");
                    int hp=p.HP;resolve(r,h,true);check(p.HP==hp&&r.party.life(1-seat)==CoopParty.Life.ACTIVE,"restored native immunity suppresses grim");
                }else{
                    int c=h.pos+2;Char target=natural?p:Actor.findChar(c);check(target!=null&&target.HP==100,"actual pending target restored");
                    long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
                    resolve(r,natural?null:h,true);damage(r,seat,true,target,natural?h:p,100,100,own,mate,true,natural);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                h.HP=h.HT=p.HP=p.HT=100;
                int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2*w+2);
                boolean natural=mode.equals("natural")||mode.equals("write-natural");
                if(natural){
                    CoopFirstShopSmoke.moveFixture(r,p,c);
                    Trap trap=ray(grim);Level.set(c,Terrain.TRAP);r.floor.setTrap(trap,c).reveal();
                    long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
                    CoopDM300Smoke.event(r,()->trap.trigger());check(!trap.active,"actual natural trap disarmed");
                    if(mode.equals("write-natural")){pending(r,null);ReclaimDartSmoke.save(r,args[3]);}
                    else{resolve(r,null,grim);damage(r,seat,grim,p,h,100,100,own,mate,true,true);}
                }else{
                    Trap trap=ray(grim);Level.set(c-1,Terrain.TRAP);r.floor.setTrap(trap,c-1).hide();r.party.refreshVision();
                    ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual native stack");
                    ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                    check(trap.visible&&spell.coopCanCast(h,c-1)&&!spell.coopCanCast(p,c-1),"actual visible physical trap owner");
                    if(mode.equals("gate")){
                        ReclaimTrapSmoke.cast(r,h,spell,c-1,false,0);
                        check(trap.active&&spell.quantity()==2&&spell.coopStoredFor(h)==null,"production input remains closed");
                    }else{
                        ReclaimTrapSmoke.cast(r,h,spell,c-1,true,2);
                        check(!trap.active&&spell.coopStoredFor(h)==trap.getClass()&&spell.coopStoredFor(p)==null,"actual private stored trap");
                        boolean revoked=mode.equals("revoked"),ally=mode.equals("safe")||mode.equals("ff")||mode.equals("fatal")||revoked
                                ||mode.equals("immune")||mode.equals("write-immune")||mode.equals("resist"),
                                fallback=mode.equals("downed"),self=mode.equals("self"),
                                resist=mode.equals("resist"),immune=mode.equals("immune")||mode.equals("write-immune");
                        if(ally||fallback)CoopFirstShopSmoke.moveFixture(r,p,c);
                        if(self)CoopFirstShopSmoke.moveFixture(r,h,c);
                        if(fallback){p.HP=1;p.damage(p.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
                            check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual downed target");}
                        boolean tie=mode.equals("tie"),occluded=mode.equals("occluded"),invisible=mode.equals("invisible"),
                                boss=mode.equals("boss-resist"),selfSelected=self||occluded||invisible;
                        Rat enemy=CoopWandAreaSmoke.rat(r,tie||occluded?c+2:ally||fallback||self||invisible||boss?c+w:c,100,100);
                        Actor.rebaseCoopActor(enemy,99);
                        if(invisible){Buff.prolong(enemy,Invisibility.class,50);check(enemy.invisible>0,"actual native invisibility");}
                        if(occluded){Level.set(c+1,Terrain.WALL);r.party.refreshVision();}
                        Char target=ally?p:selfSelected?h:enemy,other=ally||selfSelected?enemy:p;
                        if(boss){
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo goo=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo();
                            goo.HP=goo.HT=100;goo.pos=c;goo.state=goo.PASSIVE;r.floor.mobs.add(goo);Actor.add(goo);Actor.rebaseCoopActor(goo,99);
                            r.party.refreshVision();target=goo;check(goo.resist(trap.getClass())==.5f,"native Goo original grim resistance");
                        }
                        if(ally&&!mode.equals("safe"))ReclaimDartSmoke.ff(r,true,seat);
                        if(mode.equals("fatal")){p.HP=20;}
                        if(immune){Buff.prolong(p,MagicImmune.class,20);if(mode.equals("write-immune"))p.HP=p.HT;else p.HT=p.HP=100;}
                        if(resist){
                            RingOfElements ring=new RingOfElements();ring.level(2);ring.identify();
                            check(ring.collect(p.belongings.backpack),"physical native mitigation ring");equip(r,p,ring,CoopEquipment.RING);
                            p.HP=p.HT=100;
                        }
                        if(mode.equals("heap-block")){
                            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
                            Heap heap=r.floor.drop(potion,c);
                            check(!spell.coopCanCast(h,c),"unreviewed native ground callbacks reject before spell consumption");
                            ReclaimTrapSmoke.cast(r,h,spell,c,false,0);
                            check(spell.quantity()==2&&spell.coopStoredFor(h)==trap.getClass()&&heap.items.contains(potion)&&enemy.HP==100,"actual unsafe ground not consumed");
                            System.out.println("PASS native reclaim ray "+seat+" "+args[1]+" "+mode);return;
                        }
                        Heap heap=null;Item ration=null,weapon=null;
                        if(mode.equals("heap")||mode.equals("heap-chest")){
                            ration=new Food();weapon=new Shortsword();
                            heap=r.floor.drop(ration,c);r.floor.drop(weapon,c);
                            if(mode.equals("heap-chest"))heap.type=Heap.Type.CHEST;
                        }
                        if(mode.equals("write-stored")){ReclaimDartSmoke.save(r,args[3]);System.out.println("PASS native reclaim ray "+seat+" "+args[1]+" "+mode);return;}
                        int before=ReclaimDartSmoke.hp(target),untouched=ReclaimDartSmoke.hp(other);
                        long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
                        ReclaimTrapSmoke.cast(r,h,spell,c,true,1);
                        check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&h.buff(ReclaimTrap.ReclaimedTrap.class)==null,"only one real native spell consumed");
                        if(grim)check(ReclaimDartSmoke.hp(target)==before&&ReclaimDartSmoke.hp(other)==untouched,"no inline native VFX damage");
                        if(revoked)ReclaimDartSmoke.ff(r,false,seat);
                        if(mode.equals("owner-down")){
                            h.HP=1;h.damage(h.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
                            check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual committed native grim caster downed");
                        }
                        if(mode.equals("write-pending")||mode.equals("write-immune")){pending(r,h);ReclaimDartSmoke.save(r,args[3]);}
                        else{
                            resolve(r,h,grim);
                            boolean hit=!mode.equals("safe")&&!revoked&&!immune;
                            if(mode.equals("fatal"))check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&r.party.life(seat)==CoopParty.Life.ACTIVE&&enemy.HP==100,"actual fatal grim/magic becomes only target downed");
                            else if(boss){
                                check(target.isAlive()&&target.HP==50&&enemy.HP==100&&p.HP==100
                                        &&r.party.combatStats().run(seat).dealt-own==50&&r.party.combatStats().run(1-seat).dealt==mate,
                                        "actual native Goo grim resistance, real damage attribution and no unrelated damage");
                            }
                            else if(resist){
                                int loss=100-ReclaimDartSmoke.hp(p);float mult=p.resist(trap.getClass());
                                if(!RingOfElements.resists(trap.getClass()))mult*=RingOfElements.resist(p,trap.getClass(),true);
                                check(mult<1&&loss>0&&(grim?loss==Math.round(90*mult):loss>=Math.round(31*mult)&&loss<=Math.round(51*mult))
                                        &&enemy.HP==100,"actual native ring magic mitigation of both seats "+loss+" "+mult);
                            }else damage(r,seat,grim,target,other,before,untouched,own,mate,hit,false);
                            if(heap!=null){
                                check(r.floor.heaps.get(c)==heap&&heap.items.contains(weapon)
                                        &&(mode.equals("heap-chest")?heap.type==Heap.Type.HEAP&&heap.items.contains(ration):!heap.items.contains(ration)),
                                        "actual center heap explosion opens original chest or removes unprotected food, preserves equipable item");
                            }
                        }
                    }
                }
            }
            System.out.println("PASS native reclaim ray "+seat+" "+args[1]+" "+mode);
        }
    }

    public static final class ReclaimGeoSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno> INFERNO=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame> CURSED=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class;
        private static Trap trap(boolean inferno){return inferno?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.InfernalTrap()
                :new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap();}
        private static int prepare(CoopGeneratedRun r,int seat,boolean inferno){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=100;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            if(inferno){Level.set(c-w,Terrain.WALL);Level.set(c-w+1,Terrain.WALL);}
            else Level.set(c+4,Terrain.EMPTY); // open fiery two-step trajectory; dedicated wall fixture below
            return c;
        }
        private static ReclaimTrap store(CoopGeneratedRun r,Hero h,boolean inferno,int c,boolean gate){
            ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"physical owner spell");
            ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
            int loc=c-3-r.floor.width();Trap t=trap(inferno);Level.set(loc,Terrain.TRAP);r.floor.setTrap(t,loc).reveal();r.party.refreshVision();
            check(spell.coopCanCast(h,loc),"actual visible native trap");
            ReclaimTrapSmoke.cast(r,h,spell,loc,!gate,gate?0:2);
            check(t.active==gate&&spell.quantity()==2&&spell.coopStoredFor(h)==(gate?null:t.getClass()),"actual native owner storage or closed gate");
            return spell;
        }
        private static void ownerBoundary(CoopGeneratedRun r,Hero h){
            for(int i=0;r.driver.due()!=h||r.driver.recovery(r.party.slotOf(h))!=null;i++){
                check(i<1000,"actual native personal ready");
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
        }
        private static void save(CoopGeneratedRun r,String path,int c,int id)throws Exception{
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("geo_test_center",c);b.put("geo_test_actor",id);room.write(b);
            }
        }
        private static void geometry(CoopGeneratedRun r,int c,Hero owner){
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno b=INFERNO.cast(r.floor.blobs.get(INFERNO));
            check(b!=null&&b.volume==1080,"native original Infernal volume");
            int w=r.floor.width(),n=0;
            for(int i=0;i<r.floor.length();i++){
                boolean in=Math.abs(i%w-c%w)<=1&&Math.abs(i/w-c/w)<=1&&i!=c-w&&i!=c-w+1;
                int expected=in?(i==c?360:120):0;
                check(b.cur[i]==expected,"exact original 120 per reachable neighbor and blocked-volume compensation "+i+" "+b.cur[i]+"/"+expected);
                if(expected>0){n++;check(b.provenOwnerAt(i)==owner,"exact true Infernal source for all initial cells");}
            }
            check(n==7,"two original wall cells not seeded");
        }
        private static void burnEffects(CoopGeneratedRun r,int seat,int center,boolean natural,boolean burnPeer,boolean revoked,boolean loaded){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(center);
            check(enemy instanceof Rat,"actual native enemy");
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno b=INFERNO.cast(r.floor.blobs.get(INFERNO));
            if(!loaded){
                check(enemy.buff(Burning.class)==null&&p.buff(Burning.class)==null,"no synthetic pre-applied burning");
                ReclaimRimeSmoke.next(r,b);
            }
            Burning fire=enemy.buff(Burning.class),friendly=p.buff(Burning.class);
            check(fire!=null&&fire.responsibleChar(enemy)==(natural?null:h),"actual native delayed Burning has original source");
            check((friendly!=null)==burnPeer,"actual original friendly fire policy on delayed tick");
            if(friendly!=null)check(friendly.responsibleChar(p)==(natural?null:h),"actual peer status has true original caster");
            if(revoked){
                ReclaimDartSmoke.ff(r,false,seat);int hp=p.HP;
                ReclaimRimeSmoke.next(r,friendly);check(p.HP==hp&&p.buff(Burning.class)==null,"withdrawn consent ends original attributed burning");
            }
            int hp=enemy.HP;long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
            ReclaimDartSmoke.next(r,fire);
            int loss=hp-enemy.HP;
            check(loss>0&&r.party.combatStats().run(seat).dealt-own==(natural?0:loss)&&r.party.combatStats().run(1-seat).dealt==mate,
                    "actual subsequent damage only credited to original source; natural environment not player output "+loss);
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental fiery(CoopGeneratedRun r,int c){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental e=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
            e.HP=e.HT=100;e.pos=c;e.state=e.PASSIVE;r.floor.mobs.add(e);Actor.add(e);Actor.rebaseCoopActor(e,999);r.party.refreshVision();
            check(Char.hasProp(e,Char.Property.FIERY),"actual native fiery elemental");return e;
        }
        private static void flood(CoopGeneratedRun r,int c){
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS9)check(r.floor.water[c+k]&&r.floor.map[c+k]==Terrain.WATER,"all original radius-one cells become real water");
            check(!r.floor.water[c+4]&&!r.floor.water[c+3*r.floor.width()],"beyond native flood radius/walls not flooded");
            int outer=0,w=r.floor.width();
            for(int y=-2;y<=2;y++)for(int x=-2;x<=2;x++)if(Math.abs(x)==2||Math.abs(y)==2)if(r.floor.water[c+x+y*w])outer++;
            check(outer>0&&outer<16,"original stochastic radius-two flooding, not an invented full ring "+outer);
            for(Class<? extends Blob> type:java.util.Arrays.<Class<? extends Blob>>asList(Fire.class,CURSED)){
                Blob b=r.floor.blobs.get(type);if(b!=null)check(b.volume==0||b.cur!=null&&b.cur[c]==0&&b.cur[c+1]==0,"original normal/cursed flames extinguished on actual water cells");
            }
        }
        private static void floodActors(CoopGeneratedRun r,int seat,int c,Char e,boolean natural,boolean ff,boolean center,boolean downed,
                                        int before,long own,long mate,boolean wallImpact){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int w=r.floor.width();
            check(e.pos==c+3,"native fiery neighbor pushed exactly two cells to original trajectory");
            int loss=before-e.HP;
            check(wallImpact?loss>=6&&loss<=12&&e.buff(Paralysis.class)!=null:loss>=4&&loss<=8&&e.buff(Paralysis.class)==null,
                    "native 0.67-scaled outer fiery damage; original wall adds collision damage/paralysis only when present "+loss);
            check(r.party.combatStats().run(seat).dealt-own==(natural?0:loss)&&r.party.combatStats().run(1-seat).dealt==mate,
                    "actual water damage credits only true caster");
            check(p.buff(Burning.class)==null,"native beneficial fire extinguish regardless of FF");
            if(downed)check(p.pos==c+w&&r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual downed peer never displaced");
            else if(natural||ff){
                if(center)check(r.floor.distance(p.pos,c)==2,"native center chooses real random push direction");
                else check(p.pos==c+2*w&&p.buff(Paralysis.class)!=null&&p.HP<100,"native collision push, physical damage and paralysis");
            }else check(p.pos==(center?c:c+w)&&p.HP==100&&p.buff(Paralysis.class)==null,"protected teammate neither displaced nor collision damaged");
            check(h.pos==c-3&&r.party.life(seat)==CoopParty.Life.ACTIVE,"actual caster unaffected away from origin");
        }
        private static void tcp(int seat,boolean inferno)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] fixture=new int[5]; // target, owner, peer, enemy, enemy landing
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-geo-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        int c=prepare(r,seat,inferno);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        ReclaimTrap spell=store(r,h,inferno,c,false);ownerBoundary(r,h);
                        Char e=inferno?CoopWandAreaSmoke.rat(r,c,100,100):fiery(r,c+1);Actor.rebaseCoopActor(e,999);
                        fixture[0]=c;fixture[1]=h.id();fixture[2]=p.id();fixture[3]=e.id();fixture[4]=c+3;
                        r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"actual-reclaim-geography-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);
                    ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient one=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")
                            &&one.frame().getInt("dueSlot")==seat&&one.spell(one.frame())!=null
                            &&a.actor(a.frame(),fixture[3])!=null&&b.actor(b.frame(),fixture[3])!=null);
                    com.badlogic.gdx.utils.JsonValue row=one.spell(one.frame());
                    check(row.getInt("quantity")==2&&other.spell(other.frame())==null,"personal physical spell private");
                    long seq=one.client.submit(Kind.THROW_ITEM,row.getInt("handle"),fixture[0]);
                    ReclaimDartSmoke.await(a,b,()->one.ack(seq)&&one.launch(seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launched=one.launch(seq,fixture[1]);long rev=launched.getLong("revision");
                    check(one.spell(launched).getInt("quantity")==1,"exactly one actual wire spell consumed");
                    if(inferno){
                        check(!ReclaimRimeSmoke.status(one.actor(launched,fixture[3]),"Burning"),"cloud not inline synthetic buff");
                        com.badlogic.gdx.utils.JsonValue found=null;
                        for(int i=0;i<30&&found==null;i++){
                            ReclaimDartSmoke.await(a,b,()->ReclaimRimeSmoke.quietBoundary(a,b,fixture)||ReclaimRimeSmoke.status(one.actor(one.frame(),fixture[3]),"Burning"));
                            for(com.badlogic.gdx.utils.JsonValue frame:one.packets)
                                if("frame".equals(frame.getString("type"))&&frame.getLong("revision")>rev
                                        &&ReclaimRimeSmoke.status(one.actor(frame,fixture[3]),"Burning")){found=frame;break;}
                            if(found==null){
                                int due=one.frame().getInt("dueSlot");ReclaimDartSmoke.DartClient d=due==0?a:b;
                                long r0=one.frame().getLong("revision"),wait=d.client.submit(Kind.WAIT,-1,0);
                                ReclaimDartSmoke.await(a,b,()->d.ack(wait)&&one.frame().getLong("revision")>r0);
                            }
                        }
                        check(found!=null,"actual later native owned Inferno actor");
                        long hitRev=found.getLong("revision");ReclaimDartSmoke.await(a,b,()->other.revision(hitRev)!=null);
                        for(ReclaimDartSmoke.DartClient d:new ReclaimDartSmoke.DartClient[]{a,b})
                            check(ReclaimRimeSmoke.status(d.actor(d.revision(hitRev),fixture[3]),"Burning")
                                    &&!ReclaimRimeSmoke.status(d.actor(d.revision(hitRev),fixture[2]),"Burning"),"same actual revision, native burning and protected peer");
                    }else{
                        ReclaimDartSmoke.await(a,b,()->other.revision(rev)!=null);
                        for(ReclaimDartSmoke.DartClient d:new ReclaimDartSmoke.DartClient[]{a,b}){
                            com.badlogic.gdx.utils.JsonValue frame=d.revision(rev),e=d.actor(frame,fixture[3]);
                            check(e.getInt("cell")==fixture[4]&&e.getInt("hp")<=96&&e.getInt("hp")>=92
                                    &&d.actor(frame,fixture[2]).getInt("hp")==100,"actual same revision original water damage/knockback and protected peer");
                        }
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority",failure.get());
            check(!auth.isAlive(),"actual authority finished");
            System.out.println("PASS native reclaim geography TCP seat="+seat+" inferno="+inferno);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean inferno="inferno".equals(args[1]);String mode=args[2];
            if(mode.equals("tcp")){tcp(seat,inferno);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-geo-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle b=room.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=b.getInt("geo_test_center");
                    if(inferno){com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno cloud=INFERNO.cast(r.floor.blobs.get(INFERNO));
                        if(mode.equals("read-mixclear")){
                            check(cloud==null||cloud.volume==0,"actual full original Inferno cancellation safely restored as empty");
                            check(Actor.findChar(c).buff(Burning.class)==null,"no cancelled native burn after restart");
                            System.out.println("PASS native reclaim geo "+seat+" "+args[1]+" "+mode);return;
                        }
                        check(cloud.id()==b.getInt("geo_test_actor")&&Actor.findById(cloud.id())==cloud,"actual restored native cloud identity");
                        if(mode.equals("read-cloud"))geometry(r,c,h);
                        burnEffects(r,seat,c,false,false,false,mode.equals("read-burning"));
                    }else{
                        flood(r,c);Char e=Actor.findCharById(b.getInt("geo_test_actor"));
                        check(e instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental&&e.pos==c+3
                                &&e.HP<=96&&e.HP>=92&&p.pos==c+r.floor.width()&&h.pos==c-3,
                                "actual restored water, displacement and physical actor identities");
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=prepare(r,seat,inferno),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                boolean natural=mode.equals("natural"),gate=mode.equals("gate"),ff=mode.equals("ff")||mode.equals("revoked")||mode.equals("center"),
                        center=mode.equals("center"),downed=mode.equals("downed"),wallImpact=mode.equals("wall-impact"),fieryCenter=mode.equals("fiery-center");
                if(wallImpact)Level.set(c+4,Terrain.WALL);
                ReclaimTrap spell=natural?null:store(r,h,inferno,c,gate);
                if(gate){System.out.println("PASS native reclaim geo "+seat+" "+args[1]+" "+mode);return;}
                if(!natural)ownerBoundary(r,h);
                if(ff)ReclaimDartSmoke.ff(r,true,seat);
                if(center)CoopFirstShopSmoke.moveFixture(r,p,c);
                if(fieryCenter)CoopFirstShopSmoke.moveFixture(r,p,c+3*w+3);
                if(downed){p.HP=1;p.damage(p.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);}
                Char e=inferno?CoopWandAreaSmoke.rat(r,c,100,100):fiery(r,fieryCenter?c:c+1);
                Actor.rebaseCoopActor(e,999);
                Trap washed=null;
                if(mode.equals("washtrap")){
                    washed=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap();
                    Level.set(c-w,Terrain.TRAP);r.floor.setTrap(washed,c-w).reveal();r.party.refreshVision();
                }
                if(!inferno){
                    Blob fire=Blob.seed(c,4,Fire.class),cursed=Blob.seed(c+1,4,CURSED);
                    com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(fire);com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(cursed);
                    Actor.rebaseCoopActor(fire,999);Actor.rebaseCoopActor(cursed,999);
                    if(!downed){Burning fireBuff=Buff.affect(p,Burning.class);fireBuff.reignite(p);Actor.rebaseCoopActor(fireBuff,999);}
                    if(mode.equals("blocked")){
                        Trap block=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap();
                        Level.set(c+3,Terrain.TRAP);r.floor.setTrap(block,c+3).reveal();r.party.refreshVision();
                        check(!spell.coopCanCast(h,c),"actual unsafe possible displacement rejects before cost");
                        ReclaimTrapSmoke.cast(r,h,spell,c,false,0);
                        check(spell.quantity()==2&&spell.coopStoredFor(h)==trap(false).getClass()&&e.pos==c+1&&e.HP==100
                                &&block.active&&!r.floor.water[c]&&fire.cur[c]==4,"unsafe candidate leaves actual world, time, trap and spell intact");
                        System.out.println("PASS native reclaim geo "+seat+" "+args[1]+" "+mode);return;
                    }
                }
                long own=r.party.combatStats().run(seat).dealt,mate=r.party.combatStats().run(1-seat).dealt;
                if(natural){
                    Trap t=trap(inferno);Level.set(c,Terrain.TRAP);r.floor.setTrap(t,c).reveal();
                    CoopDM300Smoke.event(r,()->t.trigger());check(!t.active,"actual natural trap disarmed");
                }else{
                    check(spell.coopCanCast(h,c),"actual owner native legal complete candidate");
                    ReclaimTrapSmoke.cast(r,h,spell,c,true,1);
                    check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"actual original spell consumed once");
                }
                if(inferno){
                    geometry(r,c,natural?null:h);
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno cloud=INFERNO.cast(r.floor.blobs.get(INFERNO));
                    if(mode.equals("owner-down")){h.HP=1;h.damage(h.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);}
                    if(mode.equals("write-cloud"))save(r,args[3],c,cloud.id());
                    else if(mode.equals("spread")){
                        Level.set(c+2,Terrain.HIGH_GRASS);
                        ReclaimRimeSmoke.next(r,cloud);
                        Fire spread=(Fire)r.floor.blobs.get(Fire.class);
                        check(spread!=null&&spread.cur[c+2]==4&&spread.provenOwnerAt(c+2)==h,"actual original adjacent fire spread, native quantity and durable true caster");
                    }else if(mode.equals("write-mixclear")){
                        // Actual existing cloud, surrounded by native
                        // closed terrain so no diffusion escapes cancellation.
                        Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard> blizz=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.class;
                        for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++)if(Math.abs(dx)==2||Math.abs(dy)==2)Level.set(c+dx+dy*w,Terrain.WALL);
                        Blob blizzard=null;
                        for(int k:com.watabou.utils.PathFinder.NEIGHBOURS9)if(cloud.cur[c+k]>0)blizzard=Blob.seed(c+k,40,blizz);
                        com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(blizzard);Actor.rebaseCoopActor(blizzard,999);
                        Blob normal=Blob.seed(c,4,Fire.class),curse=Blob.seed(c,4,CURSED),cold=Blob.seed(c,4,Freezing.class);
                        for(Blob other:new Blob[]{normal,curse,cold}){com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(other);Actor.rebaseCoopActor(other,999);}
                        ReclaimRimeSmoke.next(r,cloud);
                        check(cloud.volume==0&&java.util.Arrays.stream(cloud.cur).sum()==0&&blizzard.volume==0,
                                "actual full original opposing cloud cancellation and correct native mass");
                        check(normal.cur[c]==0&&curse.cur[c]==0&&cold.cur[c]==0&&e.buff(Burning.class)==null,
                                "original simultaneous fire/cursed/freezing extinction and no fake burn");
                        save(r,args[3],c,cloud.id());
                    }else if(mode.equals("write-burning")){
                        ReclaimRimeSmoke.next(r,cloud);
                        check(e.buff(Burning.class)!=null&&e.buff(Burning.class).responsibleChar(e)==h,"actual native owned burning before saved state");
                        save(r,args[3],c,cloud.id());
                    }else burnEffects(r,seat,c,natural,natural||ff,mode.equals("revoked"),false);
                }else{
                    flood(r,c);
                    if(fieryCenter){
                        int loss=100-e.HP;boolean collided=e.buff(Paralysis.class)!=null;
                        check(r.floor.distance(c,e.pos)==2&&loss>=(collided?8:6)&&loss<=(collided?16:12),
                                "actual native full center fiery damage plus optional real collision, original random two-step push "+loss);
                        check(r.party.combatStats().run(seat).dealt-own==loss&&r.party.combatStats().run(1-seat).dealt==mate
                                &&p.pos==c+3*w+3&&p.HP==100,"actual center damage true owner and peer unchanged");
                    }else floodActors(r,seat,c,e,natural,ff,center,downed,100,own,mate,wallImpact);
                    if(washed!=null)check(r.floor.traps.get(c-w)==null&&r.floor.map[c-w]==Terrain.WATER,
                            "native guaranteed flood washes the actual map trap outside displacement paths");
                    if(mode.equals("write-flood"))save(r,args[3],c,e.id());
                }
            }
            System.out.println("PASS native reclaim geo "+seat+" "+args[1]+" "+mode);
        }
    }

    public static final class ReclaimFlockSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> SHEEP=
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep.class;
        private static final Class<AlarmTrap> ALARM=AlarmTrap.class;
        private static Trap trap(boolean flock){return flock?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap():new AlarmTrap();}
        private static int prepare(CoopGeneratedRun r,int seat,boolean flock){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=100;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,flock?c+2:c-3+w);
            if(flock){Level.set(c-w-1,Terrain.WALL);Level.set(c+2*w+1,Terrain.WALL);Level.set(c+2*w-2,Terrain.CHASM);}
            return c;
        }
        private static ReclaimTrap store(CoopGeneratedRun r,Hero h,int c,boolean flock,boolean gate){
            ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual private native spell");
            ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);Trap t=trap(flock);
            int loc=c-3-r.floor.width();Level.set(loc,Terrain.TRAP);r.floor.setTrap(t,loc).reveal();r.party.refreshVision();
            check(spell.coopCanCast(h,loc),"actual visible original trap");
            ReclaimTrapSmoke.cast(r,h,spell,loc,!gate,gate?0:2);
            check(t.active==gate&&spell.quantity()==2&&spell.coopStoredFor(h)==(gate?null:t.getClass()),"actual original disarm/private storage or closed gate");
            return spell;
        }
        private static int aiTarget(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob){
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();mob.storeInBundle(b);return b.getInt("target");
        }
        private static Rat sleeper(CoopGeneratedRun r,int loc){
            Rat rat=CoopWandAreaSmoke.rat(r,loc,100,100);rat.state=rat.SLEEPING;
            Buff.prolong(rat,Blindness.class,50);
            Actor.rebaseCoopActor(rat,999);return rat;
        }
        private static void alarmProof(Rat sleeper,int c){
            check(sleeper.state==sleeper.WANDERING&&aiTarget(sleeper)==c,"actual original Alarm wakes sleeping native mob and sets exact destination");
        }
        private static void moveToward(CoopGeneratedRun r,Rat rat,int c){
            alarmProof(rat,c);check(rat.buff(Blindness.class)!=null,"native sight modifier, not artificial movement");
            int old=rat.pos,dist=r.floor.distance(old,c);Actor.rebaseCoopActor(rat,0);
            ReclaimRimeSmoke.next(r,rat);
            check(rat.pos!=old&&r.floor.distance(rat.pos,c)<dist&&Actor.findChar(rat.pos)==rat,"actual native wandering actor walks toward call rather than teleport or synthetic flag");
        }
        private static java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> sheep(CoopGeneratedRun r){
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> list=new java.util.ArrayList<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m.getClass()==SHEEP)list.add(SHEEP.cast(m));
            return list;
        }
        private static void geometry(CoopGeneratedRun r,int c,Hero h,Hero p,Rat rat,boolean initial){
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> list=sheep(r);
            check(list.size()==19,"exact native radius-two flock: two walls, corner behind diagonal blocking wall, pit and two occupied cells excluded "+list.size());
            int w=r.floor.width();
            for(int y=-2;y<=2;y++)for(int x=-2;x<=2;x++){
                int cell=c+x+y*w;boolean expected=!(x==-1&&y==-1)&&!(x==-2&&y==-2)&&!(x==1&&y==2)&&!(x==-2&&y==2)&&cell!=p.pos&&cell!=rat.pos;
                Char actor=Actor.findChar(cell);
                check((actor instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep)==expected,"actual original sheep footprint "+x+","+y);
                if(expected){
                    com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();actor.storeInBundle(b);
                    check(actor.isAlive()&&actor.HP==1&&actor.alignment==Char.Alignment.NEUTRAL&&CoopParty.summonOwner(actor)==null
                            &&Actor.findById(actor.id())==actor&&b.getFloat("lifespan")==6f,
                            "native neutral sheep, exact lifespan parameter, no counterfeit owned minion "+cell);
                    if(initial)check(actor.cooldown()>=4f&&actor.cooldown()<8f,"original native randomized six-turn life, not fixed timeout");
                }
            }
            check(h.pos==c-3&&p.pos==c+2&&rat.pos==c&&h.HP==100&&p.HP==100&&rat.HP==100
                    &&rat.buff(Trap.HazardAssistTracker.class)!=null,"native occupied cells preserved, hazard assist retained");
        }
        private static void expire(CoopGeneratedRun r){
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> list=sheep(r);
            while(!list.isEmpty()){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep first=null;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep s:list)
                    if(first==null||s.cooldown()<first.cooldown())first=s;
                float deadline=Actor.absoluteTime()+first.cooldown();int cell=first.pos,id=first.id(),count=list.size();
                ReclaimRimeSmoke.next(r,first);
                check(Math.abs(Actor.absoluteTime()-deadline)<.001f&&Actor.findById(id)==null&&Actor.findChar(cell)==null,
                        "actual native Sheep.act removes actor at individual original deadline");
                list=sheep(r);check(list.size()==count-1,"exactly one native expired actor removed");
            }
        }
        private static void save(CoopGeneratedRun r,String path,int c,Rat rat)throws Exception{
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("flock_fixture_center",c);b.put("flock_fixture_rat",rat.id());
                java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> list=sheep(r);
                int[] ids=new int[list.size()],cells=new int[list.size()];float[] times=new float[list.size()];
                for(int i=0;i<list.size();i++){ids[i]=list.get(i).id();cells[i]=list.get(i).pos;times[i]=Actor.absoluteTime()+list.get(i).cooldown();}
                b.put("flock_fixture_ids",ids);b.put("flock_fixture_cells",cells);b.put("flock_fixture_times",times);room.write(b);
            }
        }
        private static int trapIcon(com.badlogic.gdx.utils.JsonValue frame,int cell){
            com.badlogic.gdx.utils.JsonValue traps=frame.get("traps");
            for(int i=0;i<traps.size;i+=2)if(traps.getInt(i)==cell)return traps.getInt(i+1);
            return -1;
        }
        private static java.util.Map<Integer,Float> visibleSheep(com.badlogic.gdx.utils.JsonValue frame){
            java.util.Map<Integer,Float> out=new java.util.HashMap<>();
            if(frame!=null){
                String visible=frame.getString("teamFov");
                check(frame.getString("renderFov").equals(visible),"normal rendering exactly shares the team visibility mask");
                for(com.badlogic.gdx.utils.JsonValue e:frame.get("entities"))if("Sheep".equals(e.getString("type"))){
                    check("NEUTRAL".equals(e.getString("alignment"))&&!e.getBoolean("hostile")&&e.getInt("summonOwnerSlot")==-1
                            &&visible.charAt(e.getInt("cell"))=='1',"actual existing team-visible wire snapshot, neutral native sheep");
                    out.put(e.getInt("id"),e.getFloat("nextTime"));
                }
            }return out;
        }
        private static void tcp(int seat,boolean flock)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] fixture=new int[4];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-flock-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        int c=prepare(r,seat,flock),w=r.floor.width();
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        ReclaimTrap spell=store(r,h,c,flock,false);ReclaimGeoSmoke.ownerBoundary(r,h);
                        Rat rat=sleeper(r,flock?c:c+2*w+2);
                        if(flock){
                            int cell=c-w+1;Trap alarm=new AlarmTrap();Level.set(cell,Terrain.SECRET_TRAP);r.floor.setTrap(alarm,cell).hide();
                            check(!alarm.visible,"actual hidden pressure fixture");
                            fixture[3]=cell;
                        }
                        fixture[0]=c;fixture[1]=h.id();fixture[2]=p.id();
                        r.party.refreshVision();ready.countDown();server.serve(r);
                        if(flock){
                            check(sheep(r).isEmpty()&&r.floor.traps.get(fixture[3])!=null&&!r.floor.traps.get(fixture[3]).active,
                                    "actual native pressure triggered and all sheep expired on authority");
                            alarmProof(rat,fixture[3]);
                        }else alarmProof(rat,c);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"actual-reclaim-flock-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);
                    ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient one=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")
                            &&one.frame().getInt("dueSlot")==seat&&one.spell(one.frame())!=null);
                    com.badlogic.gdx.utils.JsonValue row=one.spell(one.frame());
                    check(row.getInt("quantity")==2&&other.spell(other.frame())==null,"physical owner spell private");
                    if(flock)check(trapIcon(a.frame(),fixture[3])==-1&&trapIcon(b.frame(),fixture[3])==-1,"actual hidden pressure trap identity absent on both sockets");
                    long seq=one.client.submit(Kind.THROW_ITEM,row.getInt("handle"),fixture[0]);
                    ReclaimDartSmoke.await(a,b,()->one.ack(seq)&&one.launch(seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launch=one.launch(seq,fixture[1]);long rev=launch.getLong("revision");
                    check(one.spell(launch).getInt("quantity")==1,"actual native wire cast consumes exact one spell");
                    ReclaimDartSmoke.await(a,b,()->other.revision(rev)!=null);
                    if(flock){
                        int shown=0;
                        for(ReclaimDartSmoke.DartClient d:new ReclaimDartSmoke.DartClient[]{a,b}){
                            com.badlogic.gdx.utils.JsonValue frame=d.revision(rev);boolean visible=frame.getString("renderFov").charAt(fixture[3])=='1';
                            check(trapIcon(frame,fixture[3])==(visible?Trap.DOTS*16+Trap.BLACK:-1),
                                    "actual pressure revealed/disarmed icon only in rendered native FOV");
                            if(visible)shown++;
                        }
                        check(shown>0,"actual hidden pressure plate visible to at least one real client after trigger");
                        java.util.Map<Integer,Float> left=visibleSheep(a.revision(rev)),right=visibleSheep(b.revision(rev));
                        check(!left.isEmpty()&&!right.isEmpty(),"actual native sheep visible separately on both sockets");
                        java.util.Map<Integer,Float> union=new java.util.HashMap<>(left);
                        for(java.util.Map.Entry<Integer,Float> e:right.entrySet()){
                            if(union.containsKey(e.getKey()))check(Math.abs(union.get(e.getKey())-e.getValue())<.001f,"actual joint sheep deadline synchronized");
                            union.put(e.getKey(),e.getValue());
                        }
                        check(union.size()<=19&&union.size()>=10,"actual team FOV sees native flock without exposing a unit hidden from both");
                        float last=launch.getFloat("time")+8;for(float d:union.values())last=Math.max(d,last);
                        final float lastDeadline=last;
                        for(int i=0;i<60;i++){
                            ReclaimDartSmoke.await(a,b,()->ReclaimRimeSmoke.quietBoundary(a,b,fixture)
                                    ||visibleSheep(a.frame()).isEmpty()&&visibleSheep(b.frame()).isEmpty()&&one.frame().getFloat("time")>=lastDeadline);
                            if(visibleSheep(a.frame()).isEmpty()&&visibleSheep(b.frame()).isEmpty()&&one.frame().getFloat("time")>=lastDeadline)break;
                            int due=one.frame().getInt("dueSlot");ReclaimDartSmoke.DartClient d=due==0?a:b;
                            long r0=one.frame().getLong("revision"),wait=d.client.submit(Kind.WAIT,-1,0);
                            ReclaimDartSmoke.await(a,b,()->d.ack(wait)&&one.frame().getLong("revision")>r0);
                        }
                        check(visibleSheep(a.frame()).isEmpty()&&visibleSheep(b.frame()).isEmpty(),"actual native lifetime completed, no ghost sheep on either socket");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());
            check(!auth.isAlive(),"actual authority finished");
            System.out.println("PASS native reclaim flock TCP seat="+seat+" flock="+flock);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean flock="flock".equals(args[1]);String mode=args[2];
            if(mode.equals("tcp")){tcp(seat,flock);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-flock-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle b=room.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        int c=b.getInt("flock_fixture_center");Rat rat=(Rat)Actor.findCharById(b.getInt("flock_fixture_rat"));
                        if(flock){
                            geometry(r,c,r.party.heroes()[seat],r.party.heroes()[1-seat],rat,false);
                            int[] ids=b.getIntArray("flock_fixture_ids"),cells=b.getIntArray("flock_fixture_cells");float[] times=b.getFloatArray("flock_fixture_times");
                            for(int i=0;i<ids.length;i++){
                                Char sh=Actor.findCharById(ids[i]);check(sh instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep&&sh.pos==cells[i]
                                        &&Math.abs(Actor.absoluteTime()+sh.cooldown()-times[i])<.001f,"actual native same sheep IDs/cells and remaining exact original deadline from fresh JVM");
                            }
                            expire(r);
                        }else moveToward(r,rat,c);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=prepare(r,seat,flock),w=r.floor.width();
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];boolean natural=mode.equals("natural"),gate=mode.equals("gate");
                ReclaimTrap spell=natural?null:store(r,h,c,flock,gate);
                if(gate){System.out.println("PASS native reclaim flock "+seat+" "+args[1]+" "+mode);return;}
                if(!natural)ReclaimGeoSmoke.ownerBoundary(r,h);
                Rat rat=sleeper(r,flock?c:c+2*w+2);
                Rat hunting=null,fleeing=null;
                if(!flock){
                    hunting=CoopWandAreaSmoke.rat(r,c-2*w+2,100,100);hunting.state=hunting.HUNTING;Actor.rebaseCoopActor(hunting,999);
                    fleeing=CoopWandAreaSmoke.rat(r,c+2*w-1,100,100);fleeing.state=fleeing.FLEEING;Actor.rebaseCoopActor(fleeing,999);
                }
                Trap pressure=null;
                int alarmBefore=com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary.encounterCount(ALARM),plateCell=c-w+1;
                if(flock&&(mode.equals("pressure")||natural||mode.equals("blocked"))){
                    pressure=mode.equals("blocked")?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap():new AlarmTrap();
                    Level.set(plateCell,Terrain.SECRET_TRAP);r.floor.setTrap(pressure,plateCell).hide();
                    if(mode.equals("blocked")){
                        r.party.refreshVision();check(!spell.coopCanCast(h,c),"unaudited actual pressure rejects the entire native flock");
                        ReclaimTrapSmoke.cast(r,h,spell,c,false,0);
                        check(spell.quantity()==2&&spell.coopStoredFor(h)==trap(true).getClass()&&pressure.active&&sheep(r).isEmpty(),
                                "no resources, original trap or truncated spawn consumed");
                        System.out.println("PASS native reclaim flock "+seat+" "+args[1]+" "+mode);return;
                    }
                    check(!pressure.visible&&pressure.active,"actual hidden original Alarm pressure plate");
                }
                if(natural){Trap t=trap(flock);Level.set(c,Terrain.TRAP);r.floor.setTrap(t,c).reveal();CoopDM300Smoke.event(r,()->t.trigger());check(!t.active,"actual natural trap triggered");}
                else{
                    r.party.refreshVision();check(spell.coopCanCast(h,c),"actual complete original valid placement");
                    ReclaimTrapSmoke.cast(r,h,spell,c,true,1);check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"exact one consumed");
                }
                if(flock){
                    geometry(r,c,h,p,rat,true);
                    if(pressure!=null){
                        check(!pressure.active&&pressure.visible&&r.floor.map[plateCell]==Terrain.INACTIVE_TRAP
                                &&Actor.findChar(plateCell) instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep
                                &&com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary.encounterCount(ALARM)==alarmBefore+1,
                                "actual original hidden pressure callback fired exactly once after sheep registered");
                        alarmProof(rat,plateCell);
                    }
                    if(mode.equals("write"))save(r,args[3],c,rat);
                    else expire(r);
                    check(h.HP==100&&p.HP==100&&r.party.combatStats().run(seat).dealt==0&&r.party.combatStats().run(1-seat).dealt==0,
                            "neutral original sheep never duplicate damage, reward or personal minion");
                }else{
                    alarmProof(rat,c);
                    check(hunting.state==hunting.HUNTING&&aiTarget(hunting)==c&&fleeing.state==fleeing.FLEEING&&aiTarget(fleeing)==c,
                            "original Alarm updates all actual mob targets but preserves hunting/fleeing state");
                    if(mode.equals("write"))save(r,args[3],c,rat);
                    else moveToward(r,rat,c);
                    check(h.HP==100&&p.HP==100,"actual alarm no direct damage");
                }
            }
            System.out.println("PASS native reclaim flock "+seat+" "+args[1]+" "+mode);
        }
    }

    public static final class ReclaimCurseSmoke {
        private static final class Gear {
            final Weapon weapon;final Armor armor;final RingOfHaste ring;
            final com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff;
            Gear(Hero h,boolean useStaff){
                // Controlled clean physical equipment, not a synthetic curse.
                weapon=useStaff?new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff(new WandOfMagicMissile()):new Shortsword();
                staff=useStaff?(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)weapon:null;
                armor=new ClothArmor();ring=new RingOfHaste();
                for(Item item:new Item[]{weapon,armor,ring}){item.identify(false);item.cursed=false;item.cursedKnown=true;}
                h.belongings.weapon=weapon;h.belongings.armor=armor;h.belongings.ring=ring;
                weapon.activate(h);ring.activate(h);
            }
            Gear(Hero h){weapon=(Weapon)h.belongings.weapon();armor=h.belongings.armor();ring=(RingOfHaste)h.belongings.ring();
                staff=weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff?
                        (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)weapon:null;}
            int cursed(){return (weapon.cursed?1:0)+(armor.cursed?1:0)+(ring.cursed?1:0);}
            void ownership(CoopGeneratedRun r,Hero h){for(Item item:new Item[]{weapon,armor,ring})
                check(r.party.ownerOf(item)==h&&item.isEquipped(h)&&item.cursedKnown,"same independently owned physical known equipment");}
        }
        private static final class Ground {
            final Weapon weapon;final Armor armor;final RingOfAccuracy ring;
            final com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone missile;
            final SmallRation food;final Heap heap;
            Ground(CoopGeneratedRun r,int cell,boolean chest){
                weapon=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger();
                armor=new LeatherArmor();ring=new RingOfAccuracy();
                missile=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone();missile.quantity(2);
                food=new SmallRation();
                Heap latest=null;
                for(Item item:new Item[]{missile,food,weapon,armor,ring}){
                    item.identify(false);item.cursed=false;item.cursedKnown=true;
                    latest=r.floor.drop(item,cell);
                }
                heap=latest;check(heap!=null&&heap.pos==cell&&heap.items.size()==5,"actual distinct shared heap");
                if(chest)heap.type=Heap.Type.CHEST;
            }
            Ground(Heap h){
                heap=h;Weapon w=null;Armor a=null;RingOfAccuracy r=null;
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone m=null;SmallRation f=null;
                for(Item item:h.items){
                    if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone)m=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone)item;
                    else if(item instanceof Weapon)w=(Weapon)item;
                    else if(item instanceof Armor)a=(Armor)item;
                    else if(item instanceof RingOfAccuracy)r=(RingOfAccuracy)item;
                    else if(item instanceof SmallRation)f=(SmallRation)item;
                }
                weapon=w;armor=a;ring=r;missile=m;food=f;
            }
            void prove(CoopGeneratedRun r,boolean random,boolean forced,int wi,int ai){
                check(heap.items.size()==5&&heap.items.contains(weapon)&&heap.items.contains(armor)&&heap.items.contains(ring)
                        &&heap.items.contains(missile)&&heap.items.contains(food)
                        &&weapon.cursed&&weapon.cursedKnown&&weapon.enchantment!=null
                        &&armor.cursed&&armor.cursedKnown&&armor.glyph!=null&&ring.cursed&&ring.cursedKnown
                        &&!missile.cursed&&missile.quantity()==2&&missile.enchantment==null&&!food.cursed,
                        "all original upgradable shared items cursed, projectile and food untouched, no duplication");
                for(Item item:heap.items)check(r.party.ownerOf(item)==null,"shared heap never silently transferred to caster or target");
                check(inPool(weapon.enchantment.getClass(),true,random)&&inPool(armor.glyph.getClass(),false,random),
                        "full original ground curse quality pool");
                if(forced){
                    check(weapon.enchantment.getClass()==pool(true,random)[wi]
                            &&armor.glyph.getClass()==pool(false,random)[ai],
                            "actual shared ground chooses caster or natural wearer native random-mode quality");
                }
            }
        }
        private static Class<?>[] pool(boolean weapon,boolean random){
            return weapon?Weapon.Enchantment.qualityPool(random,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,3):Armor.Glyph.qualityPool(random,com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,3);
        }
        private static boolean inPool(Class<?> type,boolean weapon,boolean random){
            return java.util.Arrays.asList(pool(weapon,random)).contains(type);
        }
        private static int differing(boolean weapon){
            Class<?>[] a=pool(weapon,false),b=pool(weapon,true);
            check(a.length==b.length,"native full quality sizes");
            for(int i=0;i<a.length;i++)if(a[i]!=b[i])return i;
            throw new AssertionError("actual random-mode quality differs");
        }
        private static final class Roll extends java.util.Random {
            final int wi=differing(true),ai=differing(false);int weapons,armors;
            Roll(){super(881L);}
            @Override public int nextInt(int bound){
                for(StackTraceElement e:Thread.currentThread().getStackTrace()){
                    if(e.getMethodName().equals("randomClass")&&e.getClassName().endsWith("Weapon$Enchantment")){
                        check(bound==pool(true,false).length,"complete original weapon curse quality pool");weapons++;return wi;
                    }
                    if(e.getMethodName().equals("randomClass")&&e.getClassName().endsWith("Armor$Glyph")){
                        check(bound==pool(false,false).length,"complete original armor curse quality pool");armors++;return ai;
                    }
                }
                return super.nextInt(bound);
            }
        }
        private static Trap trap(boolean malice){return malice?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.MaliceTrap():new com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap();}
        private static int reason(Hero h){Reason r=h.buff(Reason.class);check(r!=null&&h.heroClass==HeroClass.FRIAR,"actual admitted native Friar Reason");return r.reason;}
        private static CoopGeneratedRun room(){return CoopGeneratedRun.start(123456789L,HeroClass.FRIAR,HeroClass.FRIAR);}
        private static int prepare(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=100;
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c);
            for(Hero hero:r.party.heroes()){
                // Keep unrelated periodic sanity actor out of the controlled
                // interval; actual Trap/EquipableItem callbacks still run.
                reason(hero);hero.buff(Reason.class).reason=100;Actor.rebaseCoopActor(hero.buff(Reason.class),999f);
            }
            r.party.refreshVision();return c;
        }
        private static ReclaimTrap store(CoopGeneratedRun r,Hero h,boolean malice,int c,boolean gate){
            ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual physical owner ReclaimTrap");
            ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
            int loc=c-3-r.floor.width();Trap t=trap(malice);Level.set(loc,Terrain.TRAP);r.floor.setTrap(t,loc).reveal();r.party.refreshVision();
            check(spell.coopCanCast(h,loc),"native candidate type available in audited adapter");
            ReclaimTrapSmoke.cast(r,h,spell,loc,!gate,gate?0:2);
            check(t.active==gate&&spell.quantity()==2&&spell.coopStoredFor(h)==(gate?null:t.getClass()),"actual native stored trap or unchanged production route gate");
            return spell;
        }
        private static void verify(Gear g,boolean malice,String mode,boolean affects){
            if(!affects){check(g.cursed()==0&&g.weapon.enchantment==null&&g.armor.glyph==null,"blocked or flying ordinary curse leaves actual private equipment intact");return;}
            if(malice){check(g.cursed()==3&&g.weapon.enchantment!=null&&g.armor.glyph!=null,"actual Malice curses all physical equipped gear");return;}
            check(g.cursed()==1&&!g.ring.cursed,"actual CursingTrap selects exactly one original weapon/armor, no ring");
            if(mode.equals("priority"))check(g.weapon.cursed&&g.weapon.enchantment!=null&&!g.armor.cursed&&g.armor.glyph instanceof Obfuscation,"uninscribed original weapon priority over already-inscribed armor");
            if(mode.equals("fallback"))check(g.weapon.enchantment instanceof Blazing&&g.armor.glyph instanceof Obfuscation,"original fallback preserves pre-existing glyph/enchantment");
            if(mode.equals("staff"))check(g.staff!=null&&!g.staff.cursed&&g.armor.cursed,"original MagesStaff excluded from CursingTrap selection");
        }
        private static void release(CoopGeneratedRun r,int seat,boolean malice,String mode,int center,ReclaimTrap spell)throws Exception{
            boolean natural=mode.startsWith("natural"),downed=mode.contains("downed"),flying=mode.contains("flight"),
                    self=mode.equals("self"),empty=mode.equals("natural-empty"),ff=!natural&&!mode.equals("safe")&&!self;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat],target=self?h:p;
            int cell=self?h.pos:center;
            Gear own=new Gear(h,false),mate=new Gear(p,mode.equals("staff")),gear=self?own:mate,untouched=self?mate:own;
            if(mode.equals("priority")||mode.equals("fallback"))gear.armor.inscribe(new Obfuscation());
            if(mode.equals("fallback"))gear.weapon.enchant(new Blazing());
            boolean randomTarget=mode.equals("random-target")||mode.equals("natural-random-target"),randomCaster=mode.equals("random-caster");
            if(randomTarget)target.randomMode=true;
            if(randomCaster)h.randomMode=true;
            if(empty)CoopFirstShopSmoke.moveFixture(r,p,center+r.floor.width());
            if(!natural)ReclaimGeoSmoke.ownerBoundary(r,h);
            if(ff)ReclaimDartSmoke.ff(r,true,seat);
            if(mode.equals("revoked")){ReclaimDartSmoke.ff(r,false,1-seat);ff=false;}
            if(downed){target.HP=1;target.damage(target.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.incapacitated(target),"actual party downed");}
            if(flying){Buff.affect(target,Levitation.class,50f);check(target.flying,"actual native Levitation");}
            Ground ground=new Ground(r,cell,mode.equals("heap-chest"));
            int initial=reason(target),otherReason=reason(self?p:h);
            boolean affected=!empty&&!downed&&(natural||ff||self)&&(malice||!flying);
            boolean groundRandom=natural?!empty&&target.randomMode:h.randomMode;
            boolean force=randomTarget||randomCaster;Roll rng=force?new Roll():null;
            r.party.refreshVision();if(force)com.watabou.utils.Random.pushGenerator(rng);
            try{
                if(natural){
                    Trap t=trap(malice);Level.set(cell,Terrain.TRAP);r.floor.setTrap(t,cell).reveal();r.party.refreshVision();
                    CoopDM300Smoke.event(r,()->t.trigger());
                    check(!t.active&&r.floor.map[cell]==Terrain.INACTIVE_TRAP,"actual original natural trap activation and disarm");
                }else{
                    check(spell.coopCanCast(h,cell),"actual candidate legal native throw");
                    ReclaimTrapSmoke.cast(r,h,spell,cell,true,1);
                    check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&h.buff(ReclaimTrap.ReclaimedTrap.class)==null
                            &&p.buff(ReclaimTrap.ReclaimedTrap.class)==null,"original personal stored trap consumed once");
                }
            }finally{if(force)com.watabou.utils.Random.popGenerator();}
            own.ownership(r,h);mate.ownership(r,p);verify(gear,malice,mode,affected);
            check(untouched.cursed()==0&&untouched.weapon.enchantment==null&&untouched.armor.glyph==null,
                    "other actual seat's physical equipment untouched");
            int cost=(natural&&!empty&&!downed?10:0)+(affected?10:0);
            check(reason(target)==initial-cost&&reason(self?p:h)==otherReason,"actual native trap and equipment Reason owner costs "+initial+" -> "+reason(target)+" expected -"+cost);
            ground.prove(r,groundRandom,force,force?rng.wi:0,force?rng.ai:0);
            if(affected&&force){
                boolean memberRandom=target.randomMode;
                if(gear.weapon.cursed)check(gear.weapon.enchantment.getClass()==pool(true,memberRandom)[rng.wi],"actual wearer original weapon quality random-mode");
                if(gear.armor.cursed)check(gear.armor.glyph.getClass()==pool(false,memberRandom)[rng.ai],"actual wearer original armor quality random-mode");
                check(rng.weapons+rng.armors==(malice?4:3),"exact original eligible ground and wearer curse draws");
            }
        }
        private static void record(CoopGeneratedRun r,String path,int c,boolean malice,int seat,boolean alreadyCursed)throws Exception{
            com.watabou.utils.Bundle b=r.checkpoint(),proof=new com.watabou.utils.Bundle();
            proof.put("cell",c);proof.put("already",alreadyCursed);proof.put("reason0",reason(r.party.heroes()[0]));proof.put("reason1",reason(r.party.heroes()[1]));
            if(alreadyCursed){
                Hero peer=r.party.heroes()[1-seat];Gear g=new Gear(peer);proof.put("weapon",g.weapon.cursed);proof.put("armor",g.armor.cursed);proof.put("ring",g.ring.cursed);
                if(g.weapon.enchantment!=null)proof.put("ench",g.weapon.enchantment.getClass().getName());
                if(g.armor.glyph!=null)proof.put("glyph",g.armor.glyph.getClass().getName());
                Ground heap=new Ground(r.floor.heaps.get(c));proof.put("groundEnch",heap.weapon.enchantment.getClass().getName());proof.put("groundGlyph",heap.armor.glyph.getClass().getName());
            }
            b.put("curse_test_proof",proof);try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){room.write(b);}
        }
        private static void restore(int seat,boolean malice,String mode,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle saved=store.read(),proof=saved.getBundle("curse_test_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=proof.getInt("cell");
                    check(reason(r.party.heroes()[0])==proof.getInt("reason0")&&reason(r.party.heroes()[1])==proof.getInt("reason1"),"fresh JVM actual separate native Reason balances");
                    ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                    check(spell!=null&&r.party.ownerOf(spell)==h&&p.belongings.getItem(ReclaimTrap.class)==null,"fresh JVM original physical spell ownership");
                    if(!proof.getBoolean("already")){
                        check(spell.quantity()==2&&spell.coopStoredFor(h)==trap(malice).getClass(),"fresh JVM actual stored native curse trap");
                        release(r,seat,malice,"ff",c,spell);
                    }else{
                        check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"fresh JVM consumed spell stays consumed");
                        Gear g=new Gear(p),other=new Gear(h);g.ownership(r,p);other.ownership(r,h);
                        check(g.weapon.cursed==proof.getBoolean("weapon")&&g.armor.cursed==proof.getBoolean("armor")&&g.ring.cursed==proof.getBoolean("ring")
                                &&other.cursed()==0,"fresh JVM exact physical equipped curse distribution and unaffected other seat");
                        if(g.weapon.enchantment!=null)check(g.weapon.enchantment.getClass().getName().equals(proof.getString("ench")),"native exact saved weapon enchant");
                        if(g.armor.glyph!=null)check(g.armor.glyph.getClass().getName().equals(proof.getString("glyph")),"native exact saved armor glyph");
                        Ground ground=new Ground(r.floor.heaps.get(c));ground.prove(r,false,false,0,0);
                        check(ground.weapon.enchantment.getClass().getName().equals(proof.getString("groundEnch"))
                                &&ground.armor.glyph.getClass().getName().equals(proof.getString("groundGlyph")),"native ground curse persistence");
                        Item picked=com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemAccess.selectedGroundItem(ground.heap);
                        check(picked!=null&&picked.cursed,"actual shared top cursed item");
                        r.party.refreshVision();int id=CoopItemTransferSmoke.ground(r,c);
                        act(r,p,Kind.PICKUP_ITEM,id,0,true);
                        check(p.belongings.contains(picked)&&r.party.ownerOf(picked)==p
                                &&!ground.heap.items.contains(picked)&&picked.cursed,"actual original shared item acquired once by real peer");
                    }
                }
            }
        }
        private static int curses(com.badlogic.gdx.utils.JsonValue f){
            int n=0;
            for(com.badlogic.gdx.utils.JsonValue i:f.get("inventory"))
                if(i.getBoolean("equipped")&&(i.getString("knownType","").equals("Shortsword")
                        ||i.getString("knownType","").equals("ClothArmor")||i.getString("knownType","").equals("RingOfHaste"))&&i.getBoolean("cursed")){
                    check(!i.getBoolean("unequipAllowed"),"actual private cursed gear cannot unequip");
                    n++;
                }
            return n;
        }
        private static com.badlogic.gdx.utils.JsonValue heapAt(com.badlogic.gdx.utils.JsonValue frame,int cell){
            for(com.badlogic.gdx.utils.JsonValue h:frame.get("heaps"))if(h.getInt("cell")==cell)return h;
            return null;
        }
        private static void solo(boolean malice){
            // The original no-party branch, headless but using the native
            // single-player trap and current hero, never a synthetic curse.
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.FRIAR;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed=123456789L;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.daily=com.shatteredpixel.shatteredpixeldungeon.Dungeon.dailyReplay=false;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.customSeedText="";
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.init();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=1;
            Level level=com.shatteredpixel.shatteredpixeldungeon.Dungeon.newLevel();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.installCoopInitialLevel(level);
            Hero h=com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
            try{
                check(CoopParty.active()==null&&Actor.findChar(h.pos)==h,"actual legacy single-player hero only");
                Gear g=new Gear(h,false);int initial=reason(h),cell=h.pos;
                Weapon dropped=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger();dropped.identify(false);dropped.cursed=false;
                Heap heap=level.drop(dropped,cell);check(heap.items.contains(dropped),"native single-player dropped equipment");
                // Headless graphical branch not visible in this fixture.
                Trap trap=trap(malice);Level.set(cell,Terrain.TRAP);level.setTrap(trap,cell).reveal();level.heroFOV[cell]=false;
                trap.trigger();
                check(!trap.active&&g.cursed()==(malice?3:1)&&dropped.cursed&&dropped.enchantment!=null&&heap.items.contains(dropped)
                        &&reason(h)==initial-(malice?10:20),"legacy single-player physical curse/ground/Reason retained (native Malice sprite callback not present headless)");
            }finally{Actor.clear();com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero=null;com.shatteredpixel.shatteredpixeldungeon.Dungeon.level=null;}
        }
        private static void war(boolean malice,int seat){
            // Real generated native War arena/host/controller. Only the test
            // mode chooses which boss; no marker/lease/phase is forged.
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.FRIAR;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed=123456789L;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.daily=com.shatteredpixel.shatteredpixeldungeon.Dungeon.dailyReplay=false;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.customSeedText="";
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.init();com.watabou.utils.Random.initCoopBase();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=1;
            int d=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(d>0,"actual War Knight native generated floor selection");com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=d;
            Hero companion=new Hero();companion.enableIndependentQuickSlots();companion.live();
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(companion,HeroClass.FRIAR);HeroClass.FRIAR.initHero(companion);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)com.shatteredpixel.shatteredpixeldungeon.Dungeon.newLevel();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.installCoopInitialLevel(tower);
            Hero primary=com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;int spawn=-1;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){int cell=primary.pos+offset;
                if(tower.insideMap(cell)&&tower.passable[cell]&&!tower.pit[cell]&&tower.traps.get(cell)==null&&Actor.findChar(cell)==null){spawn=cell;break;}}
            check(spawn>=0,"real original companion entrance cell");companion.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,primary,companion,spawn)){
                int arena=-1;
                for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"native generated war arena");primary.pos=arena;tower.occupyCell(primary);
                Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b=
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(b!=null&&b.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(p)==b,
                        "actual native both-seat War protection");
                Gear gear=new Gear(h,false),peer=new Gear(p,false);int a=reason(h),other=reason(p),c=h.pos;
                Weapon ground=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger();ground.identify(false);ground.cursed=false;
                Heap heap=tower.drop(ground,c);check(heap.pos==c&&heap.items.contains(ground),"real shared ground item at protected commander cell");
                Trap t=trap(malice);Level.set(c,Terrain.TRAP);tower.setTrap(t,c).reveal();
                t.trigger();check(!t.active&&ground.cursed&&ground.enchantment!=null&&heap.items.contains(ground),"actual natural trap disarms and still curses shared gear under commander protection");
                check(gear.cursed()==0&&peer.cursed()==0&&reason(h)==a&&reason(p)==other,
                        "actual protected native equipment and both native Reason balances unchanged");
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap.curse(h);
                check(gear.cursed()==0&&reason(h)==a,"native direct cursed-wand equipment callback also respects real War lease");
            }finally{Actor.clear();com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero=null;com.shatteredpixel.shatteredpixeldungeon.Dungeon.level=null;}
        }
        private static void tcp(int seat,boolean malice,boolean ff)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-curse-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=room()){
                        int c=prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        ReclaimTrap spell=store(r,h,malice,c,false);ReclaimGeoSmoke.ownerBoundary(r,h);
                        new Gear(h,false);new Gear(p,false);new Ground(r,c,false);
                        fixture[0]=c;fixture[1]=h.id();fixture[2]=p.id();
                        r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"actual-cursing-trap-authority");authority.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native curse trap authority ready "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);
                    ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient owner=seat==0?a:b,peer=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")
                            &&owner.frame().getInt("dueSlot")==seat&&owner.spell(owner.frame())!=null&&heapAt(owner.frame(),fixture[0])!=null&&heapAt(peer.frame(),fixture[0])!=null);
                    check(owner.spell(owner.frame()).getInt("quantity")==2&&peer.spell(peer.frame())==null&&curses(owner.frame())==0&&curses(peer.frame())==0,
                            "actual independent private inventory before native trap");
                    if(ff){
                        long vote=owner.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        ReclaimDartSmoke.await(a,b,()->owner.ack(vote)&&!owner.frame().getBoolean("friendlyFire"));
                        long consent=peer.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        ReclaimDartSmoke.await(a,b,()->peer.ack(consent)&&owner.frame().getBoolean("friendlyFire")&&peer.frame().getBoolean("friendlyFire"));
                    }
                    long action=owner.client.submit(Kind.THROW_ITEM,owner.spell(owner.frame()).getInt("handle"),fixture[0]);
                    ReclaimDartSmoke.await(a,b,()->owner.ack(action)&&owner.launch(action,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue first=owner.launch(action,fixture[1]);long rev=first.getLong("revision");
                    ReclaimDartSmoke.await(a,b,()->peer.revision(rev)!=null);
                    com.badlogic.gdx.utils.JsonValue second=peer.revision(rev),heap0=heapAt(first,fixture[0]),heap1=heapAt(second,fixture[0]);
                    check(first.getFloat("time")==second.getFloat("time")&&owner.spell(first).getInt("quantity")==1&&peer.spell(second)==null
                            &&curses(first)==0&&curses(second)==(ff?(malice?3:1):0)
                            &&heap0!=null&&heap1!=null&&heap0.getInt("itemHandle")==heap1.getInt("itemHandle")
                            &&heap0.getInt("itemQuantity")==heap1.getInt("itemQuantity"),
                            "same actual native action revision with correct private cursed items and unchanged shared heap");
                    System.out.println("PASS real dual TCP reclaimed curse seat="+seat+" malice="+malice+" FF="+ff);
                }
            }finally{server.close();authority.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority",failure.get());
            check(!authority.isAlive(),"authority finished");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean malice=args[1].equals("malice");String mode=args[2];
            if(mode.equals("tcp")||mode.equals("tcp-ff")){tcp(seat,malice,mode.equals("tcp-ff"));return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-curse-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-")){restore(seat,malice,mode,args[3]);
                System.out.println("PASS native fresh JVM curse trap seat="+seat+" malice="+malice+" mode="+mode);
            }else if(mode.equals("solo")){solo(malice);
                System.out.println("PASS original solo native curse trap malice="+malice);
            }else if(mode.equals("war")){war(malice,seat);
                System.out.println("PASS native protected War curse trap seat="+seat+" malice="+malice);
            }
            else try(CoopGeneratedRun r=room()){
                int c=prepare(r,seat);Hero h=r.party.heroes()[seat];
                boolean gate=mode.equals("gate");ReclaimTrap spell=mode.startsWith("natural")?null:store(r,h,malice,c,gate);
                if(!gate){
                    if(mode.equals("write-stored"))record(r,args[3],c,malice,seat,false);
                    else{release(r,seat,malice,mode.equals("write-cursed")?"ff":mode,c,spell);
                        if(mode.equals("write-cursed"))record(r,args[3],c,malice,seat,true);}
                }
                System.out.println("PASS native curse trap seat="+seat+" malice="+malice+" mode="+mode);
            }
        }
    }
    /** Native explosive trap: exact original blast and actual private caster. */
    public static final class ReclaimExplosiveSmoke {
        private static final Class<? extends Trap> TYPE=com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis> SHOCK=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class;
        private static Trap trap(){return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap();}
        // Deliberately injected native talent fixtures; this does not grant
        // the still unaudited public talent-selection routes.
        private static void rank(Hero h,int n){
            for(java.util.Map<Talent,Integer> tier:h.talents){tier.remove(Talent.BOMB_MANIAC);tier.remove(Talent.SHOCK_BOMB);}
            if(n>0){h.talents.get(1).put(Talent.BOMB_MANIAC,n);h.talents.get(1).put(Talent.SHOCK_BOMB,n);}
            check(h.pointsInTalent(Talent.BOMB_MANIAC)==n&&h.pointsInTalent(Talent.SHOCK_BOMB)==n,"actual native personal talent lookup");
        }
        private static int prepare(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HT=h.HP=p.HT=p.HP=1000;h.belongings.armor=null;p.belongings.armor=null;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c+2*w+2);
            r.party.refreshVision();return c;
        }
        private static ReclaimTrap store(CoopGeneratedRun r,Hero h,int c,boolean gate){
            ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"actual private spell stack");
            ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);Trap t=trap();int loc=c-3-r.floor.width();
            Level.set(loc,Terrain.TRAP);r.floor.setTrap(t,loc).reveal();r.party.refreshVision();
            check(spell.coopCanCast(h,loc),"actual visible ordinary explosive trap");
            ReclaimTrapSmoke.cast(r,h,spell,loc,!gate,gate?0:2);
            check(t.active==gate&&spell.quantity()==2&&spell.coopStoredFor(h)==(gate?null:TYPE),"actual native storage or unchanged closed public gate");
            return spell;
        }
        private static void natural(CoopGeneratedRun r,int c){
            Trap t=trap();Level.set(c,Terrain.TRAP);r.floor.setTrap(t,c).reveal();
            CoopDM300Smoke.event(r,()->t.trigger());check(!t.active,"actual natural map trap fired/disarmed");
        }
        private static Rat rat(CoopGeneratedRun r,int c){Rat m=CoopWandAreaSmoke.rat(r,c,1000,1000);Actor.rebaseCoopActor(m,999);return m;}
        private static long dealt(CoopGeneratedRun r,int seat){return r.party.combatStats().run(seat).dealt;}
        private static void ff(CoopGeneratedRun r,boolean enabled){if(enabled)CoopWandAreaSmoke.allowFriendlyFire(r);check(r.party.friendlyFire()==enabled,"actual room friendly consent");}
        private static void geometry(CoopGeneratedRun r,int c){
            int w=r.floor.width();Level.set(c-w,Terrain.GRASS);Level.set(c+1,Terrain.BARRICADE);
            Heap burnt=r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food(),c-w+1);
            check(burnt!=null&&burnt.type==Heap.Type.HEAP,"actual destructible physical item");
            Heap preserved=r.floor.drop(new Shortsword(),c+w+1);
            check(preserved!=null,"actual physical equipment");
            Heap chest=r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food(),c-w-1);chest.type=Heap.Type.CHEST;
            r.party.refreshVision();
        }
        private static void geometryAfter(CoopGeneratedRun r,int c){
            int w=r.floor.width();
            check(r.floor.map[c-w]==Terrain.EMBERS&&r.floor.map[c+1]==Terrain.EMBERS&&r.floor.heaps.get(c-w+1)==null,
                    "actual original grass/barricade removal, unprotected heap destroyed");
            Heap equip=r.floor.heaps.get(c+w+1),chest=r.floor.heaps.get(c-w-1);
            check(equip!=null&&equip.peek().getClass()==Shortsword.class&&chest!=null&&chest.type==Heap.Type.HEAP
                    &&chest.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.Food,
                    "actual equipment preserved; native chest opened once without deleting contents");
        }
        private static void exact(CoopGeneratedRun r,int seat,int c,Hero h,Hero p,ReclaimTrap spell,String mode){
            boolean environment=mode.equals("natural-exact"),ownerRank=mode.equals("exact-owned");
            rank(h,ownerRank||environment?2:0);rank(p,ownerRank?0:2);
            Rat enemy=rat(r,c);
            // There is only the real Rat in native blast geometry; compute
            // the original RNG progression and actual native DR under the
            // same seed, before the real authoritative actor event.
            if(!environment)ReclaimGeoSmoke.ownerBoundary(r,h);
            long seed=56789L;int roll,dr,base=4+com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth(),top=12+3*com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth();
            com.watabou.utils.Random.pushGenerator(seed);
            try{
                if(!environment)com.watabou.utils.Random.Int(2+h.pointsInTalent(Talent.TRAP_MASTER));
                roll=com.watabou.utils.Random.NormalIntRange(base,top);dr=enemy.drRoll();
            }finally{com.watabou.utils.Random.popGenerator();}
            int expected=Math.max(0,(ownerRank?(int)(roll*1.5f):roll)-dr);
            long a=dealt(r,seat),b=dealt(r,1-seat);
            com.watabou.utils.Random.pushGenerator(seed);
            try{if(environment)natural(r,c);else ReclaimTrapSmoke.cast(r,h,spell,c,true,1);}
            finally{com.watabou.utils.Random.popGenerator();}
            check(1000-enemy.HP==expected,"exact original RNG roll, native multiplier before native DR expected="+expected+" actual="+(1000-enemy.HP));
            check((enemy.buff(SHOCK)!=null)==ownerRank,"actual native Shock Bomb only from true caster");
            if(ownerRank)check(Math.abs(enemy.buff(SHOCK).cooldown()-2f)<.001f,"actual native rank-two paralysis duration");
            check(dealt(r,seat)-a==(environment?0:expected)&&dealt(r,1-seat)==b,"exact original native actual damage attribution");
        }
        private static void blast(CoopGeneratedRun r,int seat,int c,Hero h,Hero p,ReclaimTrap spell,String mode){
            boolean environment=mode.startsWith("natural"),enabled=mode.equals("ff"),down=mode.equals("downed");
            int w=r.floor.width();rank(h,2);rank(p,2);
            ff(r,enabled||down);
            geometry(r,c);CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            Rat enemy=rat(r,c),outside=rat(r,c+2*w);if(down){p.HP=1;p.damage(1000,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);}
            if(mode.equals("natural-potion"))r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame(),c-w);
            long a=dealt(r,seat),b=dealt(r,1-seat);
            if(environment)natural(r,c);else ReclaimTrapSmoke.cast(r,h,spell,c,true,1);
            int loss=1000-enemy.HP,hi=12+3*com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth(),lo=4+com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth();
            check(loss>=(environment?lo-1:(int)(lo*1.5f)-1)&&loss<=(environment?hi:(int)(hi*1.5f))
                    &&outside.HP==1000&&outside.buff(SHOCK)==null&&enemy.buff(Trap.HazardAssistTracker.class)!=null,
                    "actual native range one, damage and hazard assist, no extra victim");
            check((enemy.buff(SHOCK)!=null)==!environment&&h.HP<1000&&h.buff(SHOCK)==null,
                    "actual native self damage with no self Shock Bomb; natural effects cannot borrow hero talent");
            check(down?r.party.life(1-seat)==CoopParty.Life.DOWNED&&p.HP==0&&p.buff(SHOCK)==null:
                    (p.HP<1000)==(enabled||environment)&&(p.buff(SHOCK)!=null)==enabled,
                    "actual current consent, unowned hazard affects both and downed state never resurrects or re-hits");
            check(dealt(r,seat)-a==(environment?0:loss)&&dealt(r,1-seat)==b,"actual true owner's enemy output only, not environment/companion/self");
            if(!environment)check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"actual native consumed one stored trap/spell");
            geometryAfter(r,c);
            if(mode.equals("natural-potion")){
                Fire fire=(Fire)r.floor.blobs.get(Fire.class);
                check(r.floor.heaps.get(c-w)==null&&fire!=null&&fire.cur[c-w]==2&&fire.provenOwnerAt(c-w)==null,
                        "actual original incidental physical potion shatter and source-free native fire");
            }
        }
        private static void naturalStep(CoopGeneratedRun r,int seat,int c,Hero h,Hero p){
            int w=r.floor.width();rank(h,2);rank(p,2);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            Rat enemy=rat(r,c-w);Trap t=trap();Level.set(c,Terrain.SECRET_TRAP);r.floor.setTrap(t,c).hide();r.party.refreshVision();
            check(!t.visible&&t.active,"actual hidden natural pressure fixture");ReclaimGeoSmoke.ownerBoundary(r,h);
            long a=dealt(r,seat),b=dealt(r,1-seat),actions=h.actionSpendCount();int old=p.pos;
            Item volatileBottle=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame();Heap heap=r.floor.drop(volatileBottle,c+1);
            float time=Actor.absoluteTime()+h.cooldown();
            check(!CoopFloorDriver.safeAbilityLanding(h,c),"actual same ability/step gate rejects possible unsafe incidental bottle callback");
            CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION&&h.pos==c-1&&h.actionSpendCount()==actions
                    &&Actor.absoluteTime()+h.cooldown()==time&&t.active&&heap.items.contains(volatileBottle)&&h.HP==1000&&p.HP==1000&&enemy.HP==1000,
                    "actual rejected native step does not move, reveal, blast, spend or lose physical volatile bottle");
            heap.remove(volatileBottle);r.party.refreshVision();
            check(CoopFloorDriver.safeAbilityLanding(h,c),"actual exact native explosive landing now safe");
            CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
            CoopFloorDriver.Result result=r.driver.advanceOne();
            check(result==CoopFloorDriver.Result.ADVANCED&&h.pos==c&&h.actionSpendCount()>actions
                    &&p.pos==old&&!t.active&&t.visible,"actual native movement steps on hidden trap and disarms it, no remote actor moves result="+result+" pos="+h.pos+" center="+c+" peer="+p.pos+" previous="+old+" active="+t.active+" visible="+t.visible+" spend="+(h.actionSpendCount()-actions));
            check(h.HP<1000&&p.HP<1000&&enemy.HP<1000&&h.buff(SHOCK)==null&&p.buff(SHOCK)==null&&enemy.buff(SHOCK)==null
                    &&dealt(r,seat)==a&&dealt(r,1-seat)==b,"native environment affects both seats and real enemy with no player talent or false damage credit");
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero==r.party.heroes()[0],"global hero never switched");
        }
        private static void naturalLeap(CoopGeneratedRun r,int seat,int c,Hero h,Hero p){
            // Original physical crown receipt/selection; seeded fixture
            // supplies the late game boss proof, not a manual ability alias.
            h.upLevel(29);p.upLevel(29);
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"controlled actual crown boss receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),h.pos);r.party.refreshVision();
            int handle=-1;for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(seat).visibleHeaps)if(item.cell==h.pos)handle=item.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,handle,0,true);com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.crownUnlocked()&&r.party.canChooseArmorAbility(h,1),"actual physical Crown unlock and original Warrior choice");
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap&&h.belongings.armor instanceof ClassArmor,
                    "actual selected native armor ability");
            h.HT=h.HP=p.HT=p.HP=1000;rank(h,2);rank(p,2);
            ClassArmor armor=(ClassArmor)h.belongings.armor;armor.charge=100;
            int w=r.floor.width();CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w);Rat enemy=rat(r,c-w);
            Trap trap=trap();Level.set(c,Terrain.TRAP);r.floor.setTrap(trap,c).reveal();r.party.refreshVision();
            ReclaimGeoSmoke.ownerBoundary(r,h);float charge=armor.charge,cost=h.armorAbility.chargeUse(h),time=Actor.absoluteTime()+h.cooldown();
            long a=dealt(r,seat),b=dealt(r,1-seat),actions=h.actionSpendCount();Item bottle=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame();Heap heap=r.floor.drop(bottle,c+1);
            check(!com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap.canAimForCoop(h,c),"actual native leap target preflight refuses unsafe ordinary explosive callback");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,false);
            check(armor.charge==charge&&Actor.absoluteTime()+h.cooldown()==time&&h.actionSpendCount()==actions&&h.pos==c-2&&trap.active&&heap.items.contains(bottle),"actual rejected native leap consumes no energy, time or state");
            heap.remove(bottle);r.party.refreshVision();
            check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap.canAimForCoop(h,c),"actual audited ordinary trap is a native ability landing");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,true);
            check(h.pos==c&&p.pos==c+w&&!trap.active&&Math.abs(armor.charge-(charge-cost))<.001f&&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.001f,
                    "actual original Leap moved only caster, exact charge and turn, triggered trap once");
            check(h.HP<1000&&p.HP<1000&&enemy.HP<1000&&h.buff(SHOCK)==null&&p.buff(SHOCK)==null&&enemy.buff(SHOCK)==null
                    &&dealt(r,seat)==a&&dealt(r,1-seat)==b,"actual environmental bomb on ability landing has no caster talent or attribution, FF off still affects both");
        }
        private static void writeImpact(CoopGeneratedRun r,int seat,int c,Hero h,Hero p,ReclaimTrap spell,String path)throws Exception{
            blast(r,seat,c,h,p,spell,"ff");Char m=Actor.findChar(c);Buff shock=m.buff(SHOCK),peerShock=p.buff(SHOCK);
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("explosive_center",c);b.put("explosive_rat",m.id());
                b.put("explosive_hp",new int[]{h.HP,p.HP,m.HP});b.put("explosive_status_ids",new int[]{shock.id(),peerShock.id()});
                b.put("explosive_deadlines",new float[]{Actor.absoluteTime()+shock.cooldown(),Actor.absoluteTime()+peerShock.cooldown()});
                b.put("explosive_output",dealt(r,seat));room.write(b);
            }
        }
        private static void readImpact(CoopGeneratedRun r,int seat,com.watabou.utils.Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=b.getInt("explosive_center");Char m=Actor.findById(b.getInt("explosive_rat")) instanceof Char?(Char)Actor.findById(b.getInt("explosive_rat")):null;
            check(m instanceof Rat&&m.pos==c,"actual original exact affected mob after restart");int[] hp=b.getIntArray("explosive_hp"),ids=b.getIntArray("explosive_status_ids");float[] deadline=b.getFloatArray("explosive_deadlines");
            Buff shock=m.buff(SHOCK),peer=p.buff(SHOCK);check(shock!=null&&peer!=null&&shock.id()==ids[0]&&peer.id()==ids[1]
                    &&h.HP==hp[0]&&p.HP==hp[1]&&m.HP==hp[2]&&h.buff(SHOCK)==null&&m.paralysed>0&&p.paralysed>0
                    &&Math.abs(Actor.absoluteTime()+shock.cooldown()-deadline[0])<.001f&&Math.abs(Actor.absoluteTime()+peer.cooldown()-deadline[1])<.001f
                    &&r.party.friendlyFire()&&dealt(r,seat)==b.getLong("explosive_output"),"actual native completed blast, personal HP, native control state and exact original deadlines restored");
            geometryAfter(r,c);ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);check(spell!=null&&spell.quantity()==1&&spell.coopStoredFor(h)==null,"no replay/duplicate spell on fresh JVM");
            // Same-deadline paralysis actors may precede one another. Let
            // the actual scheduler expire both and retain exact native HP.
            for(int i=0;m.buff(SHOCK)!=null||p.buff(SHOCK)!=null;i++){
                check(i<1000,"actual native paralysis expiry boundary");Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null&&((Hero)due).paralysed==0)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            check(Math.abs(Actor.absoluteTime()-Math.max(deadline[0],deadline[1]))<.001f&&m.paralysed==0&&p.paralysed==0
                    &&h.HP==hp[0]&&p.HP==hp[1]&&m.HP==hp[2],"actual native status expiry at original saved deadline, no duplicate blast");
        }
        private static boolean shock(com.badlogic.gdx.utils.JsonValue row){for(com.badlogic.gdx.utils.JsonValue b:row.get("buffs"))if("Paralysis".equals(b.asString()))return true;return false;}
        private static void tcp(int seat,boolean enabled)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[4];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-explosive-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int c=prepare(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    ReclaimTrap spell=store(r,h,c,false);ReclaimGeoSmoke.ownerBoundary(r,h);rank(h,2);rank(p,0);ff(r,enabled);
                    CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);Rat m=rat(r,c);geometry(r,c);
                    fixture[0]=c;fixture[1]=m.id();fixture[2]=h.id();fixture[3]=p.id();r.party.refreshVision();ready.countDown();server.serve(r);
                    check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&m.HP<1000&&m.buff(SHOCK)!=null
                            &&(p.HP<1000)==enabled&&(p.buff(SHOCK)!=null)==enabled,"actual completed native authority damage ownership/consent");geometryAfter(r,c);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"actual-reclaim-explosive-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient one=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")&&one.frame().getInt("dueSlot")==seat&&one.spell(one.frame())!=null);
                    com.badlogic.gdx.utils.JsonValue row=one.spell(one.frame());check(row.getInt("quantity")==2&&other.spell(other.frame())==null,"actual owner-only spell capability");
                    long seq=one.client.submit(Kind.THROW_ITEM,row.getInt("handle"),fixture[0]);
                    ReclaimDartSmoke.await(a,b,()->one.ack(seq)&&one.launch(seq,fixture[2])!=null);
                    com.badlogic.gdx.utils.JsonValue launch=one.launch(seq,fixture[2]);long rev=launch.getLong("revision");
                    check(one.spell(launch).getInt("quantity")==1,"same actual native launch consumes one");
                    ReclaimDartSmoke.await(a,b,()->other.revision(rev)!=null);
                    for(ReclaimDartSmoke.DartClient d:new ReclaimDartSmoke.DartClient[]{a,b}){
                        com.badlogic.gdx.utils.JsonValue frame=d.revision(rev),m=d.actor(frame,fixture[1]),p=d.actor(frame,fixture[3]),h=d.actor(frame,fixture[2]);
                        check(m!=null&&m.getInt("hp")==one.actor(launch,fixture[1]).getInt("hp")&&m.getInt("hp")<1000&&shock(m)
                                &&h!=null&&h.getInt("hp")<1000&&!shock(h)&&p!=null&&(p.getInt("hp")<1000)==enabled&&shock(p)==enabled,
                                "both actual authenticated sockets see exact native synchronous blast damage and status");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());check(!auth.isAlive(),"actual authority finished");
            System.out.println("PASS native reclaim explosive TCP seat="+seat+" ff="+enabled);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];if(mode.startsWith("tcp")){tcp(seat,mode.equals("tcp-ff"));return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-explosive-"),"0.3.2fix1",1006);
            if(mode.equals("read")||mode.equals("read-impact")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    if(mode.equals("read-impact")){readImpact(r,seat,room.read());return;}
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ReclaimTrap spell=h.belongings.getItem(ReclaimTrap.class);
                    check(spell!=null&&spell.quantity()==2&&spell.coopStoredFor(h)==TYPE&&p.buff(ReclaimTrap.ReclaimedTrap.class)==null,"actual restored physical trap and only owner-private buff");
                    int c=h.pos+3;blast(r,seat,c,h,p,spell,"direct");
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,mode.equals("natural-leap")?HeroClass.WARRIOR:HeroClass.MAGE)){
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Armor original=h.belongings.armor;int c=prepare(r,seat);
                if(mode.equals("natural-leap"))h.belongings.armor=original;
                ReclaimTrap spell=mode.startsWith("natural")?null:store(r,h,c,mode.equals("gate"));
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){room.write(r.checkpoint());}
                else if(mode.equals("write-impact"))writeImpact(r,seat,c,h,p,spell,args[2]);
                else if(mode.equals("natural-step"))naturalStep(r,seat,c,h,p);
                else if(mode.equals("natural-leap"))naturalLeap(r,seat,c,h,p);
                else if(mode.equals("gate")){check(!Trap.coopReclaimTypeSupported(com.shatteredpixel.shatteredpixeldungeon.levels.traps.AbyssExplosiveTrap.class),"unaudited Abyss variant remains closed");}
                else if(mode.equals("blocked")){
                    Item potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame();
                    Heap heap=r.floor.drop(potion,c+1);check(heap!=null&&!spell.coopCanCast(h,c),"real volatile heap preflight refuses entire native blast");
                    ReclaimTrapSmoke.cast(r,h,spell,c,false,0);check(heap.items.contains(potion)&&spell.quantity()==2&&spell.coopStoredFor(h)==TYPE,"actual rejected candidate retains whole native action and resources");
                }else if(mode.startsWith("exact")||mode.equals("natural-exact"))exact(r,seat,c,h,p,spell,mode);
                else blast(r,seat,c,h,p,spell,mode);
            }
            System.out.println("PASS native reclaim explosive "+seat+" "+mode);
        }
    }

    /** Ordinary native visible ray pressure through the actual CELL route. */
    public static final class NaturalRayLandingSmoke {
        private static int prepare(CoopGeneratedRun r,int seat,boolean grim){
            int c=ReclaimExplosiveSmoke.prepare(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HP=h.HT=p.HP=p.HT=100;CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            Rat rat=ReclaimExplosiveSmoke.rat(r,c-w);rat.HP=rat.HT=100;Trap t=ReclaimRaySmoke.ray(grim);
            Level.set(c,Terrain.TRAP);r.floor.setTrap(t,c).hide();r.party.refreshVision();
            check(t.visible&&t.active,"original Grim/Disintegration cannot be hidden, actual visible map trap");
            ReclaimGeoSmoke.ownerBoundary(r,h);return c;
        }
        private static void step(CoopGeneratedRun r,int seat,boolean grim,int c,boolean testBlocked){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Trap trap=r.floor.traps.get(c);Rat rat=(Rat)Actor.findChar(c-r.floor.width());
            if(!grim&&testBlocked){
                Item potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame();Heap heap=r.floor.drop(potion,c);
                long spend=h.actionSpendCount();float time=Actor.absoluteTime()+h.cooldown();
                check(!CoopFloorDriver.safeAbilityLanding(h,c),"actual volatile origin heap blocks both exact native ray movement and ability landing");
                CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
                check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION&&h.pos==c-1&&p.HP==100&&h.HP==100
                        &&h.actionSpendCount()==spend&&Actor.absoluteTime()+h.cooldown()==time&&trap.active&&heap.items.contains(potion),
                        "actual unsafe native ray landing rejects with zero time, no move, no trap or item mutation");heap.remove(potion);
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food(),c);r.floor.drop(new Shortsword(),c);
            }
            r.party.refreshVision();check(CoopFloorDriver.safeAbilityLanding(h,c),"actual exact native ray safe landing");
            long spend=h.actionSpendCount(),a=ReclaimExplosiveSmoke.dealt(r,seat),b=ReclaimExplosiveSmoke.dealt(r,1-seat);int old=p.pos;
            CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.actionSpendCount()>spend&&h.pos==c&&p.pos==old&&!trap.active,
                    "actual original visible trap pressure by current authority actor, native time and no teammate move");
            check(!r.party.friendlyFire()&&p.HP==100&&rat.HP==100&&ReclaimExplosiveSmoke.dealt(r,seat)==a&&ReclaimExplosiveSmoke.dealt(r,1-seat)==b,
                    "no player-source credit, no damage to another target");
            if(grim){check(h.HP==100,"actual original deferred Grim VFX before native hit");ReclaimRaySmoke.pending(r,null);}
            else{ReclaimRaySmoke.damage(r,seat,false,h,p,100,100,a,b,true,true);
                if(testBlocked){Heap heap=r.floor.heaps.get(c);check(heap!=null&&heap.items.size()==1&&heap.peek().getClass()==Shortsword.class,
                        "actual origin heap native ordinary item destroyed, physical equipment preserved");}}
        }
        private static void finish(CoopGeneratedRun r,int seat,boolean grim,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat rat=(Rat)Actor.findChar(c-r.floor.width());
            long a=ReclaimExplosiveSmoke.dealt(r,seat),b=ReclaimExplosiveSmoke.dealt(r,1-seat);
            if(grim){ReclaimRaySmoke.resolve(r,null,true);ReclaimRaySmoke.damage(r,seat,true,h,p,100,100,a,b,true,true);}
            check(h.pos==c&&p.HP==100&&rat!=null&&rat.HP==100&&!r.floor.traps.get(c).active
                    &&com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero==r.party.heroes()[0],"actual final original ray target, no redirected peer and no global hero swap");
        }
        private static com.badlogic.gdx.utils.JsonValue stepFrame(ReclaimDartSmoke.DartClient d,long seq,int owner){
            for(com.badlogic.gdx.utils.JsonValue f:d.packets)if("frame".equals(f.getString("type"))){
                com.badlogic.gdx.utils.JsonValue e=f.get("event");if("CELL".equals(e.getString("kind",""))&&e.getInt("actorId")==owner&&e.getLong("inputSequence")==seq)return f;
            }return null;
        }
        private static void tcp(int seat,boolean grim)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-ray-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int c=prepare(r,seat,grim);fixture[0]=c;Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];fixture[1]=h.id();fixture[2]=p.id();ready.countDown();server.serve(r);
                    check(h.pos==c&&p.HP==100&&(grim?h.HP==10:h.HP>=49&&h.HP<=69)&&!r.floor.traps.get(c).active&&r.floor.coopPendingDarts.isEmpty(),"actual authority completed original ray");
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"actual-natural-ray-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient d=seat==0?a:b,other=seat==0?b:a;ReclaimDartSmoke.await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")&&d.frame().getInt("dueSlot")==seat);
                    long seq=d.client.submit(Kind.CELL,fixture[0],0);
                    ReclaimDartSmoke.await(a,b,()->d.ack(seq)&&stepFrame(d,seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launch=stepFrame(d,seq,fixture[1]);long rev=launch.getLong("revision");
                    check(d.actor(launch,fixture[1]).getInt("cell")==fixture[0],"actual native CELL movement on wire");
                    if(grim){check(d.actor(launch,fixture[1]).getInt("hp")==100,"actual deferred Grim launch before ray");ReclaimDartSmoke.await(a,b,()->d.impact(rev,fixture[1])!=null);}
                    com.badlogic.gdx.utils.JsonValue hit=grim?d.impact(rev,fixture[1]):launch;long hitRev=hit.getLong("revision");int hp=d.actor(hit,fixture[1]).getInt("hp");
                    check(grim?hp==10:hp>=49&&hp<=69,"actual original native damage on wire");ReclaimDartSmoke.await(a,b,()->other.revision(hitRev)!=null);
                    for(ReclaimDartSmoke.DartClient client:new ReclaimDartSmoke.DartClient[]{a,b}){
                        com.badlogic.gdx.utils.JsonValue frame=client.revision(hitRev);check(client.actor(frame,fixture[1]).getInt("hp")==hp&&client.actor(frame,fixture[2]).getInt("hp")==100,
                                "same actual authority damage revision, untouched peer on both TCP sockets");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());check(!auth.isAlive(),"actual authority retired");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean grim=args[1].equals("grim");String mode=args[2];if(mode.equals("tcp")){tcp(seat,grim);System.out.println("PASS actual natural ray TCP "+seat+" "+args[1]);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-ray-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    com.watabou.utils.Bundle b=room.read();Hero h=r.party.heroes()[seat];int c=b.getInt("natural_ray_cell");
                    check(h.pos==c&&h.HP==b.getInt("natural_ray_hp")&&!r.floor.traps.get(c).active,"actual original pressure state and HP restored");
                    if(grim){ReclaimRaySmoke.pending(r,null);check(r.floor.coopPendingDarts.get(0).id()==b.getInt("natural_ray_actor"),"actual exact native pending actor restored");}
                    finish(r,seat,grim,c);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=prepare(r,seat,grim);step(r,seat,grim,c,true);
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("natural_ray_cell",c);b.put("natural_ray_hp",r.party.heroes()[seat].HP);
                    if(grim)b.put("natural_ray_actor",r.floor.coopPendingDarts.get(0).id());room.write(b);
                }else finish(r,seat,grim,c);
            }
            System.out.println("PASS actual natural ray "+seat+" "+args[1]+" "+mode);
        }
    }

    /** Actual natural Weakening, repeating Flashing and room-wide Rockfall. */
    public static final class NaturalStatusLandingSmoke {
        private static Trap trap(String t){switch(t){
            case "weak":return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap();
            case "flash":return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap();
            case "rock":return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap();
            default:throw new AssertionError(t);
        }}
        private static boolean safe(CoopGeneratedRun r,int c){return r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.solid[c]&&!r.floor.pit[c]
                &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.heaps.get(c)==null&&r.floor.getTransition(c)==null&&Actor.findChar(c)==null;}
        private static int[] room(CoopGeneratedRun r){
            com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel floor=(com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)r.floor;
            for(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room room:floor.rooms()){
                java.util.ArrayList<Integer> cells=new java.util.ArrayList<>();java.util.HashSet<Integer> footprint=new java.util.HashSet<>();
                for(com.watabou.utils.Point point:room.getPoints()){int cell=floor.pointToCell(point);footprint.add(cell);if(safe(r,cell)&&floor.room(cell)==room)cells.add(cell);}
                for(int c:cells)for(int from:cells)if(floor.adjacent(c,from))for(int peer:cells)if(floor.distance(c,peer)>2&&peer!=from){
                    int enemy=-1,outside=-1;for(int cell:cells)if(cell!=c&&cell!=from&&cell!=peer){enemy=cell;break;}
                    for(int cell=0;cell<floor.length();cell++)if(!footprint.contains(cell)&&safe(r,cell)){outside=cell;break;}
                    if(enemy>=0&&outside>=0)return new int[]{c,from,peer,enemy,outside};
                }
            }throw new AssertionError("actual generated room with far native rockfall witness");
        }
        private static int[] prepare(CoopGeneratedRun r,int seat,String type){
            boolean rock=type.equals("rock");int c=ReclaimExplosiveSmoke.prepare(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int[] cells=rock?room(r):new int[]{c,c-1,c+w,c-w,c+2*w};
            CoopFirstShopSmoke.moveFixture(r,h,cells[1]);CoopFirstShopSmoke.moveFixture(r,p,cells[2]);ReclaimExplosiveSmoke.rat(r,cells[3]);ReclaimExplosiveSmoke.rat(r,cells[4]);
            Trap t=trap(type);Level.set(cells[0],rock?Terrain.TRAP:Terrain.SECRET_TRAP);r.floor.setTrap(t,cells[0]).hide();r.party.refreshVision();
            check(t.active&&t.visible==rock,"original rockfall visible; ordinary weak/flash remain actually hidden");
            ReclaimGeoSmoke.ownerBoundary(r,h);return cells;
        }
        private static void clean(Char h){check(h.buff(Weakness.class)==null&&h.buff(Bleeding.class)==null&&h.buff(Blindness.class)==null&&h.buff(Cripple.class)==null&&h.buff(Paralysis.class)==null,"actual protected/non-target actor no native adverse status");}
        private static void proof(CoopGeneratedRun r,int seat,String type,int[] cells,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(cells[3]),outside=Actor.findChar(cells[4]);
            check(h.pos==cells[0]&&p.pos==cells[2]&&outside!=null&&outside.HP==1000,"actual original step position, companion and outside mob remains in place");
            Trap t=r.floor.traps.get(cells[0]);check(t!=null&&t.visible&&t.active==type.equals("flash"),"original reveal/disarm or repeatable pressure");
            if(type.equals("weak")){
                Weakness b=h.buff(Weakness.class);check(b!=null&&Math.abs(b.cooldown()-Weakness.DURATION*3)<.001f&&h.HP==1000&&enemy.HP==1000,"actual native original triple duration personal weakness");
            }else if(type.equals("flash")){
                Bleeding bleed=h.buff(Bleeding.class);Blindness blind=h.buff(Blindness.class);Cripple cripple=h.buff(Cripple.class);
                check(bleed!=null&&bleed.responsibleChar(h)==null&&blind!=null&&cripple!=null&&Math.abs(blind.cooldown()-Blindness.DURATION)<.001f
                        &&Math.abs(cripple.cooldown()-Cripple.DURATION*2)<.001f&&h.HP==1000&&enemy.HP==1000,"actual original native bleeding, blindness and double cripple, no false owner or inline damage");
            }else{
                check(r.floor.distance(cells[0],p.pos)>2&&enemy.HP<1000&&h.HP<1000&&h.buff(Paralysis.class)!=null&&enemy.buff(Paralysis.class)!=null
                        &&Math.abs(h.buff(Paralysis.class).cooldown()-Paralysis.DURATION)<.001f,"actual original room-wide rockfall, not synthetic radius two");
                if(!downed)check(p.HP<1000&&p.buff(Paralysis.class)!=null&&Math.abs(p.buff(Paralysis.class).cooldown()-Paralysis.DURATION)<.001f,"actual same room distant companion gets native damage and duration with FF off");
            }
            if(!type.equals("rock")){clean(p);clean(enemy);check(p.HP==1000,"target-only native status");}
            else if(downed){clean(p);check(p.HP==0&&r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual downed companion cannot acquire new rockfall stun or be hit again");}
            clean(outside);
        }
        private static void step(CoopGeneratedRun r,int seat,String type,int[] cells,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];if(downed){p.HP=1;p.damage(1000,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);}
            long a=ReclaimExplosiveSmoke.dealt(r,seat),b=ReclaimExplosiveSmoke.dealt(r,1-seat),spend=h.actionSpendCount();
            float start=Actor.absoluteTime()+h.cooldown();
            check(CoopFloorDriver.safeAbilityLanding(h,cells[0]),"actual exact native regional trap safe shared landing gate");
            CoopTransitionSmoke.submit(r,seat,Kind.CELL,cells[0]);
            // Native Hero.getCloser computes movement time after move()'s trap
            // pressure (Flashing's original Cripple applies immediately).
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.actionSpendCount()==spend+1&&Math.abs(Actor.absoluteTime()+h.cooldown()-start-1/h.speed())<.001f,
                    "actual original single native movement duration, no trap-generated extra action");
            proof(r,seat,type,cells,downed);
            check(ReclaimExplosiveSmoke.dealt(r,seat)==a&&ReclaimExplosiveSmoke.dealt(r,1-seat)==b&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero==r.party.heroes()[0],"no false personal credit or global hero swap");
        }
        private static void repeat(CoopGeneratedRun r,int seat,int[] cells){
            Hero h=r.party.heroes()[seat];Trap t=r.floor.traps.get(cells[0]);check(t.active&&t.visible,"actual flashing remains active");
            // Real subsequent native moves, not a forged second trigger.
            act(r,h,Kind.CELL,cells[1],0,true);
            check(h.pos==cells[1]&&t.active,"actual step away from repeatable trap");
            act(r,h,Kind.CELL,cells[0],0,true);
            check(h.pos==cells[0]&&t.active&&h.buff(Blindness.class)!=null&&h.buff(Blindness.class).cooldown()>=Blindness.DURATION-.001f
                    &&h.buff(Cripple.class)!=null&&h.buff(Cripple.class).cooldown()>=Cripple.DURATION*2-.001f,
                    "actual repeated native press restores original debuff duration");
        }
        private static void downedCallback(CoopGeneratedRun r,int seat,String type,int[] cells){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int loc=p.pos;
            p.HP=1;p.damage(1000,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&Actor.findChar(loc)==p,"actual downed physical body remains target cell");clean(p);
            Trap t=trap(type);Level.set(loc,Terrain.TRAP);r.floor.setTrap(t,loc).reveal();CoopDM300Smoke.event(r,()->t.trigger());
            check(p.HP==0&&r.party.life(1-seat)==CoopParty.Life.DOWNED&&p.pos==loc&&h.HP==1000,"actual natural pressure over downed physical body has no status or damage leak");clean(p);
        }
        private static Buff[] statuses(Char h,String type){return type.equals("weak")?new Buff[]{h.buff(Weakness.class)}:
                type.equals("flash")?new Buff[]{h.buff(Bleeding.class),h.buff(Blindness.class),h.buff(Cripple.class)}:new Buff[]{h.buff(Paralysis.class)};}
        private static void save(CoopGeneratedRun r,int seat,String type,int[] cells,String path)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Buff[] bs=statuses(h,type);int[] ids=new int[bs.length];float[] deadlines=new float[bs.length];
            for(int i=0;i<bs.length;i++){ids[i]=bs[i].id();deadlines[i]=Actor.absoluteTime()+bs[i].cooldown();}
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){com.watabou.utils.Bundle b=r.checkpoint();b.put("natural_status_cells",cells);b.put("natural_status_ids",ids);b.put("natural_status_deadlines",deadlines);b.put("natural_status_hp",new int[]{h.HP,p.HP});room.write(b);}
        }
        private static void restore(CoopGeneratedRun r,int seat,String type,com.watabou.utils.Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int[] cells=b.getIntArray("natural_status_cells"),ids=b.getIntArray("natural_status_ids"),hp=b.getIntArray("natural_status_hp");float[] times=b.getFloatArray("natural_status_deadlines");Buff[] bs=statuses(h,type);
            check(h.pos==cells[0]&&p.pos==cells[2]&&h.HP==hp[0]&&p.HP==hp[1]&&r.floor.traps.get(cells[0]).active==type.equals("flash"),"actual pressure state and HP restored, no additional effect");
            for(int i=0;i<bs.length;i++)check(bs[i]!=null&&bs[i].id()==ids[i]&&Math.abs(Actor.absoluteTime()+bs[i].cooldown()-times[i])<.001f,"actual original status actor ID and exact deadline restored");
            if(type.equals("flash"))check(h.buff(Bleeding.class).responsibleChar(h)==null,"actual natural bleeding remains unowned after restart");
            if(type.equals("rock"))check(p.buff(Paralysis.class)!=null,"actual distant native companion stun restored");else clean(p);
        }
        private static void warProtection()throws Exception{
            // Same original generated War Knight arena entry used by the
            // native War smoke, not a fake protection buff or mocked predicate.
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed=123456789L;com.shatteredpixel.shatteredpixeldungeon.Dungeon.daily=com.shatteredpixel.shatteredpixeldungeon.Dungeon.dailyReplay=false;com.shatteredpixel.shatteredpixeldungeon.Dungeon.customSeedText="";
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.init();com.watabou.utils.Random.initCoopBase();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=1;int target=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual native War floor selection");com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=target;
            Hero mate=new Hero();mate.enableIndependentQuickSlots();mate.live();com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(mate,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(mate);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)com.shatteredpixel.shatteredpixeldungeon.Dungeon.newLevel();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.installCoopInitialLevel(tower);Hero h=com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;int spawn=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=h.pos+k;if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}}
            check(spawn>=0,"actual original entrance companion cell");mate.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,h,mate,spawn)){
                int arena=-1;for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"actual original open War arena");h.pos=arena;tower.occupyCell(h);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"actual original War preparation");Char boss=battle.liveOwner();
                check(boss!=null&&Actor.findById(boss.id())==boss,"actual original registered boss");
                for(Char protectedActor:new Char[]{h,mate,boss}){
                    check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(protectedActor),"real native per-actor protected lease");clean(protectedActor);
                    int hp=protectedActor.HP,pos=protectedActor.pos;float deadline=Actor.absoluteTime()+protectedActor.cooldown();
                    boolean[] called={false};Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                        for(String type:new String[]{"weak","flash","rock"}){
                            Trap t=trap(type);t.pos=protectedActor.pos;
                            // The rockfall victim callback is the same method
                            // invoked for every cell of the original room.
                            if(type.equals("rock"))((com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap)t).affectChar(protectedActor,Paralysis.DURATION);
                            else t.activate();clean(protectedActor);
                        }called[0]=true;Actor.remove(this);return true;}};
                    Actor.addDelayed(event,0f);check(Actor.earliestScheduledActor()==event&&Actor.runCoopEvent(event)&&called[0],"actual native scheduled natural hazard callback under real War protection");
                    check(protectedActor.HP==hp&&protectedActor.pos==pos&&Math.abs(Actor.absoluteTime()+protectedActor.cooldown()-deadline)<.001f,"actual War commander/boss protection with no damage, status or clock debt");
                }
            }
            System.out.println("PASS actual native War commander and boss protected from natural status trap callbacks");
        }
        private static boolean wireStatus(com.badlogic.gdx.utils.JsonValue row,String status){
            if(row!=null)for(com.badlogic.gdx.utils.JsonValue b:row.get("buffs"))if(status.equals(b.asString()))return true;return false;
        }
        private static void tcp(int seat,String type)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-status-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int[] cells=prepare(r,seat,type);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];fixture[0]=cells[0];fixture[1]=h.id();fixture[2]=p.id();
                    ready.countDown();server.serve(r);
                    check(h.pos==cells[0]&&p.pos==cells[2]&&r.floor.traps.get(cells[0]).active==type.equals("flash"),"actual authority confirms original pressure and no companion movement");
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"actual-natural-status-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient d=seat==0?a:b,other=seat==0?b:a;ReclaimDartSmoke.await(a,b,()->!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")&&d.frame().getInt("dueSlot")==seat);
                    long seq=d.client.submit(Kind.CELL,fixture[0],0);
                    ReclaimDartSmoke.await(a,b,()->d.ack(seq)&&NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1])!=null);
                    long rev=NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1]).getLong("revision");ReclaimDartSmoke.await(a,b,()->other.revision(rev)!=null);
                    // Each client can inspect the same authority revision; we
                    // do not wait until the original paralysis naturally ends.
                    for(ReclaimDartSmoke.DartClient client:new ReclaimDartSmoke.DartClient[]{a,b}){
                        com.badlogic.gdx.utils.JsonValue f=client.revision(rev),h=client.actor(f,fixture[1]),p=client.actor(f,fixture[2]);
                        check(h.getInt("cell")==fixture[0],"actual original movement propagated to both sockets");
                        if(type.equals("rock"))check(h.getInt("hp")<1000&&p.getInt("hp")<1000&&wireStatus(h,"Paralysis")&&wireStatus(p,"Paralysis"),"actual native room-wide effect on both sockets with no false personal source");
                        else if(type.equals("weak"))check(h.getInt("hp")==1000&&p.getInt("hp")==1000&&wireStatus(h,"Weakness")&&!wireStatus(p,"Weakness"),"actual native owner-only weakness on both sockets");
                        else check(h.getInt("hp")==1000&&p.getInt("hp")==1000&&wireStatus(h,"Bleeding")&&wireStatus(h,"Blindness")&&wireStatus(h,"Cripple")&&!wireStatus(p,"Bleeding")&&!wireStatus(p,"Blindness")&&!wireStatus(p,"Cripple"),"actual repeatable native pressure statuses on target only across both TCP seats");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());check(!auth.isAlive(),"actual authority retired");
        }
        public static void main(String[] args)throws Exception{
            if(args.length>=3&&args[2].equals("tcp")){tcp(Integer.parseInt(args[0]),args[1]);System.out.println("PASS actual natural status TCP "+args[0]+" "+args[1]);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-status-"),"0.3.2fix1",1006);
            if(args[0].equals("war")){warProtection();return;}
            int seat=Integer.parseInt(args[0]);String type=args[1],mode=args[2];
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){restore(r,seat,type,room.read());}
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int[] cells=prepare(r,seat,type);
                if(mode.equals("downed")&&!type.equals("rock"))downedCallback(r,seat,type,cells);
                else{step(r,seat,type,cells,mode.equals("downed"));if(mode.equals("repeat"))repeat(r,seat,cells);if(mode.equals("write"))save(r,seat,type,cells,args[3]);}
            }
            System.out.println("PASS actual natural status "+seat+" "+type+" "+mode);
        }
    }

    /** Actual natural typed electricity and corrosive gas through the shared scheduler. */
    public static final class NaturalStormLandingSmoke {
        private static boolean storm(String type){return type.equals("storm");}
        private static Trap trap(String type){return storm(type)?new StormTrap():new CorrosionTrap();}
        private static Blob cloud(CoopGeneratedRun r,String type){return r.floor.blobs.get(storm(type)?Electricity.class:CorrosiveGas.class);}
        private static Hero owner(Blob b,int c){return b instanceof Electricity?((Electricity)b).provenOwnerAt(c):((CorrosiveGas)b).provenOwnerAt(c);}
        private static Buff status(Char c,String type){return storm(type)?c.buff(Paralysis.class):c.buff(Corrosion.class);}
        private static void rank(Hero h){
            h.talents.get(0).put(Talent.LIGHT_CROP,2);h.talents.get(1).put(Talent.DISABLIITY_POSION,3);
            check(h.pointsInTalent(Talent.LIGHT_CROP)==2&&h.pointsInTalent(Talent.DISABLIITY_POSION)==3,"real personal producer talents deliberately present");
        }
        private static int prepare(CoopGeneratedRun r,int seat,String type){
            int c=ReclaimExplosiveSmoke.prepare(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rank(h);rank(p);CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            ReclaimExplosiveSmoke.rat(r,c-w);
            if(storm(type)){
                // Original non-solid radius two plus conductive native water
                // beyond the initial radius; an ordinary heap wand recharges.
                Level.set(c+2,Terrain.WATER);Level.set(c+3,Terrain.WATER);Level.set(c+w+1,Terrain.GRASS);
                Wand wand=new WandOfMagicMissile();wand.curCharges=0;wand.partialCharge=0;
                check(r.floor.drop(wand,c+1).peek()==wand,"real physical heap wand");
            }
            Trap t=trap(type);Level.set(c,Terrain.SECRET_TRAP);r.floor.setTrap(t,c).hide();r.party.refreshVision();
            check(t.active&&!t.visible,"actual original hidden environmental trap");
            ReclaimGeoSmoke.ownerBoundary(r,h);return c;
        }
        private static void step(CoopGeneratedRun r,int seat,String type,int c,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int w=r.floor.width();
            if(downed){p.HP=1;p.damage(1000,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);}
            long spent=h.actionSpendCount();float end=Actor.absoluteTime()+h.cooldown()+1/h.speed();
            check(CoopFloorDriver.safeAbilityLanding(h,c),"exact audited native natural trap is legal");
            CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.pos==c&&p.pos==c+w&&h.actionSpendCount()==spent+1
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-end)<.001f&&!r.floor.traps.get(c).active&&r.floor.traps.get(c).visible,
                    "actual natural CELL reveal/disarm and exact native movement time, no peer movement");
            Blob b=cloud(r,type);check(b!=null&&Actor.findById(b.id())==b,"original registered typed blob");
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth();
            if(storm(type)){
                check(b.cur[c]==20&&b.cur[c+2]==20&&b.cur[c+3]==0&&b.cur[c+w]==20&&b.cur[c-w]==20,"actual native electricity initial radius and strength, water not propagated early");
                check(b.volume==500,"original open 5x5 storm area volume");
            }else{
                check(b.cur[c]==80+5*depth&&b.volume==b.cur[c]&&b.cur[c+w]==0&&b.cur[c-w]==0,"original native single-cell gas volume/dose, no premature spread");
                com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();b.storeInBundle(saved);check(saved.getInt("strength")==1+depth/4,"actual native original gas strength");
            }
            for(int cell=0;cell<b.cur.length;cell++)if(b.cur[cell]>0)check(owner(b,cell)==null,"environmental field has no borrowed hero caster");
            check(status(h,type)==null&&status(p,type)==null&&h.HP==1000&&p.HP==(downed?0:1000),"actual native blob seeding has no inline damage or status");
        }
        private static void corrosionMetadata(Char c,boolean proven,Hero owner){
            Corrosion effect=c.buff(Corrosion.class);check(effect!=null&&effect.responsibleChar(c)==(proven?owner:null),"actual corrosion responsible actor");
            com.watabou.utils.Bundle record=new com.watabou.utils.Bundle();effect.storeInBundle(record);
            if(proven)check(record.getInt("caster_id")==owner.id()&&record.getClass("source")==com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion.class,"actual proven wand legacy source retained");
            else check(record.getInt("caster_id")==0&&record.getClass("source")==null,"natural/mixed corrosion has no false legacy friendly-magic badge source");
        }
        private static void checkDowned(CoopGeneratedRun r,int slot,String type,float deadline){
            Hero peer=r.party.heroes()[slot];boolean expired=Actor.absoluteTime()>=deadline;
            check(peer.HP==0&&status(peer,type)==null&&r.party.life(slot)==(expired?CoopParty.Life.LOST:CoopParty.Life.DOWNED)
                    &&r.party.deadline(slot)==(expired?-1f:deadline),
                    "actual incapacitated peer receives no new blob status or damage; original rescue timer neither reset nor shortened");
        }
        private static void finish(CoopGeneratedRun r,int seat,String type,int c,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int w=r.floor.width();Char enemy=Actor.findChar(c-w);
            Blob b=cloud(r,type);long a=ReclaimExplosiveSmoke.dealt(r,seat),other=ReclaimExplosiveSmoke.dealt(r,1-seat);
            check(enemy!=null&&enemy.HP==1000&&h.HP==1000&&p.HP==(downed?0:1000),"actual native first tick before effects");
            float deadline=downed?r.party.deadline(1-seat):-1f;
            if(downed)check(deadline>Actor.absoluteTime(),"original actual rescue deadline still active");
            float first=Actor.absoluteTime()+b.cooldown();ReclaimRimeSmoke.next(r,b);
            if(downed)checkDowned(r,1-seat,type,deadline);
            check(Math.abs(Actor.absoluteTime()+b.cooldown()-first-1)<.001f&&status(h,type)!=null,"actual scheduled blob takes exactly one native unit and applies original status");
            if(storm(type)){
                check(b.cur[c]==19&&b.cur[c+3]==19&&b.cur[c+w]==19&&status(enemy,type)!=null&&(status(p,type)!=null)==!downed,
                        "actual native conductivity and first-tick team/mob paralysis");
                check(h.HP==1000&&p.HP==(downed?0:1000)&&enemy.HP==1000,"original first even electricity tick has no damage");
                Wand wand=(Wand)r.floor.heaps.get(c+1).peek();
                check(wand.curCharges==0&&Math.abs(wand.partialCharge-.333f)<.001f&&r.floor.map[c+w+1]==Terrain.GRASS,
                        "actual ordinary electricity charges native heap wand but borrows no LIGHT_CROP talent");
            }else{
                check(status(enemy,type)==null&&status(p,type)==null&&h.HP==1000&&b.cur[c+w]>0&&b.cur[c-w]>0,
                        "original gas acts on previous cells, spreads to peer/mob for next tick");
                corrosionMetadata(h,false,null);
                ReclaimRimeSmoke.next(r,b);
                if(downed)checkDowned(r,1-seat,type,deadline);
                check(status(enemy,type)!=null&&(status(p,type)!=null)==!downed,"actual original next tick exposes both adjacent victims");
                corrosionMetadata(enemy,false,null);if(!downed)corrosionMetadata(p,false,null);
                check(enemy.buff(Cripple.class)==null&&enemy.buff(Weakness.class)==null&&enemy.buff(Daze.class)==null,"natural gas cannot borrow either hero's DISABLIITY_POSION talent");
            }
            // Electricity damage is genuinely randomized. Verify each
            // delayed tick, including the original five-time bleedout if
            // the native random damage takes longer than that deadline.
            for(int i=0;i<7&&!(h.HP<1000&&enemy.HP<1000&&(downed||p.HP<1000));i++){
                ReclaimRimeSmoke.next(r,b);
                if(downed)checkDowned(r,1-seat,type,deadline);
            }
            check(h.HP<1000&&enemy.HP<1000&&(downed?p.HP==0:p.HP<1000),"actual later native damage ticks reach both heroes with FF off and original enemy");
            if(downed)checkDowned(r,1-seat,type,deadline);
            if(!storm(type)){corrosionMetadata(h,false,null);corrosionMetadata(enemy,false,null);if(!downed)corrosionMetadata(p,false,null);}
            for(int cell=0;cell<b.cur.length;cell++)if(b.cur[cell]>0)check(owner(b,cell)==null,"native spread remains environmental");
            check(!r.party.friendlyFire()&&h.pos==c&&p.pos==c+w&&ReclaimExplosiveSmoke.dealt(r,seat)==a&&ReclaimExplosiveSmoke.dealt(r,1-seat)==other
                    &&com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero==r.party.heroes()[0],"actual no false owner or friendly consent, no hero singleton swap");
        }
        private static void save(CoopGeneratedRun r,int c,String type,String path)throws Exception{
            Blob b=cloud(r,type);try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle root=r.checkpoint();root.put("natural_cloud_cell",c);root.put("natural_cloud_id",b.id());root.put("natural_cloud_grid",b.cur.clone());root.put("natural_cloud_time",Actor.absoluteTime()+b.cooldown());room.write(root);
            }
        }
        private static void mixed(CoopGeneratedRun r,int seat)throws Exception{
            int c=prepare(r,seat,"corrosion");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];CoopFirstShopSmoke.moveFixture(r,p,c+3);
            Wand wand=CoopWandAreaSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion(),5);
            r.party.refreshVision();int charge=wand.curCharges;
            Char enemy=Actor.findChar(c-r.floor.width());check(enemy!=null,"actual adjacent mob for physical wand");
            CoopWandAreaSmoke.zap(r,p,wand,enemy.pos,true);
            CorrosiveGas gas=(CorrosiveGas)cloud(r,"corrosion");check(wand.curCharges==charge-1&&gas.provenOwnerAt(enemy.pos)==p,"actual other-seat native wand creates stronger owned gas beside ordinary pressure");
            ReclaimRimeSmoke.next(r,gas);
            corrosionMetadata(enemy,true,p);
            check(gas.provenOwnerAt(c)==p,"actual native cast gas diffuses into the unspent ordinary trap");
            com.watabou.utils.Bundle raw=new com.watabou.utils.Bundle();gas.storeInBundle(raw);
            check(raw.getClass("source")==com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion.class&&raw.getInt("caster_id")==p.id(),"actual native cloud legacy source is other seat");
            ReclaimGeoSmoke.ownerBoundary(r,h);
            check(gas.provenOwnerAt(c)==p,"actual proven gas on unspent trap at movement boundary");
            CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.pos==c&&!r.floor.traps.get(c).active&&gas.provenOwnerAt(c)==null,"actual ordinary pressure mixes the native wand gas without granting its source");
            ReclaimRimeSmoke.next(r,gas);corrosionMetadata(h,false,null);
            check(h.buff(Corrosion.class).nextTurnDamage().length>0,"actual natural mixed dose remains harmful with FF off");
        }
        private static com.badlogic.gdx.utils.JsonValue damageFrame(ReclaimDartSmoke.DartClient client,long after,int[] ids,String type){
            for(com.badlogic.gdx.utils.JsonValue f:client.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after){
                com.badlogic.gdx.utils.JsonValue h=client.actor(f,ids[1]),p=client.actor(f,ids[2]);
                if(h!=null&&p!=null&&h.getInt("hp")<1000&&p.getInt("hp")<1000
                        &&NaturalStatusLandingSmoke.wireStatus(h,storm(type)?"Paralysis":"Corrosion")
                        &&NaturalStatusLandingSmoke.wireStatus(p,storm(type)?"Paralysis":"Corrosion"))return f;
            }return null;
        }
        private static void tcp(int seat,String type)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-cloud-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture[0]=prepare(r,seat,type);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];fixture[1]=h.id();fixture[2]=p.id();
                    ready.countDown();server.serve(r);
                    check(h.pos==fixture[0]&&h.HP<1000&&p.HP<1000,"actual authority native environmental damage on both seats");
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"actual-native-cloud-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient d=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->ReclaimRimeSmoke.quietBoundary(a,b,fixture)&&d.frame().getInt("dueSlot")==seat);
                    long seq=d.client.submit(Kind.CELL,fixture[0],0);
                    ReclaimDartSmoke.await(a,b,()->d.ack(seq)&&NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launch=NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1]);long rev=launch.getLong("revision");
                    check(d.actor(launch,fixture[1]).getInt("hp")==1000&&d.actor(launch,fixture[2]).getInt("hp")==1000,"actual native seed has no inline damage on wire");
                    for(int i=0;damageFrame(d,rev,fixture,type)==null;i++){
                        check(i<30,"actual native delayed damage on both seats");
                        ReclaimDartSmoke.await(a,b,()->damageFrame(d,rev,fixture,type)!=null||ReclaimRimeSmoke.quietBoundary(a,b,fixture));
                        if(damageFrame(d,rev,fixture,type)!=null)break;
                        ReclaimDartSmoke.DartClient active=a.frame().getInt("dueSlot")==0?a:b;long previous=a.frame().getLong("revision");
                        long wait=active.client.submit(Kind.WAIT,-1,0);
                        ReclaimDartSmoke.await(a,b,()->active.ack(wait)&&(a.frame().getLong("revision")>previous||damageFrame(d,rev,fixture,type)!=null));
                    }
                    com.badlogic.gdx.utils.JsonValue f=damageFrame(d,rev,fixture,type);long effect=f.getLong("revision");ReclaimDartSmoke.await(a,b,()->other.revision(effect)!=null);
                    for(ReclaimDartSmoke.DartClient client:new ReclaimDartSmoke.DartClient[]{a,b}){
                        com.badlogic.gdx.utils.JsonValue row=client.revision(effect);
                        for(int id:new int[]{fixture[1],fixture[2]})
                            check(client.actor(row,id).getInt("hp")==d.actor(f,id).getInt("hp")&&NaturalStatusLandingSmoke.wireStatus(client.actor(row,id),storm(type)?"Paralysis":"Corrosion"),
                                "both sockets receive the same real delayed native damage/condition revision");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());check(!auth.isAlive(),"actual authority retired");
        }
        private static void warCloudProtection()throws Exception{
            // Same original generated War Knight arena entry used by the
            // native War smoke, not a fake protection buff or mocked predicate.
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed=123456789L;com.shatteredpixel.shatteredpixeldungeon.Dungeon.daily=com.shatteredpixel.shatteredpixeldungeon.Dungeon.dailyReplay=false;com.shatteredpixel.shatteredpixeldungeon.Dungeon.customSeedText="";
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.init();com.watabou.utils.Random.initCoopBase();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=1;int target=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual native War floor selection");com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=target;
            Hero mate=new Hero();mate.enableIndependentQuickSlots();mate.live();com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(mate,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(mate);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)com.shatteredpixel.shatteredpixeldungeon.Dungeon.newLevel();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.installCoopInitialLevel(tower);Hero h=com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;int spawn=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=h.pos+k;if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}}
            check(spawn>=0,"actual original entrance companion cell");mate.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,h,mate,spawn)){
                int arena=-1;for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"actual original open War arena");h.pos=arena;tower.occupyCell(h);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"actual original War preparation");Char boss=battle.liveOwner();
                check(boss!=null&&Actor.findById(boss.id())==boss,"actual original registered boss");

                Char[] protectedActors={h,mate,boss};int[] hp={h.HP,mate.HP,boss.HP};
                for(Char ch:protectedActors)check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch),"actual native War lease before typed hazard");
                boolean[] seeded={false};Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                    for(Char ch:protectedActors)for(String type:new String[]{"storm","corrosion"}){
                        Trap trap=trap(type);trap.pos=ch.pos;trap.activate();
                    }
                    seeded[0]=true;Actor.remove(this);return true;
                }};Actor.addDelayed(event,0);
                check(Actor.earliestScheduledActor()==event&&Actor.runCoopEvent(event)&&seeded[0],"actual scheduled ordinary typed hazard event");
                Blob lightning=tower.blobs.get(Electricity.class),acid=tower.blobs.get(CorrosiveGas.class);
                check(lightning!=null&&acid!=null,"actual original typed blob actors present in sealed arena");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);CoopFloorDriver driver=new CoopFloorDriver(party);
                int e=0,c=0;long sequence=Math.max(party.inputs().lastSequence(0),party.inputs().lastSequence(1));
                for(int i=0;e<2||c<2;i++){
                    check(i<1000,"actual scheduled protected arena typed hazards become due");
                    Actor due=driver.due();if(due==lightning)e++;if(due==acid)c++;
                    if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                        check(party.inputs().submit(party.slotOf((Hero)due),++sequence,party.inputs().epoch(),Kind.WAIT,-1,0),"actual native arena wait accepted");
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native protected arena scheduler advances");
                    for(int j=0;j<protectedActors.length;j++)check(protectedActors[j].HP==hp[j]&&protectedActors[j].buff(Paralysis.class)==null
                            &&protectedActors[j].buff(Corrosion.class)==null&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(protectedActors[j]),
                            "actual delayed natural typed hazards never affect genuine War-protected hero or boss");
                }
            }
            System.out.println("PASS actual native War commander, both heroes and boss protected on original scheduled typed cloud ticks");
        }
        public static void main(String[] args)throws Exception{
            if(args[0].equals("war")){
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-cloud-war-"),"0.3.2fix1",1006);
                warCloudProtection();return;
            }
            int seat=Integer.parseInt(args[0]);String type=args[1],mode=args[2];
            if(mode.equals("tcp")){tcp(seat,type);System.out.println("PASS actual natural cloud TCP "+seat+" "+type);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-cloud-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    com.watabou.utils.Bundle root=room.read();Blob b=cloud(r,type);int c=root.getInt("natural_cloud_cell");
                    check(b.id()==root.getInt("natural_cloud_id")&&Math.abs(Actor.absoluteTime()+b.cooldown()-root.getFloat("natural_cloud_time"))<.001f&&java.util.Arrays.equals(b.cur,root.getIntArray("natural_cloud_grid")),
                            "actual native typed blob actor identity, clock and complete grid restored in fresh JVM");
                    finish(r,seat,type,c,false);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("mixed"))mixed(r,seat);
                else{int c=prepare(r,seat,type);boolean downed=mode.equals("downed");step(r,seat,type,c,downed);if(mode.equals("write"))save(r,c,type,args[3]);else finish(r,seat,type,c,downed);}
            }
            System.out.println("PASS actual natural cloud "+seat+" "+type+" "+mode);
        }
    }

    /** Exact original ordinary ground bomb ignited by a genuinely scheduled typed flame. */
    public static final class NativeFireBombSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb> BOMB=com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno> INFERNO=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame> CURSED=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class;
        private static Blob cloud(CoopGeneratedRun r,String type){return r.floor.blobs.get(type.equals("inferno")?INFERNO:type.equals("cursed")?CURSED:Fire.class);}
        private static com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb newBomb(){return new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();}
        private static int prepare(CoopGeneratedRun r,int seat,boolean owned){
            int c=ReclaimExplosiveSmoke.prepare(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ReclaimExplosiveSmoke.rank(h,2);ReclaimExplosiveSmoke.rank(p,owned?0:2);
            CoopFirstShopSmoke.moveFixture(r,h,owned?c-3:c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w);ReclaimExplosiveSmoke.rat(r,c-w);
            r.party.refreshVision();ReclaimGeoSmoke.ownerBoundary(r,h);return c;
        }
        private static Heap dropBomb(CoopGeneratedRun r,int c,boolean variant){
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=variant?new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.DoubleBomb():newBomb();
            if(!variant)bomb.quantity(2);
            Level.set(c+1,Terrain.GRASS);Heap heap=r.floor.drop(bomb,c);
            check(heap.peek()==bomb&&bomb.fuse==null,"actual physical unlit ground stack before flame");
            check(!bomb.igniteFromCoopFlame(heap,null)&&heap.items.contains(bomb),"out-of-callback invocation cannot consume physical bomb");
            return heap;
        }
        private static void natural(CoopGeneratedRun r,int seat,int c,String type){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int loc=c-1;
            Trap trap=type.equals("inferno")?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.InfernalTrap():type.equals("cursed")?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursedFlameTrap():new BurningTrap();
            Level.set(loc,Terrain.SECRET_TRAP);r.floor.setTrap(trap,loc).hide();r.party.refreshVision();
            if(type.equals("fire")){
                ReclaimGeoSmoke.ownerBoundary(r,h);long spent=h.actionSpendCount();float time=Actor.absoluteTime()+h.cooldown()+1/h.speed();
                CoopTransitionSmoke.submit(r,seat,Kind.CELL,loc);check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.pos==loc&&h.actionSpendCount()==spent+1&&Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.001f,
                        "actual native ordinary hidden Fire trap step and original time");
            }else{
                // These natural entry types intentionally stay closed. Exercise
                // their true ambient map-trap event, not a new public action.
                CoopFirstShopSmoke.moveFixture(r,h,loc);CoopDM300Smoke.event(r,()->trap.trigger());
            }
            Blob b=cloud(r,type);check(!trap.active&&b!=null&&b.cur[c]>0&&Actor.findById(b.id())==b,"actual original map pressure seeds real delayed typed flame");
            check(p.pos==c+r.floor.width(),"actual no companion movement");
        }
        private static void until(CoopGeneratedRun r,Actor actor){
            for(int i=0;r.driver.due()!=actor;i++){
                check(i<1000,"actual typed flame actor due");Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
        }
        private static void naturalProof(CoopGeneratedRun r,int seat,int c,String type,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(c-r.floor.width());
            Blob b=cloud(r,type);Heap heap=r.floor.heaps.get(c);com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)heap.peek();
            check(bomb.getClass()==BOMB&&bomb.quantity()==2&&bomb.fuse==null,"actual original physical two-unit stack, no fabricated fuse");
            if(downed){p.HP=1;p.damage(1000,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);}
            until(r,b);int hh=h.HP,ph=p.HP,eh=enemy.HP;long a=ReclaimExplosiveSmoke.dealt(r,seat),other=ReclaimExplosiveSmoke.dealt(r,1-seat);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual scheduled native typed ground ignition");
            check(!heap.items.contains(bomb)&&r.floor.heaps.get(c)==null&&bomb.fuse==null&&r.floor.map[c+1]==Terrain.EMBERS,
                    "actual entire native physical unlit stack consumed once, true blast destroys original grass");
            int lo=4+com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth(),hi=12+3*com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth();
            check(h.HP<hh&&(downed?p.HP==0:p.HP<ph)&&enemy.HP<eh,
                    "actual environmental ground blast reaches both heroes and enemy even without consent");
            if(!type.equals("cursed"))check(hh-h.HP>=lo-1&&hh-h.HP<=hi&&(downed||ph-p.HP>=lo-1&&ph-p.HP<=hi)
                    &&eh-enemy.HP>=lo-1&&eh-enemy.HP<=hi,"actual original unmodified one-blast native damage range, no stack multiplier or borrowed rank");
            check(h.buff(Paralysis.class)==null&&p.buff(Paralysis.class)==null&&enemy.buff(Paralysis.class)==null
                    &&ReclaimExplosiveSmoke.dealt(r,seat)==a&&ReclaimExplosiveSmoke.dealt(r,1-seat)==other&&!r.party.friendlyFire(),"actual unowned ground explosion borrows no hero Shock/Bomb talent or combat credit");
            if(downed)check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual incapacitated body keeps original rescue state during fire");
            check(!bomb.igniteFromCoopFlame(heap,null),"removed physical item cannot re-enter ignition");
        }
        private static void persistableBombRanks(Hero h){
            // Use the actual original tier layout and metamorph replacement
            // map in this controlled rank fixture. Arbitrarily injecting a
            // talent into the wrong tier is not a valid saved game layout.
            for(Talent wanted:new Talent[]{Talent.BOMB_MANIAC,Talent.SHOCK_BOMB}){
                int tier=wanted.tier()-1;
                java.util.ArrayList<java.util.LinkedHashMap<Talent,Integer>> layout=new java.util.ArrayList<>();
                Talent.initClassTalents(h,layout,h.metamorphedTalents,h.sublimationTalents);
                if(!layout.get(tier).containsKey(wanted)){
                    Talent slot=null;
                    for(Talent candidate:layout.get(tier).keySet())if(candidate.tier()==wanted.tier()&&candidate.isCommonTalentType()
                            &&candidate!=Talent.BOMB_MANIAC&&candidate!=Talent.SHOCK_BOMB&&!h.metamorphedTalents.containsKey(candidate)){
                        slot=candidate;break;
                    }
                    check(slot!=null,"actual equivalent common-tier metamorph fixture slot");
                    h.metamorphedTalents.put(slot,wanted);
                    h.talents.get(tier).remove(slot);
                }
                for(java.util.Map<Talent,Integer> map:h.talents)map.remove(wanted);
                h.talents.get(tier).put(wanted,2);
            }
            java.util.ArrayList<java.util.LinkedHashMap<Talent,Integer>> layout=new java.util.ArrayList<>();
            Talent.initClassTalents(h,layout,h.metamorphedTalents,h.sublimationTalents);
            check(layout.get(Talent.BOMB_MANIAC.tier()-1).containsKey(Talent.BOMB_MANIAC)
                    &&layout.get(Talent.SHOCK_BOMB.tier()-1).containsKey(Talent.SHOCK_BOMB),"actual native layout reconstruction retains both rank fixture talents");
        }
        private static int ownedPrepare(CoopGeneratedRun r,int seat,boolean ff)throws Exception{
            int c=prepare(r,seat,true);Hero h=r.party.heroes()[seat];persistableBombRanks(h);
            if(ff)CoopWandAreaSmoke.allowFriendlyFire(r);
            Heap heap=dropBomb(r,c,false);com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)heap.peek();
            Wand wand=CoopWandAreaSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast(),5);
            wand.curCharges=4;int charges=wand.curCharges;r.party.refreshVision();CoopWandAreaSmoke.zap(r,h,wand,c+1,true);
            Fire fire=(Fire)cloud(r,"fire");check(wand.curCharges<charges&&fire!=null&&fire.provenOwnerAt(c)==h&&heap.items.contains(bomb),"actual physical wand creates owned delayed flame; no premature ground blast");
            return c;
        }
        private static void ownedProof(CoopGeneratedRun r,int seat,int c,boolean ff){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(c-r.floor.width());Heap heap=r.floor.heaps.get(c);
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)heap.peek();
            Fire fire=(Fire)cloud(r,"fire");check(fire.provenOwnerAt(c)==h&&bomb.getClass()==BOMB&&bomb.quantity()==2&&bomb.fuse==null
                    &&r.party.friendlyFire()==ff,"actual original proven ground fire source, consent and exact physical stack");
            check(h.pointsInTalent(Talent.BOMB_MANIAC)==2&&h.pointsInTalent(Talent.SHOCK_BOMB)==2,"actual native owner rank after persisted layout");
            until(r,fire);int hp=enemy.HP,peer=p.HP;long a=ReclaimExplosiveSmoke.dealt(r,seat),b=ReclaimExplosiveSmoke.dealt(r,1-seat);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&!heap.items.contains(bomb)&&r.floor.heaps.get(c)==null,"actual scheduled wand-owned fire ignites exact unlit physical stack");
            int damage=hp-enemy.HP,lo=4+com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth(),hi=12+3*com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth();
            check(damage>=(int)(lo*1.5f)-1&&damage<=(int)(hi*1.5f)&&enemy.buff(Paralysis.class)!=null
                    &&Math.abs(enemy.buff(Paralysis.class).cooldown()-2f)<.001f,"actual true owner's native rank-two Bomb Maniac and Shock duration: damage="+damage+" shock="+(enemy.buff(Paralysis.class)==null?-1:enemy.buff(Paralysis.class).cooldown()));
            check((p.HP<peer)==ff&&(p.buff(Paralysis.class)!=null)==ff,"actual FF consent at delayed ignition, not primary's rank");
            check(ReclaimExplosiveSmoke.dealt(r,seat)-a==damage&&ReclaimExplosiveSmoke.dealt(r,1-seat)==b,"actual enemy blast output credited once to proven flame owner only");
        }
        private static void exact(CoopGeneratedRun r,int seat){
            int c=prepare(r,seat,false),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,p,c+2*w+2);
            CoopFirstShopSmoke.moveFixture(r,h,c-3);
            Char enemy=Actor.findChar(c-w);Heap heap=dropBomb(r,c,false);
            Trap t=new BurningTrap();t.pos=c-1;CoopDM300Smoke.event(r,()->t.activate());Fire fire=(Fire)cloud(r,"fire");
            until(r,fire);long seed=56789L;
            int lo=4+com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth(),hi=12+3*com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth(),expected;
            com.watabou.utils.Random.pushGenerator(seed);
            try{expected=Math.max(0,com.watabou.utils.Random.NormalIntRange(lo,hi)-enemy.drRoll());}
            finally{com.watabou.utils.Random.popGenerator();}
            int hp=enemy.HP;
            com.watabou.utils.Random.pushGenerator(seed);
            try{check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual original deterministic native flame actor");}
            finally{com.watabou.utils.Random.popGenerator();}
            check(expected>0&&hp-enemy.HP==expected&&r.floor.heaps.get(c)==null&&heap.items.isEmpty()&&h.HP==1000&&p.HP==1000,
                    "exact original one RNG roll / original DR, two-unit ground stack explodes only once");
        }
        private static void blocked(CoopGeneratedRun r,int seat,boolean variant)throws Exception{
            int c=prepare(r,seat,false),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(c-w);
            Heap heap=dropBomb(r,c,variant);com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)heap.peek();
            natural(r,seat,c,"fire");Fire fire=(Fire)cloud(r,"fire");
            Item bottle=null;Heap dangerous=null;
            if(!variant){
                // A genuine later physical heap change after pressure; a
                // one-time landing check would miss this volatile callback.
                bottle=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame();dangerous=r.floor.drop(bottle,c+1);
            }
            until(r,fire);int hp=h.HP,peer=p.HP,eh=enemy.HP;
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&r.floor.heaps.get(c)==heap&&heap.items.contains(bomb)&&bomb.fuse==null
                    &&h.HP==hp&&p.HP==peer&&enemy.HP==eh,"actual dynamic unsafe/unknown bomb callback refused without physical mutation or blast damage");
            if(variant)return;
            check(dangerous.items.contains(bottle),"actual unsafe late potion remains physical, not a silent destructive callback");
            dangerous.remove(bottle);check(fire.cur[c]>0,"original native flame still has remaining time");
            // At the next actual callback only the safe unchanged physical bomb
            // is committed; no duplicate or invented protective disarming.
            until(r,fire);hp=h.HP;peer=p.HP;eh=enemy.HP;
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&!heap.items.contains(bomb)&&r.floor.heaps.get(c)==null
                    &&h.HP<hp&&p.HP<peer&&enemy.HP<eh,"actual next native safe flame callback consumes original stack once");
        }
        private static void fused(CoopGeneratedRun r,int seat){
            int c=prepare(r,seat,true),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb carried=newBomb();
            check(carried.collect(h.belongings.backpack),"actual physical bomb inventory");
            act(r,h,Kind.THROW_BOMB,handle(r,h,carried),c,true);Heap heap=r.floor.heaps.get(c);
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb physical=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)heap.peek();
            check(physical.fuse instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse,"actual existing independent native owned fuse");
            Actor fuse=physical.fuse;float deadline=Actor.absoluteTime()+fuse.cooldown();
            Trap trap=new BurningTrap();trap.pos=c+1;CoopDM300Smoke.event(r,()->trap.activate());Fire fire=(Fire)cloud(r,"fire");
            until(r,fire);check(Actor.absoluteTime()<deadline,"actual flame precedes original fuse");
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&r.floor.heaps.get(c)==heap&&heap.items.contains(physical)
                    &&physical.fuse==fuse&&Actor.findById(fuse.id())==fuse&&Math.abs(Actor.absoluteTime()+fuse.cooldown()-deadline)<.001f,
                    "unsupported active fuse remains genuinely independent and unchanged by new unlit ignition path");
            until(r,fuse);check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&r.floor.heaps.get(c)==null&&physical.fuse==null&&Actor.findById(fuse.id())==null,
                    "actual native original owned fuse later resolves precisely once");
        }
        private static void save(CoopGeneratedRun r,int c,String path)throws Exception{
            Fire fire=(Fire)cloud(r,"fire");try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("fire_bomb_cell",c);b.put("fire_bomb_actor",fire.id());b.put("fire_bomb_deadline",Actor.absoluteTime()+fire.cooldown());room.write(b);
            }
        }
        private static void warBombProtection()throws Exception{
            // Same original generated War Knight arena entry used by the
            // native War smoke, not a fake protection buff or mocked predicate.
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed=123456789L;com.shatteredpixel.shatteredpixeldungeon.Dungeon.daily=com.shatteredpixel.shatteredpixeldungeon.Dungeon.dailyReplay=false;com.shatteredpixel.shatteredpixeldungeon.Dungeon.customSeedText="";
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.init();com.watabou.utils.Random.initCoopBase();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=1;int target=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual native War floor selection");com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=target;
            Hero mate=new Hero();mate.enableIndependentQuickSlots();mate.live();com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(mate,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(mate);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)com.shatteredpixel.shatteredpixeldungeon.Dungeon.newLevel();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.installCoopInitialLevel(tower);Hero h=com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;int spawn=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=h.pos+k;if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}}
            check(spawn>=0,"actual original entrance companion cell");mate.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,h,mate,spawn)){
                int arena=-1;for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"actual original open War arena");h.pos=arena;tower.occupyCell(h);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"actual original War preparation");Char boss=battle.liveOwner();
                check(boss!=null&&Actor.findById(boss.id())==boss,"actual original registered boss");


                Char[] protectedActors={h,mate,boss};int[] hp={h.HP,mate.HP,boss.HP};
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);CoopFloorDriver driver=new CoopFloorDriver(party);long seq=0;
                for(Char targetActor:protectedActors){
                    for(Char actor:protectedActors)check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(actor),"actual original War preparation lease");
                    int center=targetActor.pos;
                    check(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopBlastAllowed(center),"actual safe native blast in original War arena");
                    com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=newBomb();bomb.quantity(2);
                    Heap heap=tower.drop(bomb,center);check(heap.items.contains(bomb),"actual physical protected arena ground bomb");
                    boolean[] called={false};Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                        Trap trap=new BurningTrap();trap.pos=center;trap.activate();called[0]=true;Actor.remove(this);return true;
                    }};Actor.addDelayed(event,0);
                    // The real due VFX event and blob are both scheduled by
                    // the same authority, not invoked outside their clock.
                    for(int i=0;Actor.findById(event.id())==event;i++){
                        check(i<1000,"actual arena VFX actor due");Actor due=driver.due();
                        if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)party.inputs().submit(party.slotOf((Hero)due),++seq,party.inputs().epoch(),Kind.WAIT,-1,0);
                        check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual original arena preparation clock");
                    }
                    check(called[0],"actual native scheduled original flame callback");
                    Blob fire=tower.blobs.get(Fire.class);check(fire!=null&&fire.cur[center]>0,"actual original typed arena fire");
                    for(int i=0;driver.due()!=fire;i++){
                        check(i<1000,"actual protected arena Fire due");Actor due=driver.due();
                        if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)party.inputs().submit(party.slotOf((Hero)due),++seq,party.inputs().epoch(),Kind.WAIT,-1,0);
                        check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual arena preparation clock");
                    }
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&!heap.items.contains(bomb)&&bomb.fuse==null,"actual original protected arena ground explosion");
                    for(int j=0;j<protectedActors.length;j++)check(protectedActors[j].HP==hp[j]&&protectedActors[j].buff(Paralysis.class)==null
                            &&protectedActors[j].buff(Burning.class)==null&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(protectedActors[j]),
                            "actual native protected hero and boss receive neither blast damage nor Shock/Burning");
                }
            }
            System.out.println("PASS actual War arena ordinary ground bombs affect no protected native hero or boss");
        }

        private static com.badlogic.gdx.utils.JsonValue blastFrame(ReclaimDartSmoke.DartClient client,long after,int[] ids){
            for(com.badlogic.gdx.utils.JsonValue f:client.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after){
                com.badlogic.gdx.utils.JsonValue h=client.actor(f,ids[1]),p=client.actor(f,ids[2]);
                if(h!=null&&p!=null&&h.getInt("hp")<1000&&p.getInt("hp")<1000)return f;
            }return null;
        }
        private static void tcp(int seat)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fire-bomb-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int c=prepare(r,seat,false);Heap heap=dropBomb(r,c,false);Item bomb=heap.peek();int loc=c-1;
                    Trap t=new BurningTrap();Level.set(loc,Terrain.SECRET_TRAP);r.floor.setTrap(t,loc).hide();r.party.refreshVision();
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];fixture[0]=loc;fixture[1]=h.id();fixture[2]=p.id();
                    ready.countDown();server.serve(r);
                    check(h.pos==loc&&h.HP<1000&&p.HP<1000&&r.floor.heaps.get(c)==null&&!heap.items.contains(bomb),"actual authority same ground stack gone and both damaged");
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"actual-native-ground-bomb-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient d=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->ReclaimRimeSmoke.quietBoundary(a,b,fixture)&&d.frame().getInt("dueSlot")==seat);
                    long seq=d.client.submit(Kind.CELL,fixture[0],0);
                    ReclaimDartSmoke.await(a,b,()->d.ack(seq)&&NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launch=NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1]);long rev=launch.getLong("revision");
                    check(d.actor(launch,fixture[1]).getInt("hp")==1000&&d.actor(launch,fixture[2]).getInt("hp")==1000,"actual pressure has not yet exploded bomb");
                    for(int i=0;blastFrame(d,rev,fixture)==null;i++){
                        check(i<15,"actual same delayed original ground blast on both seats");
                        ReclaimDartSmoke.await(a,b,()->blastFrame(d,rev,fixture)!=null||ReclaimRimeSmoke.quietBoundary(a,b,fixture));
                        if(blastFrame(d,rev,fixture)!=null)break;
                        ReclaimDartSmoke.DartClient active=a.frame().getInt("dueSlot")==0?a:b;long previous=a.frame().getLong("revision");
                        long wait=active.client.submit(Kind.WAIT,-1,0);
                        ReclaimDartSmoke.await(a,b,()->active.ack(wait)&&(a.frame().getLong("revision")>previous||blastFrame(d,rev,fixture)!=null));
                    }
                    com.badlogic.gdx.utils.JsonValue f=blastFrame(d,rev,fixture);long at=f.getLong("revision");ReclaimDartSmoke.await(a,b,()->other.revision(at)!=null);
                    for(ReclaimDartSmoke.DartClient client:new ReclaimDartSmoke.DartClient[]{a,b}){
                        for(int id:new int[]{fixture[1],fixture[2]}){
                            com.badlogic.gdx.utils.JsonValue row=client.actor(client.revision(at),id);
                            int loss=1000-row.getInt("hp");
                            check(loss>=4&&loss<=15&&row.getInt("hp")==d.actor(f,id).getInt("hp")&&!NaturalStatusLandingSmoke.wireStatus(row,"Paralysis"),
                                    "actual original depth-one unowned blast range/no false Shock, same exact TCP revision on both sockets");
                        }
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());check(!auth.isAlive(),"actual authority retired");
        }
        public static void main(String[] args)throws Exception{
            if(args[0].equals("war")){
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fire-bomb-war-"),"0.3.2fix1",1006);
                warBombProtection();return;
            }
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            if(mode.equals("tcp")){tcp(seat);System.out.println("PASS actual native ground blast TCP "+seat);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fire-bomb-"),"0.3.2fix1",1006);
            if(mode.equals("read")||mode.equals("read-owned")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    com.watabou.utils.Bundle b=room.read();int c=b.getInt("fire_bomb_cell");Fire fire=(Fire)cloud(r,"fire");
                    check(fire.id()==b.getInt("fire_bomb_actor")&&Math.abs(Actor.absoluteTime()+fire.cooldown()-b.getFloat("fire_bomb_deadline"))<.001f,"actual original pending native Fire actor exact fresh JVM deadline");
                    if(mode.equals("read-owned"))ownedProof(r,seat,c,true);else naturalProof(r,seat,c,"fire",false);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("owned")||mode.equals("ff")){boolean ff=mode.equals("ff");ownedProof(r,seat,ownedPrepare(r,seat,ff),ff);}
                else if(mode.equals("write-owned"))save(r,ownedPrepare(r,seat,true),args[2]);
                else if(mode.equals("exact"))exact(r,seat);
                else if(mode.equals("blocked")||mode.equals("variant"))blocked(r,seat,mode.equals("variant"));
                else if(mode.equals("fused"))fused(r,seat);
                else{String type=mode.equals("cursed")||mode.equals("inferno")?mode:"fire";int c=prepare(r,seat,false);dropBomb(r,c,false);natural(r,seat,c,type);
                    if(mode.equals("write"))save(r,c,args[2]);else naturalProof(r,seat,c,type,mode.equals("downed"));}
            }
            System.out.println("PASS actual native ground ignition "+seat+" "+mode);
        }
    }

    /** Actual natural original four fire-family landings and their delayed typed actors. */
    public static final class NaturalFireLandingSmoke {
        private static boolean cursed(String t){return t.equals("cursefire")||t.equals("soulfire");}
        private static Trap trap(String t){switch(t){
            case "blaze":return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap();
            case "inferno":return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.InfernalTrap();
            case "cursefire":return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursedFlameTrap();
            case "soulfire":return new com.shatteredpixel.shatteredpixeldungeon.levels.traps.SoulScorchTrap();
            default:throw new AssertionError(t);
        }}
        private static Blob cloud(CoopGeneratedRun r,String t){return r.floor.blobs.get(cursed(t)?NativeFireBombSmoke.CURSED:t.equals("inferno")?NativeFireBombSmoke.INFERNO:Fire.class);}
        private static Buff status(Char ch,String t){return cursed(t)?ch.buff(CursedBurning.class):ch.buff(Burning.class);}
        private static Hero owner(Blob b,int c){return b instanceof Fire?((Fire)b).provenOwnerAt(c):b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno?((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno)b).provenOwnerAt(c):((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame)b).provenOwnerAt(c);}
        private static void unowned(Blob b){for(int i=0;i<b.cur.length;i++)if(b.cur[i]>0)check(owner(b,i)==null,"actual natural fire cell has no personal source");}
        private static void statusProof(Char ch,String t){Buff s=status(ch,t);check(s!=null&&((Char.DeathAttribution)s).responsibleChar(ch)==null,"actual original native environmental damage status unowned");}
        private static void crown(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.upLevel(29);p.upLevel(29);
            int d=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"controlled original crown boss receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),h.pos);r.party.refreshVision();int index=-1;
            for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(seat).visibleHeaps)if(item.cell==h.pos)index=item.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,index,0,true);com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=d;
            check(r.party.crownUnlocked()&&r.party.canChooseArmorAbility(h,1),"physical Crown unlocks original Warrior selection");
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap&&h.belongings.armor instanceof ClassArmor,"actual original native HeroicLeap equipped");
        }
        private static int rescueCenter(CoopGeneratedRun r){
            // Local controlled geometry extends the ordinary blast fixture
            // with a real dry escape corridor, without altering the native
            // spreading actor or editing any existing item/transition.
            CoopTransitionSmoke.clearThreats(r);int w=r.floor.width();
            for(int y=4;y<r.floor.height()-4;y++)for(int x=4;x<w-9;x++){
                int c=x+y*w;boolean safe=true;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=8;dx++){
                    int cell=c+dx+dy*w;
                    if(r.floor.getTransition(cell)!=null||r.floor.heaps.get(cell)!=null||r.floor.plants.get(cell)!=null||r.floor.traps.get(cell)!=null||Actor.findChar(cell)!=null)safe=false;
                }
                if(!safe)continue;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=8;dx++)Level.set(c+dx+dy*w,Terrain.EMPTY);
                Level.set(c+8,Terrain.WALL);Level.set(c+3*w,Terrain.WALL);
                return c;
            }
            throw new AssertionError("no controlled native escape corridor");
        }
        private static int prepare(CoopGeneratedRun r,int seat,String t,boolean wet,boolean rescue,boolean ability){return prepare(r,seat,t,wet,rescue,ability,false);}
        private static int prepare(CoopGeneratedRun r,int seat,String t,boolean wet,boolean rescue,boolean ability,boolean interrupt){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Armor original=h.belongings.armor;
            int c=rescue&&!interrupt?rescueCenter(r):ReclaimExplosiveSmoke.prepare(r,seat),w=r.floor.width();
            if(ability||rescue){h.belongings.armor=original;crown(r,seat);h.HP=h.HT=p.HP=p.HT=1000;((ClassArmor)h.belongings.armor).charge=100;p.belongings.armor=null;}
            CoopFirstShopSmoke.moveFixture(r,h,ability?c-2:c-1);CoopFirstShopSmoke.moveFixture(r,p,rescue?c+(interrupt?3:7)+w:c+w);
            ReclaimExplosiveSmoke.rat(r,c-w);
            Level.set(c-w-1,Terrain.WALL);Level.set(c+1,Terrain.GRASS);Level.set(c+w+1,Terrain.WATER);
            if(wet)Level.set(c+w,Terrain.WATER);
            for(Hero owner:r.party.heroes()){owner.talents.get(0).put(Talent.BONE_FIRE,1);check(owner.pointsNegative(Talent.BONE_FIRE)>0,"actual personal BONE_FIRE fixture rank");}
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),c+1);
            r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),c+1);
            r.floor.drop(new ScrollOfIdentify(),c+w-1);
            r.floor.drop(new Shortsword(),c-w+1);
            Heap chest=r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),c+w+1);chest.type=Heap.Type.CHEST;
            if(rescue){com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();potion.identify(false);check(potion.collect(p.belongings.backpack),"actual personal known rescue potion");}
            Trap trap=trap(t);Level.set(c,ability?Terrain.TRAP:Terrain.SECRET_TRAP);r.floor.setTrap(trap,c);if(ability)trap.reveal();else trap.hide();
            r.party.refreshVision();ReclaimGeoSmoke.ownerBoundary(r,h);return c;
        }
        private static void initial(CoopGeneratedRun r,int c,String t,boolean wet){
            Blob b=cloud(r,t);int w=r.floor.width();
            check(b!=null&&Actor.findById(b.id())==b&&b.cur[c]>0&&b.cur[c-w-1]==0,"actual original typed actor/blocked solid cell");
            if(t.equals("inferno")){
                check(b.volume==1080&&b.cur[c]==240&&b.cur[c+w]==120&&b.cur[c+2]==0,"actual native Infernal mass redirected from solid corner into center");
            }else if(t.equals("blaze")){
                check(b.cur[c]==5&&b.cur[c+2]==5&&b.cur[c+3]==0&&b.cur[c+w+1]==1&&b.cur[c+w]==(wet?1:5)
                        &&b.cur[c-2*w-2]==0,"actual original wide blazing geometry, reduced water mass and blocked corner");
                int total=0;for(int i:b.cur)total+=i;check(total==b.volume&&b.volume==(wet?107:111),"actual exact native open cell volumes");
            }else{
                int duration=t.equals("cursefire")?2:5;
                check(b.cur[c]==duration&&b.cur[c+w+1]==duration&&b.cur[c+w]==duration&&b.cur[c+2]==(t.equals("cursefire")?0:5)
                        &&b.cur[c+3]==0&&b.volume==(t.equals("cursefire")?16:115),"actual original small/large cursed flame footprint and water unaffected");
            }
            unowned(b);
        }
        private static void step(CoopGeneratedRun r,int seat,int c,String t,boolean wet,boolean ability){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int peer=p.pos;
            check(CoopFloorDriver.safeAbilityLanding(h,c),"actual exact audited native fire trap is legal before time");
            if(ability){
                ClassArmor armor=(ClassArmor)h.belongings.armor;float charge=armor.charge,cost=h.armorAbility.chargeUse(h),time=Actor.absoluteTime()+h.cooldown();
                check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap.canAimForCoop(h,c),"actual original leap can aim at newly supported natural trap");
                act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,true);
                check(Math.abs(armor.charge-(charge-cost))<.001f&&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.001f,"original actual HeroicLeap charge and native time");
            }else{
                long spend=h.actionSpendCount();float end=Actor.absoluteTime()+h.cooldown()+1/h.speed();
                CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.actionSpendCount()==spend+1&&Math.abs(Actor.absoluteTime()+h.cooldown()-end)<.001f,"actual hidden native ordinary fire step exact personal time");
            }
            check(h.pos==c&&p.pos==peer&&!r.floor.traps.get(c).active&&r.floor.traps.get(c).visible&&h.HP==1000&&p.HP==1000&&status(h,t)==null,
                    "actual original pressure reveals/disarms and seeds, neither inline damage nor companion move");
            initial(r,c,t,wet);
        }
        private static void ground(CoopGeneratedRun r,int c,String t){
            int w=r.floor.width();Heap meat=r.floor.heaps.get(c+1),weapon=r.floor.heaps.get(c-w+1),chest=r.floor.heaps.get(c+w+1);
            check(meat!=null&&meat.peek().getClass()==(cursed(t)?com.shatteredpixel.shatteredpixeldungeon.items.food.SoulRoastMeat.class:com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat.class)
                    &&r.floor.heaps.get(c+w-1)==null&&weapon!=null&&weapon.peek() instanceof Shortsword
                    &&chest!=null&&chest.type==Heap.Type.CHEST&&chest.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat
                    &&r.floor.plants.get(c+1)==null,"actual native meat cooking, scroll loss, weapon/chest preserved and original plant wither");
        }
        private static void finish(CoopGeneratedRun r,int seat,int c,String t,boolean wet){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(c-r.floor.width());Blob b=cloud(r,t);
            long a=ReclaimExplosiveSmoke.dealt(r,seat),other=ReclaimExplosiveSmoke.dealt(r,1-seat);int initial=b.cur[c];
            NativeFireBombSmoke.until(r,b);float end=Actor.absoluteTime()+b.cooldown()+1;
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Math.abs(Actor.absoluteTime()+b.cooldown()-end)<.001f,"actual original typed native clock");
            statusProof(h,t);statusProof(p,t);statusProof(enemy,t);ground(r,c,t);unowned(b);
            if(t.equals("blaze"))check(b.cur[c]==initial-1,"natural fire decays despite either player's BONE_FIRE talent");
            if(t.equals("inferno"))check(r.floor.map[c+1]==Terrain.EMBERS,"native inferno destroys combustible terrain on original first tick");
            if(cursed(t))check(h.HP<1000&&p.HP<1000&&enemy.HP<1000,"actual native cursed immediate damage to both including water");
            else check(h.HP==1000&&p.HP==1000&&enemy.HP==1000,"original standard fire only attaches damage-over-time on first field tick");
            if(wet&&!cursed(t)){
                // Normal fire's first periodic hit exists even in water;
                // the actual next periodic actor uses its original acted
                // state and extinguishes on water (inferno can reignite).
                Buff burn=p.buff(Burning.class);NativeFireBombSmoke.until(r,burn);check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&p.HP<1000,"actual ordinary first Burning tick on water");
                int hp=p.HP;
                // The original Hero/terrain actor can detach Burning before
                // its next own turn. The old Actor must not be waited on
                // after removal; Inferno can genuinely reignite a new one.
                for(int i=0;Actor.findById(burn.id())==burn;i++){check(i<1000,"actual ordinary water lifetime");CoopWandAreaSmoke.next(r);}
                check(r.floor.water[p.pos]&&p.buff(CursedBurning.class)==null&&(!t.equals("blaze")||p.buff(Burning.class)==null&&p.HP==hp),
                        "actual original ordinary wet fire actor extinguishes; sustained Inferno may apply a new actor");
            }
            for(int i=0;i<1000&&!(h.HP<1000&&p.HP<1000&&enemy.HP<1000);i++){check(i<999,"actual later personal burning damage");CoopWandAreaSmoke.next(r);}
            check(h.HP<1000&&p.HP<1000&&enemy.HP<1000&&ReclaimExplosiveSmoke.dealt(r,seat)==a&&ReclaimExplosiveSmoke.dealt(r,1-seat)==other&&!r.party.friendlyFire(),
                    "actual natural delayed environmental damage affects both seats regardless FF, never falsely credited");
        }
        private static int countPotion(Hero h){int n=0;for(Item i:h.belongings.backpack)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing)n+=i.quantity();return n;}
        private static void rescue(CoopGeneratedRun r,int seat,int c,String t,boolean interrupt){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Blob b=cloud(r,t);
            NativeFireBombSmoke.until(r,b);check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"original natural fire first field tick");statusProof(h,t);
            int escape=c+(interrupt?3:7);check(b.cur[escape]==0&&b.cur[p.pos]==0,"actual outside original fire geometry for safe rescue");
            check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap.canAimForCoop(h,escape),"actual native escape leap from field");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,escape,0,true);check(h.pos==escape&&p.pos==escape+r.floor.width(),"actual native leap away from hazard, teammate remains safe");
            Buff effect=status(h,t);statusProof(h,t);
            // Make the already genuinely afflicted hero vulnerable, not
            // artificially dead. Its original scheduled effect must down it.
            h.HP=1;int peerHp=p.HP,potions=countPotion(p);NativeFireBombSmoke.until(r,effect);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.HP==0&&r.party.life(seat)==CoopParty.Life.DOWNED&&p.HP==peerHp,
                    "actual original periodic fire lethally downs only its target; no global failure");
            float death=Actor.absoluteTime();check(Math.abs(r.party.deadline(seat)-death-CoopParty.BLEEDOUT_TIME)<.001f&&Actor.findChar(escape)==h,"actual original physical downed body and exact rescue window");
            act(r,p,Kind.RESCUE,h.id(),0,true);check(r.party.rescue()!=null,"actual native team rescue channel");
            for(int i=0;r.party.rescue()!=null;i++){check(i<1000,"actual scheduled rescue completion");CoopWandAreaSmoke.next(r);}
            if(interrupt){
                check(t.equals("inferno")&&r.party.life(seat)==CoopParty.Life.DOWNED&&h.HP==0&&countPotion(p)==potions&&p.HP<peerHp
                        &&p.pos==escape+r.floor.width()&&h.pos==escape&&Math.abs(r.party.deadline(seat)-death-CoopParty.BLEEDOUT_TIME)<.001f,"actual original spreading inferno harms rescuer and cancels channel without using potion or resetting deadline");
                return;
            }
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.HP==(int)Math.ceil(h.HT*.35)&&countPotion(p)==potions-1&&p.HP==peerHp
                    &&p.pos==escape+r.floor.width()&&h.pos==escape&&r.party.deadline(seat)==-1,"actual one physical potion rescue at native 35%, both stay in place, timer removed: life="+r.party.life(seat)+" hp="+h.HP+"/"+h.HT+" potion="+countPotion(p)+"/"+potions+" peerHp="+p.HP+"/"+peerHp+" pos="+h.pos+","+p.pos+" escape="+escape+" expiry="+r.party.deadline(seat));
            // The original recovered actor may still carry its genuine
            // paused environmental debuff; it must regain native agency.
            act(r,h,Kind.CELL,escape-1,0,true);check(h.pos==escape-1&&h.isAlive()&&r.party.life(seat)==CoopParty.Life.ACTIVE,"actual rescued hero can act on original shared floor");
        }
        private static void bomb(CoopGeneratedRun r,int seat,String type){
            int c=NativeFireBombSmoke.prepare(r,seat,false),loc=c-1;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            NativeFireBombSmoke.dropBomb(r,c,false);Trap t=trap(type);
            Level.set(loc,Terrain.SECRET_TRAP);r.floor.setTrap(t,loc).hide();r.party.refreshVision();
            ReclaimGeoSmoke.ownerBoundary(r,h);int peer=p.pos;long spent=h.actionSpendCount();float time=Actor.absoluteTime()+h.cooldown()+1/h.speed();
            CoopTransitionSmoke.submit(r,seat,Kind.CELL,loc);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.pos==loc&&p.pos==peer&&h.actionSpendCount()==spent+1
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.001f&&!t.active&&t.visible&&h.HP==1000&&p.HP==1000
                    &&cloud(r,type)!=null&&cloud(r,type).cur[c]>0,"actual newly supported hidden physical trap step seeds ordinary bomb's delayed flame, not early damage");
            NativeFireBombSmoke.naturalProof(r,seat,c,cursed(type)?"cursed":type.equals("inferno")?"inferno":"fire",false);
        }
        private static void save(CoopGeneratedRun r,int c,String type,String path)throws Exception{
            Blob b=cloud(r,type);try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle root=r.checkpoint();root.put("natural_fire_cell",c);root.put("natural_fire_actor",b.id());root.put("natural_fire_grid",b.cur.clone());root.put("natural_fire_deadline",Actor.absoluteTime()+b.cooldown());room.write(root);
            }
        }

        private static void warFireProtection(String type)throws Exception{
            // Same original generated War Knight arena entry used by the
            // native War smoke, not a fake protection buff or mocked predicate.
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed=123456789L;com.shatteredpixel.shatteredpixeldungeon.Dungeon.daily=com.shatteredpixel.shatteredpixeldungeon.Dungeon.dailyReplay=false;com.shatteredpixel.shatteredpixeldungeon.Dungeon.customSeedText="";
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.init();com.watabou.utils.Random.initCoopBase();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=1;int target=com.shatteredpixel.shatteredpixeldungeon.Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual native War floor selection");com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=target;
            Hero mate=new Hero();mate.enableIndependentQuickSlots();mate.live();com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(mate,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(mate);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)com.shatteredpixel.shatteredpixeldungeon.Dungeon.newLevel();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.installCoopInitialLevel(tower);Hero h=com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;int spawn=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=h.pos+k;if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}}
            check(spawn>=0,"actual original entrance companion cell");mate.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,h,mate,spawn)){
                int arena=-1;for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"actual original open War arena");h.pos=arena;tower.occupyCell(h);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"actual original War preparation");Char boss=battle.liveOwner();
                check(boss!=null&&Actor.findById(boss.id())==boss,"actual original registered boss");

                Char[] protectedActors={h,mate,boss};int[] hp={h.HP,mate.HP,boss.HP};
                for(Char ch:protectedActors)check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch),"actual native War lease before native fire hazard");
                boolean[] seeded={false};Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                    for(Char ch:protectedActors){
                        Trap trap=trap(type);trap.pos=ch.pos;trap.activate();
                    }
                    seeded[0]=true;Actor.remove(this);return true;
                }};Actor.addDelayed(event,0);
                check(Actor.earliestScheduledActor()==event&&Actor.runCoopEvent(event)&&seeded[0],"actual scheduled native flame trap event");
                Blob field=tower.blobs.get(cursed(type)?NativeFireBombSmoke.CURSED:type.equals("inferno")?NativeFireBombSmoke.INFERNO:Fire.class);
                check(field!=null&&Actor.findById(field.id())==field,"actual original typed flame actor in sealed preparation arena");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);CoopFloorDriver driver=new CoopFloorDriver(party);
                int ticks=0;long sequence=Math.max(party.inputs().lastSequence(0),party.inputs().lastSequence(1));
                for(int i=0;ticks<2;i++){
                    check(i<1000,"actual scheduled protected arena fire becomes due");Actor due=driver.due();if(due==field)ticks++;
                    if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                        check(party.inputs().submit(party.slotOf((Hero)due),++sequence,party.inputs().epoch(),Kind.WAIT,-1,0),"actual native arena wait accepted");
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native protected arena fire scheduler advances");
                    for(int j=0;j<protectedActors.length;j++)check(protectedActors[j].HP==hp[j]&&status(protectedActors[j],type)==null
                            &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(protectedActors[j]),"actual native War protected hero and boss no damage or fire status");
                }
            }
            System.out.println("PASS actual original War arena native fire protection "+type);
        }

        private static void tcp(int seat,String type)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-fire-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int c=prepare(r,seat,type,false,false,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];fixture[0]=c;fixture[1]=h.id();fixture[2]=p.id();int peer=p.pos;
                    ready.countDown();server.serve(r);
                    check(h.pos==c&&h.HP<1000&&p.HP<1000&&p.pos==peer&&!r.floor.traps.get(c).active,"actual authority both environmental victims and unchanged peer location");
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"actual-native-fire-landing-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient d=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->ReclaimRimeSmoke.quietBoundary(a,b,fixture)&&d.frame().getInt("dueSlot")==seat);
                    long seq=d.client.submit(Kind.CELL,fixture[0],0);
                    ReclaimDartSmoke.await(a,b,()->d.ack(seq)&&NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launch=NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1]);long rev=launch.getLong("revision");
                    check(d.actor(launch,fixture[1]).getInt("hp")==1000&&d.actor(launch,fixture[2]).getInt("hp")==1000,"actual original natural trap seed before delayed damage");
                    for(int i=0;NativeFireBombSmoke.blastFrame(d,rev,fixture)==null;i++){
                        check(i<30,"actual original delayed environmental fire damage both TCP seats");
                        ReclaimDartSmoke.await(a,b,()->NativeFireBombSmoke.blastFrame(d,rev,fixture)!=null||ReclaimRimeSmoke.quietBoundary(a,b,fixture));
                        if(NativeFireBombSmoke.blastFrame(d,rev,fixture)!=null)break;
                        ReclaimDartSmoke.DartClient active=a.frame().getInt("dueSlot")==0?a:b;long previous=a.frame().getLong("revision");
                        long wait=active.client.submit(Kind.WAIT,-1,0);
                        ReclaimDartSmoke.await(a,b,()->active.ack(wait)&&(a.frame().getLong("revision")>previous||NativeFireBombSmoke.blastFrame(d,rev,fixture)!=null));
                    }
                    com.badlogic.gdx.utils.JsonValue f=NativeFireBombSmoke.blastFrame(d,rev,fixture);long at=f.getLong("revision");ReclaimDartSmoke.await(a,b,()->other.revision(at)!=null);
                    for(ReclaimDartSmoke.DartClient client:new ReclaimDartSmoke.DartClient[]{a,b})for(int id:new int[]{fixture[1],fixture[2]}){
                        com.badlogic.gdx.utils.JsonValue row=client.actor(client.revision(at),id);
                        check(row.getInt("hp")==d.actor(f,id).getInt("hp")&&row.getInt("hp")<1000
                                &&NaturalStatusLandingSmoke.wireStatus(row,cursed(type)?"CursedBurning":"Burning"),
                                "both sockets share exact actual native damage/buff revision");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());check(!auth.isAlive(),"actual authority retired");
        }
        public static void main(String[] args)throws Exception{
            if(args[0].equals("war")){
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-fire-war-"),"0.3.2fix1",1006);
                warFireProtection(args[1]);return;
            }
            int seat=Integer.parseInt(args[0]);String type=args[1],mode=args[2];
            if(mode.equals("tcp")){tcp(seat,type);System.out.println("PASS actual natural fire TCP "+seat+" "+type);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-fire-landing-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    com.watabou.utils.Bundle root=room.read();int c=root.getInt("natural_fire_cell");Blob b=cloud(r,type);
                    check(b.id()==root.getInt("natural_fire_actor")&&java.util.Arrays.equals(b.cur,root.getIntArray("natural_fire_grid"))&&Math.abs(Actor.absoluteTime()+b.cooldown()-root.getFloat("natural_fire_deadline"))<.001f,"actual original typed natural fire exact grid, actor clock and identity restored");
                    finish(r,seat,c,type,false);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,mode.equals("ability")||mode.equals("rescue")||mode.equals("interrupt")?HeroClass.WARRIOR:HeroClass.MAGE)){
                if(mode.equals("bomb"))bomb(r,seat,type);else{
                boolean wet=mode.equals("wet"),ability=mode.equals("ability"),interrupt=mode.equals("interrupt"),rescue=mode.equals("rescue")||interrupt;int c=prepare(r,seat,type,wet,rescue,ability,interrupt);
                step(r,seat,c,type,wet,ability);
                if(mode.equals("write"))save(r,c,type,args[3]);else if(rescue)rescue(r,seat,c,type,interrupt);else finish(r,seat,c,type,wet);
                }
            }
            System.out.println("PASS actual natural fire "+seat+" "+type+" "+mode);
        }
    }

    /** Published scoped native ReclaimTrap action, rather than the closed
     * diagnostic THROW_ITEM route. Fixture positions and threats only. */
    public static final class ReclaimSpellActorSmoke {
        static ReclaimTrap spell(Hero h){return h.belongings.getItem(ReclaimTrap.class);}
        static void cast(CoopGeneratedRun r,Hero h,int id,int cell,boolean valid,int ticks){
            for(int i=0;r.driver.due()!=h||r.driver.recovery(r.party.slotOf(h))!=null;i++){
                check(i<1000,"native recovery boundary");Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            float time=Actor.absoluteTime()+h.cooldown(),pt=Actor.absoluteTime()+p.cooldown();
            long spent=h.actionSpendCount();
            CoopItemTransferSmoke.act(r,h,Kind.RECLAIM_TRAP,id,cell,valid);
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-time-ticks)<.001f
                    &&Math.abs(Actor.absoluteTime()+p.cooldown()-pt)<.001f
                    &&h.actionSpendCount()-spent==ticks,"actual personal native "+ticks+" tick spell time");
        }
        public static int prepare(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r);
            for(int j=0;j<2;j++){
                Hero h=r.party.heroes()[j];int pos=c+(j==seat?-2:2),loc=c+(j==seat?-1:1);
                CoopFirstShopSmoke.moveFixture(r,h,pos);
                ReclaimTrap item=new ReclaimTrap();item.quantity(2);
                check(item.collect(h.belongings.backpack),"native physical spell stack");
                Trap t=j==seat?new GrippingTrap():new WeakeningTrap();
                Level.set(loc,Terrain.TRAP);r.floor.setTrap(t,loc).reveal();
            }
            r.party.refreshVision();return c;
        }
        public static int networkRat(CoopGeneratedRun r,int c){return CoopWandAreaSmoke.rat(r,c,100,100).id();}
        static void privacy(CoopGeneratedRun r,int seat,Class<? extends Trap> type){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ReclaimTrap i=spell(h);CoopWorldJournal.Frame f=r.driver.journal().snapshot(seat);
            check(i.coopStoredFor(h)==type&&i.coopStoredFor(p)==null,"physical owner-only native storage");
            boolean found=false;
            for(CoopWorldJournal.InventoryItem row:f.inventory)if(row.knownType.equals("ReclaimTrap")){
                found=true;check(row.reclaimTrapAllowed&&row.reclaimTrapStoredName.equals(i.coopStoredName(h))
                        &&row.reclaimTrapStoredName.isEmpty()==(type==null)&&row.quantity==i.quantity(),
                        "exact owner-private native stored display and physical qty");
                if(type!=null)check(row.displayName.contains(row.reclaimTrapStoredName),"private stored label");
            }
            check(found,"native private spell projection");
            for(CoopWorldJournal.Entity e:f.entities)check(!e.buffs.contains("ReclaimedTrap"),"no public stored buff leak");
        }
        static void store(CoopGeneratedRun r,int seat,int c){
            for(int n=0;n<2;n++){
                int s=n==0?seat:1-seat;Hero h=r.party.heroes()[s],p=r.party.heroes()[1-s];
                ReclaimTrap i=spell(h);int loc=c+(s==seat?-1:1);
                int id=handle(r,h,i);
                check(!i.coopCanCast(p,loc),"foreign physical item never selectable");
                cast(r,h,handle(r,p,spell(p)),loc,false,0);
                Trap t=r.floor.traps.get(loc);Level.set(loc,Terrain.SECRET_TRAP);t.hide();r.party.refreshVision();
                cast(r,h,id,loc,false,0);
                check(t.active&&i.quantity()==2&&i.coopStoredFor(h)==null,"hidden trap no side effect");
                Level.set(loc,Terrain.TRAP);t.reveal();r.party.refreshVision();
                cast(r,h,id,loc,true,2);
                check(!t.active&&r.floor.map[loc]==Terrain.INACTIVE_TRAP&&i.quantity()==2,
                        "original capture disarms and preserves stack");
                privacy(r,s,t.getClass());
            }
            privacy(r,seat,GrippingTrap.class);privacy(r,1-seat,WeakeningTrap.class);
        }
        static void release(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ReclaimTrap i=spell(h),j=spell(p);privacy(r,seat,GrippingTrap.class);privacy(r,1-seat,WeakeningTrap.class);
            Rat rat=CoopWandAreaSmoke.rat(r,c,100,100);
            cast(r,h,handle(r,h,i),c,true,1);
            Bleeding b=rat.buff(Bleeding.class);
            check(b!=null&&b.responsibleChar(rat)==h&&rat.buff(Cripple.class)!=null,"actual native Gripping effect belongs to caster");
            check(i.quantity()==1&&h.buff(ReclaimTrap.ReclaimedTrap.class)==null&&j.quantity()==2
                    &&j.coopStoredFor(p)==WeakeningTrap.class,"only casting seat consumes one");
            cast(r,p,handle(r,p,j),rat.pos,true,1);
            check(rat.buff(Weakness.class)!=null&&j.quantity()==1&&p.buff(ReclaimTrap.ReclaimedTrap.class)==null,
                    "second seat original independent weakness");
            privacy(r,seat,null);privacy(r,1-seat,null);
        }
        static void custody(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ReclaimTrap i=spell(h),j=spell(p);int cell=h.pos;
            CoopEquipmentSmoke.act(r,h,Kind.DROP_ITEM,handle(r,h,i),1,true);
            check(i.quantity()==1&&j.quantity()==2&&i.coopStoredFor(h)==GrippingTrap.class
                    &&j.coopStoredFor(p)==WeakeningTrap.class,"physical drop does not transfer modern personal captured trap");
            CoopFirstShopSmoke.moveFixture(r,h,h.pos-r.floor.width());
            CoopFirstShopSmoke.moveFixture(r,p,cell);r.party.refreshVision();
            int ground=-1;for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(1-seat).visibleHeaps)if(item.cell==cell)ground=item.itemHandle;
            check(ground>0,"actual modern ReclaimTrap physical heap handle");
            CoopEquipmentSmoke.act(r,p,Kind.PICKUP_ITEM,ground,0,true);
            check(i.quantity()==1&&spell(p).quantity()==3&&i.coopStoredFor(h)==GrippingTrap.class
                    &&spell(p).coopStoredFor(p)==WeakeningTrap.class,"actual pickup/merge preserves owner-private captures and four spells");
            privacy(r,seat,GrippingTrap.class);privacy(r,1-seat,WeakeningTrap.class);
        }
        static void safety(CoopGeneratedRun r,int seat,int c,boolean ff){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ReclaimTrap item=spell(h);
            int target=c-1;
            Trap old=r.floor.traps.get(target);r.floor.traps.remove(target);
            Trap unsupported=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.DistortionTrap();
            check(!Trap.coopReclaimTypeSupported(unsupported.getClass()),"actual closed, unsupported native trap type");
            Level.set(target,Terrain.TRAP);r.floor.setTrap(unsupported,target).reveal();r.party.refreshVision();
            cast(r,h,handle(r,h,item),target,false,0);
            check(unsupported.active&&item.quantity()==2&&item.coopStoredFor(h)==null,"unsupported native store is free and atomic");
            r.floor.traps.remove(target);Level.set(target,Terrain.TRAP);r.floor.setTrap(old,target).reveal();
            r.party.refreshVision();
            store(r,seat,c);
            if(ff){
                check(r.party.inputs().submit(0,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"seat0 consent");
                check(!r.party.friendlyFire(),"one seat cannot enable FF");
                check(r.party.inputs().submit(1,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"seat1 consent");
                check(r.party.friendlyFire(),"mutual consent");
            }
            cast(r,h,handle(r,h,item),p.pos,true,1);
            check((p.buff(Cripple.class)!=null)==ff&&(p.buff(Bleeding.class)!=null)==ff&&item.quantity()==1,
                    "actual native peer Cripple/Bleeding follows FF consent");
            if(ff)check(p.buff(Bleeding.class).responsibleChar(p)==h,"native bleed owner seat");
            check(spell(p).coopStoredFor(p)==WeakeningTrap.class,"no target private capture changed");
            // Original save compatibility: an item-embedded pre-3.0 trap
            // is deliberately restored through its real bundle API, not
            // invented as a public action. It may be cast, not traded.
            com.watabou.utils.Bundle legacy=new com.watabou.utils.Bundle();item.storeInBundle(legacy);
            legacy.put("stored_trap",GrippingTrap.class);item.restoreFromBundle(legacy);
            check(!item.coopTransferable()&&item.coopStoredFor(h)==GrippingTrap.class,"real legacy embedded capture");
            CoopEquipmentSmoke.act(r,h,Kind.DROP_ITEM,handle(r,h,item),1,false);
            check(item.quantity()==1&&item.coopStoredFor(h)==GrippingTrap.class&&item.coopStoredFor(p)==null,
                    "legacy physical capture cannot be dropped or disclosed");
            Rat rat=CoopWandAreaSmoke.rat(r,c,100,100);
            cast(r,h,handle(r,h,item),c,true,1);
            check(spell(h)==null&&rat.buff(Bleeding.class)!=null&&rat.buff(Bleeding.class).responsibleChar(rat)==h,
                    "legacy physical stored trap remains natively castable and consumes final item");
        }
        static void recipe(CoopGeneratedRun r,int seat){
            CoopChainsSmoke.AlchemySmoke.fixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=8;
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping scroll=
                    new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping();
            scroll.identify();check(scroll.collect(h.belongings.backpack),"actual mapping scroll");
            com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard shard=
                    new com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard();
            check(shard.collect(h.belongings.backpack),"actual metal shard");
            r.driver.journal().snapshot(seat);
            CoopAlchemy.Plan plan=null;for(CoopAlchemy.Plan a:CoopAlchemy.plans(r.party,h))if(a.recipe.getClass()==ReclaimTrap.Recipe.class)plan=a;
            check(plan!=null&&plan.cost==8,"original recipe with exact cost");
            CoopEquipmentSmoke.act(r,p,Kind.ALCHEMY_PLAN,plan.id,9,false);
            CoopEquipmentSmoke.act(r,h,Kind.ALCHEMY_PLAN,plan.id,9,true);
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy==0&&spell(h)!=null&&spell(h).quantity()==5
                    &&spell(p)==null&&!h.belongings.backpack.contains(scroll)&&!h.belongings.backpack.contains(shard),
                    "original two physical ingredients and 8 shared energy make five private spells");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-spell-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    release(r,seat,r.party.heroes()[seat].pos+2);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("recipe"))recipe(r,seat);
                else{
                    int c=prepare(r,seat);
                    if(mode.equals("safety")||mode.equals("friendly")){safety(r,seat,c,mode.equals("friendly"));System.out.println("PASS published native ReclaimTrap seat="+seat+" mode="+mode);return;}
                    store(r,seat,c);
                    if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){room.write(r.checkpoint());}
                    else if(mode.equals("custody"))custody(r,seat);
                    else release(r,seat,c);
                }
            }
            System.out.println("PASS published native ReclaimTrap seat="+seat+" mode="+mode);
        }
    }


    /** Actual Frost and delayed Rime via normal native movement, not a synthetic cast. */
    public static final class NaturalColdLandingSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard> BLIZZARD=ReclaimRimeSmoke.BLIZZARD;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing> HEAL=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze> OOZE=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse> CLEAN=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse.class;
        private static Blob cold(CoopGeneratedRun r,boolean rime){return r.floor.blobs.get(rime?BLIZZARD:Freezing.class);}
        private static boolean status(Char ch){return ReclaimRimeSmoke.cold(ch);}
        private static boolean wire(com.badlogic.gdx.utils.JsonValue row,boolean rime){return row!=null&&(rime?ReclaimRimeSmoke.cloudStatuses(row):ReclaimRimeSmoke.status(row,"Chill")||ReclaimRimeSmoke.status(row,"Frost"));}
        private static boolean unowned(Blob b,int cell){return b instanceof Freezing?((Freezing)b).provenOwnerAt(cell)==null:BLIZZARD.cast(b).provenOwnerAt(cell)==null;}
        private static void crown(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.upLevel(29);p.upLevel(29);
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"controlled actual native Crown boss receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),h.pos);r.party.refreshVision();int item=-1;
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)if(row.cell==h.pos)item=row.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,item,0,true);com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.crownUnlocked()&&r.party.canChooseArmorAbility(h,1),"actual physical Crown selection");act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap&&h.belongings.armor instanceof ClassArmor,"actual native HeroicLeap selection");((ClassArmor)h.belongings.armor).charge=100;h.HP=h.HT=p.HP=p.HT=100;
        }
        private static int prepare(CoopGeneratedRun r,int seat,boolean rime,boolean ability,boolean enemy){
            int c=ReclaimRimeSmoke.prepare(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];if(ability)crown(r,seat);
            CoopFirstShopSmoke.moveFixture(r,h,c-(ability?2:1));CoopFirstShopSmoke.moveFixture(r,p,c+w);Level.set(c+w,Terrain.WATER);if(enemy)ReclaimExplosiveSmoke.rat(r,c-w);else bee(r,c-w,h);
            Trap t=rime?new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap():new FrostTrap();Level.set(c,ability?Terrain.TRAP:Terrain.SECRET_TRAP);r.floor.setTrap(t,c);if(ability)t.reveal();else t.hide();r.party.refreshVision();ReclaimGeoSmoke.ownerBoundary(r,h);return c;
        }
        private static void frostGeometry(CoopGeneratedRun r,int c){
            Blob b=cold(r,false);check(b instanceof Freezing&&Actor.findById(b.id())==b&&b.volume==460,"actual 23-cell native Frost volume");int w=r.floor.width(),filled=0;
            for(int i=0;i<b.cur.length;i++){boolean inside=Math.abs(i%w-c%w)<=2&&Math.abs(i/w-c/w)<=2&&i!=c+2*w+1&&i!=c-2*w-2;
                check(b.cur[i]==(inside?20:0)&&(!inside||unowned(b,i)),"actual exact original Frost cell "+i);if(inside)filled++;}check(filled==23,"actual two blocked original cells");
        }
        private static void step(CoopGeneratedRun r,int seat,int c,boolean rime,boolean ability){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int peer=p.pos;float time=Actor.absoluteTime()+h.cooldown();check(CoopFloorDriver.safeAbilityLanding(h,c),"actual native cold trap accepted by landing guard");
            if(ability){ClassArmor armor=(ClassArmor)h.belongings.armor;float charge=armor.charge,cost=h.armorAbility.chargeUse(h);check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap.canAimForCoop(h,c),"actual native cold leap aim");act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,true);check(Math.abs(armor.charge-(charge-cost))<.001f&&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.001f,"actual crown charge and one native turn");}
            else{long spent=h.actionSpendCount();float end=time+1/h.speed();CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.actionSpendCount()==spent+1&&Math.abs(Actor.absoluteTime()+h.cooldown()-end)<.001f,"actual hidden native cold pressure exact movement time");}
            Trap t=r.floor.traps.get(c);check(h.pos==c&&p.pos==peer&&h.HP==100&&p.HP==100&&!t.active&&t.visible&&!status(h)&&!status(p),"actual original trap disarms; no inline effect or peer movement");
            if(rime){ReclaimRimeSmoke.noCloud(r);Actor e=ReclaimRimeSmoke.pending(r,null);check(Math.abs(Actor.absoluteTime()+e.cooldown()-time-1)<.001f,"actual ownerless native Rime warning at exact future world time");}
            else{frostGeometry(r,c);Char enemy=Actor.findChar(c-r.floor.width());if(enemy instanceof Rat)check(enemy.buff(Trap.HazardAssistTracker.class)!=null,"actual original native hazard tracker");}
        }
        private static void release(CoopGeneratedRun r,boolean rime,int c){if(rime)ReclaimRimeSmoke.release(r,null,c);else frostGeometry(r,c);}
        private static void finish(CoopGeneratedRun r,int seat,int c,boolean rime){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findChar(c-r.floor.width());int peer=p.pos;release(r,rime,c);Blob b=cold(r,rime);
            Heap meat=r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),c+1);
            if(rime){ReclaimRimeSmoke.next(r,r.floor.blobs.get(ConfusionGas.class));check(h.buff(Vertigo.class)!=null&&p.buff(Vertigo.class)!=null&&enemy.buff(Vertigo.class)!=null,"actual original natural confusion on all three targets");}
            if(!status(h))ReclaimRimeSmoke.next(r,b);
            check(status(h)&&status(p)&&status(enemy)&&h.HP==100&&p.HP==100&&p.pos==peer&&h.pos==c&&!r.party.friendlyFire(),"actual original natural cold applies to both seats, no HP or movement change; FF off irrelevant");
            check(meat.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio,"actual physical native meat freezes once");check(unowned(b,h.pos)&&unowned(b,p.pos),"actual natural typed cloud no player attribution");
            for(int i=0;p.buff(Frost.class)==null;i++){check(i<1000,"actual repeated native cold produces water Frost");CoopWandAreaSmoke.next(r);}check(p.buff(Frost.class)!=null&&p.paralysed>0&&r.floor.water[p.pos],"actual original water Frost action block");
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee bee(CoopGeneratedRun r,int cell,Hero pot){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee b=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee();b.spawn(1);b.HT=100;b.HP=20;b.pos=cell;b.alignment=Char.Alignment.ENEMY;b.setPotInfo(cell,pot);com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(b);Actor.rebaseCoopActor(b,999);
            check(Actor.findChar(cell)==b&&b.potHolderID()==pot.id(),"actual original hostile Bee and pot identity");return b;
        }
        private static Item bottle(String kind){
            if(kind.equals("honey"))return new com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing();if(kind.equals("clean"))return new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing();if(kind.equals("caustic"))return new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew();throw new AssertionError(kind);
        }
        private static void bottles(CoopGeneratedRun r,int seat,int c,boolean rime,String kind,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int w=r.floor.width(),peer=p.pos;release(r,rime,c);com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee b=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee)Actor.findChar(c-w);
            h.HP=p.HP=50;Buff.affect(h,Poison.class).set(10);Buff.affect(p,Poison.class).set(10);Buff.affect(b,Poison.class).set(10);Actor.rebaseCoopActor(h.buff(Poison.class),999);Actor.rebaseCoopActor(p.buff(Poison.class),999);Actor.rebaseCoopActor(b.buff(Poison.class),999);
            Burning pausedBurn=null;if(downed){pausedBurn=Buff.affect(p,Burning.class);pausedBurn.reignite(p);Actor.rebaseCoopActor(pausedBurn,999);p.HP=1;p.damage(1000,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual original downed teammate");}
            float deadline=r.party.deadline(1-seat);Poison paused=p.buff(Poison.class);check(paused!=null,"actual personal status before shatter");
            Item[] bottles={bottle(kind),bottle(kind),bottle(kind)};Heap[] heaps={r.floor.drop(bottles[0],h.pos),r.floor.drop(bottles[1],p.pos),r.floor.drop(bottles[2],b.pos)};
            ReclaimRimeSmoke.next(r,cold(r,rime));for(int i=0;i<bottles.length;i++)check(!heaps[i].items.contains(bottles[i]),"actual original physical ground bottle removed by scheduled cold");
            if(kind.equals("honey")){check(h.buff(HEAL)!=null&&h.buff(Poison.class)==null&&b.buff(HEAL)!=null&&b.buff(Poison.class)==null,"actual original elixir cure/heal on live hero and hostile Bee");check(b.alignment==Char.Alignment.ENEMY&&b.potPos()==c-w&&b.potHolderID()==h.id(),"ownerless honey does not falsely convert hostile Bee");if(!downed)check(p.buff(HEAL)!=null&&p.buff(Poison.class)==null,"actual natural healing other live seat");}
            else if(kind.equals("clean")){check(h.buff(CLEAN)!=null&&h.buff(Poison.class)==null&&b.buff(CLEAN)!=null&&b.buff(Poison.class)==null,"actual native ground Cleansing live hero and opponent");if(!downed)check(p.buff(CLEAN)!=null&&p.buff(Poison.class)==null,"actual native Cleansing other live seat");}
            else{check(h.buff(OOZE)!=null&&b.buff(OOZE)!=null,"actual native ground Caustic live targets");if(!downed)check(p.buff(OOZE)!=null,"actual environmental Caustic other active seat");}
            if(downed)check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&p.HP==0&&p.pos==peer&&r.party.deadline(1-seat)==deadline&&p.buff(Poison.class)==paused&&p.buff(Burning.class)==pausedBurn&&p.buff(HEAL)==null&&p.buff(CLEAN)==null&&p.buff(OOZE)==null&&!status(p),"actual downed body protected from bottle and cold, original paused poison/deadline unchanged");
        }
        private static void inventoryHoney(CoopGeneratedRun r,int seat,int c,boolean rime,boolean down){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];release(r,rime,c);
            Item[] physical={bottle("honey"),bottle("honey")};
            for(int i=0;i<2;i++){
                Hero owner=r.party.heroes()[i];owner.HP=50;
                // Controlled real inventory candidate pool for the native
                // random full-freeze choice, not a synthetic Frost effect.
                for(Item old:owner.belongings.backpack.items.toArray(new Item[0]))
                    if(old instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion||old instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat)old.detachAll(owner.belongings.backpack);
                check(physical[i].collect(owner.belongings.backpack),"actual original private honeyed inventory bottle");
            }
            if(down){p.HP=1;p.damage(1000,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual original downed teammate still owns bottle");}
            for(int i=0;h.belongings.contains(physical[seat])||(!down&&p.belongings.contains(physical[1-seat]));i++){
                check(i<1000,"actual repeated native cold freezes private inventory");CoopWandAreaSmoke.next(r);
            }
            check(h.buff(Frost.class)!=null&&h.buff(HEAL)!=null&&!h.belongings.contains(physical[seat]),"actual native full-freeze consumes exact live owner's one bottle and starts original heal");
            if(!down)check(p.buff(Frost.class)!=null&&p.buff(HEAL)!=null&&!p.belongings.contains(physical[1-seat]),"actual native other live owner's bottle independently frozen");
            else check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&p.HP==0&&p.belongings.contains(physical[1-seat])&&p.buff(HEAL)==null&&p.buff(Frost.class)==null,"actual downed private bottle preserved by native repeated cold");
        }
        private static void ownedHoney(CoopGeneratedRun r,int seat){
            int c=ReclaimRimeSmoke.prepare(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee b=bee(r,c,h);Buff.affect(b,Poison.class).set(10);Item honey=bottle("honey");Heap heap=r.floor.drop(honey,c);
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost();potion.identify(false);check(potion.collect(h.belongings.backpack),"actual owner identified physical Frost bottle");r.party.refreshVision();ReclaimGeoSmoke.ownerBoundary(r,h);potion=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost.class);check(potion.canThrowForCoop(h,c),"actual original legal Frost throw: hostile="+Actor.isHostile(h,b)+" visible="+h.fieldOfView[c]+" owner="+r.party.ownerOf(potion)+" pos="+h.pos+" throw="+potion.throwPos(h,c));act(r,h,Kind.THROW_POTION,handle(r,h,potion),c,true);
            Freezing f=(Freezing)cold(r,false);check(f!=null&&f.provenOwnerAt(c)==h&&!h.belongings.contains(potion),"actual native consumed Frost cast; exact source");ReclaimRimeSmoke.next(r,f);
            check(!heap.items.contains(honey)&&b.buff(HEAL)!=null&&b.buff(Poison.class)==null&&b.alignment==Char.Alignment.ALLY&&b.potPos()==-1&&b.potHolderID()==-1,"true owner-scoped honey callback preserves original conversion and healing");check(p.pos==c+w&&!status(p)&&!r.party.friendlyFire(),"owned cold never controls protected peer");
        }
        private static void save(CoopGeneratedRun r,int c,boolean rime,String path)throws Exception{
            Actor actor=rime?ReclaimRimeSmoke.pending(r,null):cold(r,false);try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){com.watabou.utils.Bundle root=r.checkpoint();root.put("cold_cell",c);root.put("cold_id",actor.id());root.put("cold_due",Actor.absoluteTime()+actor.cooldown());if(!rime)root.put("cold_grid",cold(r,false).cur.clone());room.write(root);}
        }
        private static com.badlogic.gdx.utils.JsonValue frame(ReclaimDartSmoke.DartClient d,long after,int[] ids,boolean rime){
            for(com.badlogic.gdx.utils.JsonValue f:d.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after&&wire(d.actor(f,ids[1]),rime)&&wire(d.actor(f,ids[2]),rime))return f;return null;
        }
        private static void tcp(int seat,boolean rime)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> error=new java.util.concurrent.atomic.AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread auth=new Thread(()->{try{CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-cold-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){int c=prepare(r,seat,rime,false,true);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];fixture[0]=c;fixture[1]=h.id();fixture[2]=p.id();int peer=p.pos;ready.countDown();server.serve(r);check(h.pos==c&&p.pos==peer&&!r.floor.traps.get(c).active&&r.floor.coopPendingRimes.isEmpty()&&status(h)&&status(p),"actual authority native cold and no orphan event");}
            }catch(Throwable t){error.set(t);ready.countDown();server.close();}},"actual-native-cold-authority");auth.start();
            try{check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&error.get()==null,"actual cold authority fixture "+error.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient d=seat==0?a:b,o=seat==0?b:a;ReclaimDartSmoke.await(a,b,()->ReclaimRimeSmoke.quietBoundary(a,b,fixture)&&d.frame().getInt("dueSlot")==seat);long seq=d.client.submit(Kind.CELL,fixture[0],0);ReclaimDartSmoke.await(a,b,()->d.ack(seq)&&NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue launch=NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1]);long rev=launch.getLong("revision");float time=launch.getFloat("time");check(!wire(d.actor(launch,fixture[1]),rime)&&!wire(d.actor(launch,fixture[2]),rime),"actual pressure before cold status");
                    for(int i=0;frame(d,rev,fixture,rime)==null;i++){check(i<30,"actual both seats same delayed cold");ReclaimDartSmoke.await(a,b,()->frame(d,rev,fixture,rime)!=null||ReclaimRimeSmoke.quietBoundary(a,b,fixture));if(frame(d,rev,fixture,rime)!=null)break;
                        ReclaimDartSmoke.DartClient active=a.frame().getInt("dueSlot")==0?a:b;long before=a.frame().getLong("revision"),wait=active.client.submit(Kind.WAIT,-1,0);ReclaimDartSmoke.await(a,b,()->active.ack(wait)&&(a.frame().getLong("revision")>before||frame(d,rev,fixture,rime)!=null));}
                    com.badlogic.gdx.utils.JsonValue f=frame(d,rev,fixture,rime);check(!rime||f.getFloat("time")-time>=1f-.001f,"actual native Rime warning retained");long at=f.getLong("revision");ReclaimDartSmoke.await(a,b,()->o.revision(at)!=null);for(ReclaimDartSmoke.DartClient client:new ReclaimDartSmoke.DartClient[]{a,b})for(int id:new int[]{fixture[1],fixture[2]}){com.badlogic.gdx.utils.JsonValue row=client.actor(client.revision(at),id);check(wire(row,rime)&&row.getInt("hp")==100,"actual same native control revision both sockets");}
                }
            }finally{server.close();auth.join(15000);}if(error.get()!=null)throw new AssertionError("actual native cold authority",error.get());check(!auth.isAlive(),"actual cold authority retired");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean rime=args[1].equals("rime");String mode=args[2];if(mode.equals("tcp")){tcp(seat,rime);System.out.println("PASS actual native cold TCP "+seat+" "+args[1]);return;}CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-natural-cold-"),"0.3.2fix1",1006);
            if(mode.equals("read"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));com.watabou.utils.Bundle root=room.read();Actor actor=rime?ReclaimRimeSmoke.pending(r,null):cold(r,false);int c=root.getInt("cold_cell");
                check(actor.id()==root.getInt("cold_id")&&Math.abs(Actor.absoluteTime()+actor.cooldown()-root.getFloat("cold_due"))<.001f&&(!rime?java.util.Arrays.equals(cold(r,false).cur,root.getIntArray("cold_grid")):ReclaimRimeSmoke.pending(r,null).cell()==c),"actual fresh JVM native cold identity, remaining deadline and grid");finish(r,seat,c,rime);
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,mode.equals("ability")?HeroClass.WARRIOR:HeroClass.MAGE)){
                if(mode.equals("owned-honey"))ownedHoney(r,seat);else{boolean bottle=mode.startsWith("honey")||mode.startsWith("clean")||mode.startsWith("caustic"),downed=mode.endsWith("-down"),ability=mode.equals("ability");int c=prepare(r,seat,rime,ability,!bottle);step(r,seat,c,rime,ability);if(mode.equals("write"))save(r,c,rime,args[3]);else if(mode.startsWith("inventory"))inventoryHoney(r,seat,c,rime,downed);else if(bottle)bottles(r,seat,c,rime,mode.split("-")[0],downed);else finish(r,seat,c,rime);}
            }System.out.println("PASS actual natural cold "+seat+" "+args[1]+" "+mode);
        }
    }

    /** Actual published reclaim spell uses original Teleportation/Gateway
     * area/anchor selection, physical heaps and consent. Test placement only. */
    public static final class ReclaimTeleportSmoke {
        static Class<? extends Trap> type(boolean gate){return gate?
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap.class:
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap.class;}
        public static int captureFixture(CoopGeneratedRun r,int seat,boolean gate){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            ReclaimTrap i=new ReclaimTrap();i.quantity(2);check(i.collect(h.belongings.backpack),"actual physical reclaim spell");
            Trap t=com.watabou.utils.Reflection.newInstance(type(gate));Level.set(c-1,Terrain.TRAP);
            r.floor.setTrap(t,c-1).reveal();r.party.refreshVision();
            return c;
        }
        public static int networkFixture(CoopGeneratedRun r,int seat,int c){
            Rat rat=CoopWandAreaSmoke.rat(r,c,100,100);
            Buff.affect(r.party.heroes()[1-seat],Roots.class,100);
            r.party.refreshVision();return rat.id();
        }
        static void capture(CoopGeneratedRun r,int seat,boolean gate,int c){
            Hero h=r.party.heroes()[seat];ReclaimTrap i=ReclaimSpellActorSmoke.spell(h);
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,i),c-1,true,2);
            check(i.quantity()==2&&i.coopStoredFor(h)==type(gate)&&!r.floor.traps.get(c-1).active,"actual native disarmed physical teleport trap");
            ReclaimSpellActorSmoke.privacy(r,seat,type(gate));
        }
        static int releaseFixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[seat],c-2);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[1-seat],c+r.floor.width());
            r.party.refreshVision();return c;
        }
        private static void connected(CoopGeneratedRun r,Hero p,int from){
            com.watabou.utils.PathFinder.buildDistanceMap(from,com.watabou.utils.BArray.or(r.floor.passable,r.floor.avoid,null));
            check(p.pos!=from&&r.floor.insideMap(p.pos)&&!r.floor.pit[p.pos]&&r.floor.passable[p.pos]
                    &&com.watabou.utils.PathFinder.distance[p.pos]!=Integer.MAX_VALUE&&Actor.findChar(p.pos)==p,
                    "actual unique path-connected player landing");
        }
        static void release(CoopGeneratedRun r,int seat,boolean gate,boolean ff,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ReclaimTrap i=ReclaimSpellActorSmoke.spell(h);
            ReclaimSpellActorSmoke.privacy(r,seat,type(gate));int w=r.floor.width(),peerFrom=p.pos;
            Rat rat=CoopWandAreaSmoke.rat(r,c,100,100);
            // Original native ShatteredPot heap linking a real Bee, deliberately
            // off-center to catch erroneous use of the trap center as pot position.
            com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot pot=
                    new com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot();
            int oldPot=c-w;r.floor.drop(pot,oldPot);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee bee=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee();
            bee.pos=c+2*w+2;bee.setPotInfo(oldPot,null);r.floor.mobs.add(bee);Actor.addDelayed(bee,100);
            Buff.affect(p,Roots.class,100);
            r.party.refreshVision();
            int id=handle(r,h,i);ReclaimSpellActorSmoke.cast(r,h,id,0,false,0);
            check(i.quantity()==2&&i.coopStoredFor(h)==type(gate)&&rat.pos==c,"invalid outside-map target is atomic");
            if(ff){
                for(int s=0;s<2;s++)check(r.party.inputs().submit(s,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"consent");
                check(r.party.friendlyFire(),"bilateral FF");
            }
            ReclaimSpellActorSmoke.cast(r,h,id,c,true,1);
            check(i.quantity()==1&&i.coopStoredFor(h)==null&&rat.pos!=c&&Actor.findChar(rat.pos)==rat
                    &&r.floor.insideMap(rat.pos)&&!r.floor.pit[rat.pos],"real native hostile relocation consumes one");
            if(ff){connected(r,p,peerFrom);check(p.buff(Roots.class)==null,"actual native teleport clears roots");}
            else check(p.pos==peerFrom&&p.buff(Roots.class)!=null,"default peer unchanged");
            int moved=-1,count=0;for(com.shatteredpixel.shatteredpixeldungeon.items.Heap z:r.floor.heaps.valueList())
                for(Item it:z.items)if(it==pot){moved=z.pos;count++;}
            check(count==1&&moved!=oldPot&&bee.potPos()==moved,"one actual original physical linked pot relocated, Bee keeps correct owner-cell");
            if(gate)check(r.floor.distance(moved,rat.pos)<=1,"original gateway uses a shared physical anchor");
            ReclaimSpellActorSmoke.privacy(r,seat,null);
        }
        static void protect(CoopGeneratedRun r,int seat,boolean gate,int c,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ReclaimTrap i=ReclaimSpellActorSmoke.spell(h);int peerFrom=p.pos;
            for(int n=0;n<2;n++)check(r.party.inputs().submit(n,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"native bilateral consent before protection");
            check(r.party.friendlyFire(),"both consent");
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack marker=null;int markerCell=c-r.floor.width();
            if(downed){
                CoopTransitionSmoke.kill(r,1-seat);
                check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"real downed body");
            }else{
                Buff.affect(p,LostInventory.class);marker=com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.forCoop(p);
                r.floor.drop(marker,markerCell);
                check(marker.belongsToCoop(p)&&!marker.belongsToCoop(h),"real physical owner-specific recovery marker");
            }
            Rat rat=CoopWandAreaSmoke.rat(r,c,100,100);r.party.refreshVision();
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,i),c,true,1);
            check(rat.pos!=c&&i.quantity()==1&&i.coopStoredFor(h)==null,"same genuine native trap still affects enemy");
            if(downed)check(p.pos==peerFrom&&r.party.life(1-seat)==CoopParty.Life.DOWNED,"consented spell cannot move downed body");
            else{
                check(p.pos!=peerFrom&&r.floor.heaps.get(markerCell)!=null&&r.floor.heaps.get(markerCell).items.contains(marker),
                      "peer FF relocation does not transfer or teleport their private recovery marker");
                marker=null; // only the real retained marker remains
            }
        }
        static void crossFloor(CoopGeneratedRun r,int seat,boolean gate){
            Hero h=r.party.heroes()[seat];ReclaimTrap item=ReclaimSpellActorSmoke.spell(h);
            CoopTransitionSmoke.clearThreats(r);
            for(int n=0;r.driver.recovery(0)!=null||r.driver.recovery(1)!=null||!(r.driver.due() instanceof Hero);n++){
                check(n<500,"real spell recovery before stair consent");
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=
                    CoopTransitionSmoke.stair(r.floor,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);
            CoopTransitionSmoke.vote(r,exit);
            CoopFloorDriver.Result transition=r.driver.advanceOne();
            check(transition==CoopFloorDriver.Result.TRANSITIONED&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2,
                    "actual original D1→D2 transition result="+transition);
            check(ReclaimSpellActorSmoke.spell(h)==item&&item.coopStoredFor(h)==type(gate),"actual carried physical spell and private native capture survive real floor transition");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean gate=Boolean.parseBoolean(args[1]);String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-teleport-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2,"fresh JVM original second floor");
                    release(r,seat,gate,false,releaseFixture(r,seat));
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=captureFixture(r,seat,gate);capture(r,seat,gate,c);
                if(mode.equals("write")){
                    crossFloor(r,seat,gate);
                    try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){room.write(r.checkpoint());}
                }else if(mode.equals("downed")||mode.equals("marker"))protect(r,seat,gate,c,mode.equals("downed"));
                else release(r,seat,gate,mode.equals("ff"),c);
            }
            System.out.println("PASS actual published Reclaim teleport seat="+seat+" gateway="+gate+" mode="+mode);
        }
    }

    /** Exact original Gnoll variant: radius two through nonsolid cells,
     * fixed 6–12 no-armor damage, guard ten/others three tick paralysis,
     * and Geomancer immunity. No admission of the unverified mining branch. */
    public static final class ReclaimGnollRockSmoke {
        private static final Class<? extends Trap> TYPE=com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollRockfallTrap.class;
        public static int captureFixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            h.HP=h.HT=p.HP=p.HT=1000;
            ReclaimTrap item=new ReclaimTrap();item.quantity(2);check(item.collect(h.belongings.backpack),"native physical reclaim stack");
            Trap t=com.watabou.utils.Reflection.newInstance(TYPE);Level.set(c-2,Terrain.TRAP);r.floor.setTrap(t,c-2).reveal();r.party.refreshVision();
            return c;
        }
        static void capture(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat];ReclaimTrap i=ReclaimSpellActorSmoke.spell(h);
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,i),c-2,true,2);
            check(i.quantity()==2&&i.coopStoredFor(h)==TYPE&&!r.floor.traps.get(c-2).active,"original physical Gnoll trap disarmed");
        }
        static int fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            h.HP=h.HT=p.HP=p.HT=1000;r.party.refreshVision();return c;
        }
        static Mob[] targets(CoopGeneratedRun r,int seat,int c){
            int w=r.floor.width();Hero p=r.party.heroes()[1-seat];
            for(int dy=-2;dy<=2;dy++)Level.set(c+1+dy*w,Terrain.WALL);
            Mob rat=CoopWandAreaSmoke.rat(r,c,1000,1000),outside=CoopWandAreaSmoke.rat(r,c+2,1000,1000);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard guard=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard();
            guard.pos=c-w;guard.HP=guard.HT=1000;guard.state=guard.PASSIVE;r.floor.mobs.add(guard);Actor.addDelayed(guard,100);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer geomancer=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer();
            geomancer.pos=c-1+w;geomancer.HP=geomancer.HT=1000;r.floor.mobs.add(geomancer);Actor.addDelayed(geomancer,100);
            PlateArmor armor=new PlateArmor();armor.level(100);armor.identify(false);p.belongings.armor=armor;
            check(p.drRoll()>12,"controlled real high-defense armor fixture");
            r.party.refreshVision();
            return new Mob[]{rat,guard,geomancer,outside};
        }
        public static int[] networkTargets(CoopGeneratedRun r,int seat,int c){
            Mob[] mobs=targets(r,seat,c);return new int[]{mobs[0].id(),mobs[1].id(),mobs[2].id(),mobs[3].id()};
        }
        static void effect(Char x,int ticks){
            Paralysis paralysis=x.buff(Paralysis.class);
            check(1000-x.HP>=6&&1000-x.HP<=12&&paralysis!=null&&Math.abs(paralysis.cooldown()-ticks)<.001f,
                    "native fixed 6–12 ignoring armor and exact "+ticks+" tick paralysis, hp="+x.HP+" duration="+(paralysis==null?-1:paralysis.cooldown()));
        }
        static void release(CoopGeneratedRun r,int seat,int c,String mode){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ReclaimTrap i=ReclaimSpellActorSmoke.spell(h);
            ReclaimSpellActorSmoke.privacy(r,seat,TYPE);
            Mob[] mobs=targets(r,seat,c);
            boolean ff=mode.equals("ff")||mode.equals("downed"),downed=mode.equals("downed");
            if(ff){for(int s=0;s<2;s++)check(r.party.inputs().submit(s,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"consent");}
            if(downed){p.HP=1;CoopTransitionSmoke.kill(r,1-seat);}
            long old=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,i),0,false,0);
            check(i.quantity()==2&&i.coopStoredFor(h)==TYPE,"invalid target does not consume");
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,i),c,true,1);
            effect(mobs[0],3);effect(mobs[1],10);
            for(int j=2;j<4;j++)check(mobs[j].HP==1000&&mobs[j].buff(Paralysis.class)==null,
                    "original Geomancer immunity and rock wall occlusion");
            check(h.HP==1000&&h.buff(Paralysis.class)==null,"outside original 5x5 unaffected");
            if(downed)check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&p.buff(Paralysis.class)==null,"downed body protected even with FF");
            else if(ff)effect(p,3);
            else check(p.HP==1000&&p.buff(Paralysis.class)==null,"default protected teammate");
            check(r.party.combatStats().run(seat).dealt-old==2000-mobs[0].HP-mobs[1].HP
                    &&r.party.combatStats().run(1-seat).dealt==peer,"only real owner credited both native hostile losses");
            check(i.quantity()==1&&i.coopStoredFor(h)==null,"one exact consumed spell");
        }
        static void natural(CoopGeneratedRun r,int seat){
            int c=fixture(r,seat),w=r.floor.width();Mob[] mobs=targets(r,seat,c);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            // The mining branch and natural player walk admission remain
            // separately closed. Real world Actor invokes original trap.trigger.
            Trap t=com.watabou.utils.Reflection.newInstance(TYPE);Level.set(c,Terrain.TRAP);r.floor.setTrap(t,c).reveal();
            Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){t.trigger();Actor.remove(this);return true;}};
            Actor.addDelayed(event,0);CoopTransitionSmoke.advance(r);
            check(!t.active,"native registered terrain trap disarms");
            effect(mobs[0],3);effect(mobs[1],10);effect(p,3);
            check(h.HP==1000&&mobs[2].HP==1000&&mobs[3].HP==1000
                    &&r.party.combatStats().run(0).dealt==0&&r.party.combatStats().run(1).dealt==0,
                    "original natural ownerless rock area, no party credit");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-gnollrock-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    release(r,seat,fixture(r,seat),"direct");
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("natural"))natural(r,seat);
                else{
                    int c=captureFixture(r,seat);capture(r,seat,c);
                    if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){room.write(r.checkpoint());}
                    else release(r,seat,c,mode);
                }
            }
            System.out.println("PASS original GnollRockfall "+seat+" "+mode);
        }
    }


    /** Actual native disarming pressure, physical item identity and private map clue. */
    public static final class NaturalDisarmLandingSmoke {
        private static com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon weapon(Hero h){return h.belongings.weapon;}
        private static void crown(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.upLevel(29);p.upLevel(29);
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"controlled original physical Crown boss receipt");r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),h.pos);r.party.refreshVision();int item=-1;
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)if(row.cell==h.pos)item=row.itemHandle;act(r,h,Kind.PICKUP_ITEM,item,0,true);com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.crownUnlocked()&&r.party.canChooseArmorAbility(h,1),"actual native Warrior crown choice");act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);check(h.belongings.armor instanceof ClassArmor,"actual class armor");((ClassArmor)h.belongings.armor).charge=100;
        }
        private static int prepare(CoopGeneratedRun r,int seat,String mode){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            if(mode.equals("ability"))crown(r,seat);CoopFirstShopSmoke.moveFixture(r,h,c-(mode.equals("ability")?2:1));CoopFirstShopSmoke.moveFixture(r,p,c+w);
            // Make the original 10..20 graph-distance selection possible on
            // a generated floor. Never replace its native map or RNG.
            check(weapon(h)!=null&&weapon(p)!=null,"actual independent native starter weapons");weapon(h).cursed=mode.equals("cursed");h.quickSlots().setSlot(0,weapon(h));p.quickSlots().setSlot(0,weapon(p));
            Trap t=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap();Level.set(c,mode.equals("ability")?Terrain.TRAP:Terrain.SECRET_TRAP);r.floor.setTrap(t,c);if(mode.equals("ability"))t.reveal();else t.hide();
            if(mode.equals("blocked"))r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb(),c);
            if(mode.equals("heap"))r.floor.drop(new Shortsword(),c);
            r.party.refreshVision();ReclaimGeoSmoke.ownerBoundary(r,h);return c;
        }
        private static int location(CoopGeneratedRun r,Item item){int cell=-1;for(Heap heap:r.floor.heaps.valueList())if(heap.items.contains(item)){check(cell<0,"actual physical identity appears once");cell=heap.pos;}return cell;}
        private static int groundHandle(CoopGeneratedRun r,int seat,int cell){for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)if(row.cell==cell)return row.itemHandle;return -1;}
        private static void clue(CoopGeneratedRun r,int seat,int cell){
            CoopWorldJournal.Frame owner=r.driver.journal().snapshot(seat),other=r.driver.journal().snapshot(1-seat);
            check(java.util.Arrays.binarySearch(owner.disarmClues(),cell)>=0&&other.disarmClues().length==0,"actual private dark-map clue for affected seat only");
            check(owner.terrain()[cell]>=0&&other.terrain()[cell]>=0&&!owner.renderFov()[cell]&&!other.renderFov()[cell]&&groundHandle(r,seat,cell)==-1&&groundHandle(r,1-seat,cell)==-1,"actual shared mapped terrain, neither seat receives hidden pickup handle");
            com.badlogic.gdx.utils.JsonValue a=new JsonReader().parse(CoopNativeProtocol.frame(owner,true,seat)),b=new JsonReader().parse(CoopNativeProtocol.frame(other,true,1-seat));
            check(java.util.Arrays.binarySearch(a.get("disarmClues").asIntArray(),cell)>=0&&b.get("disarmClues").size==0,"actual owner-only wire clue has integer coordinates only");
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(a,seat);
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(b,1-seat);
            int visible=a.getString("teamFov").indexOf('1');
            for(String invalid:new String[]{"null","{}","[-1]","["+cell+","+cell+"]","["+cell+".5]","["+a.get("terrain").size+"]","["+visible+"]"}){
                com.badlogic.gdx.utils.JsonValue bad=new JsonReader().parse(CoopNativeProtocol.frame(owner,true,seat));
                bad.remove("disarmClues");bad.addChild("disarmClues",new JsonReader().parse(invalid));
                boolean rejected=false;try{com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(bad,seat);}catch(IllegalArgumentException expected){rejected=true;}
                check(rejected,"malformed or disclosed clue must fail closed");
            }
            int w=r.floor.width();String fov=a.getString("renderFov");int[] terrain=a.get("terrain").asIntArray();
            check(com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.disarmClueVisible(cell,w,terrain,fov,cell%w-1,cell/w-1,3,3),"actual native renderer predicate draws generic clue on mapped dark tile");
            int[] unknown=terrain.clone();unknown[cell]=-1;check(!com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.disarmClueVisible(cell,w,unknown,fov,cell%w-1,cell/w-1,3,3),"unmapped tile never renders clue");
        }
        private static int step(CoopGeneratedRun r,int seat,int c,String mode)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon original=weapon(h),peer=weapon(p);int old=h.pos,peerCell=p.pos;float time=Actor.absoluteTime()+h.cooldown();long actions=h.actionSpendCount();boolean[] fov=r.floor.heroFOV.clone();Item ground=mode.equals("heap")?r.floor.heaps.get(c).peek():null;
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand staffWand=original instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff?((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)original).wand():null;
            java.lang.reflect.Field chargeField=com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.class.getDeclaredField("charger");chargeField.setAccessible(true);
            Object charger=staffWand==null?null:chargeField.get(staffWand);
            if(mode.equals("mage"))check(staffWand!=null&&charger!=null&&Actor.all().contains(charger),"actual native personal staff recharge before detach");
            boolean blocked=mode.equals("blocked");check(CoopFloorDriver.safeAbilityLanding(h,c)!=blocked,"actual exact native landing preflight");
            if(mode.equals("ability")){ClassArmor armor=(ClassArmor)h.belongings.armor;float charge=armor.charge,cost=h.armorAbility.chargeUse(h);act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,true);check(Math.abs(armor.charge-(charge-cost))<.001f&&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1)<.001f,"actual physical Crown exact charge/time");}
            else{CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);CoopFloorDriver.Result result=r.driver.advanceOne();check(result==(blocked?CoopFloorDriver.Result.INVALID_ACTION:CoopFloorDriver.Result.ADVANCED),"actual native step result "+result);if(blocked)check(h.actionSpendCount()==actions&&Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.001f,"unsupported ground bomb rejected without time");else check(h.actionSpendCount()==actions+1&&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1/h.speed())<.001f,"native personal step time");}
            check(p.pos==peerCell&&weapon(p)==peer&&p.quickSlots().getItem(0)==peer,"companion independent weapon, position and quick slot never changed");
            if(blocked){check(h.pos==old&&weapon(h)==original&&r.floor.traps.get(c).active&&r.floor.heaps.get(c).peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb,"unsupported ground explosive untouched");return -1;}
            check(h.pos==c&&!r.floor.traps.get(c).active&&r.floor.traps.get(c).visible,"original physical pressure reveals one trap");
            if(mode.equals("cursed")){check(weapon(h)==original&&h.quickSlots().getItem(0)==original&&location(r,original)==-1,"actual original cursed weapon never disarmed");return -1;}
            int cell=location(r,original);check(cell>=0&&weapon(h)==null&&r.party.ownerOf(original)==null&&h.quickSlots().getItem(0)!=original&&r.floor.heaps.get(cell).seen,"same physical weapon exact native detach/drop/seen, own quick slot cleared");
            com.watabou.utils.PathFinder.buildDistanceMap(c,r.floor.passable);check(com.watabou.utils.PathFinder.distance[cell]>=10&&com.watabou.utils.PathFinder.distance[cell]<=20&&!fov[cell],"original actual unseen graph-distance 10..20 relocation");
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS9)if(r.floor.insideMap(cell+off))check(r.floor.mapped[cell+off]&&r.party.personalMapped(seat)[cell+off],"native mapped destination and actual owner's personal map memory");
            if(mode.equals("mage"))check(chargeField.get(staffWand)==null&&!Actor.all().contains(charger),"actual detached native staff charger is no longer scheduled");
            check(original.disarmClueFor(h)&&!original.disarmClueFor(p),"actual weapon durable owner identity");clue(r,seat,cell);
            if(ground!=null)check(location(r,ground)>=0&&location(r,ground)!=c&&r.floor.visited[location(r,ground)],"actual original ordinary physical ground item relocated once, visited cell");
            return cell;
        }
        private static void pickup(CoopGeneratedRun r,int seat,int cell,boolean other){
            Hero h=r.party.heroes()[other?1-seat:seat];Heap heap=r.floor.heaps.get(cell);com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon item=null;
            for(Item i:heap.items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon&&((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)i).disarmClueFor(r.party.heroes()[seat])){item=(com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)i;break;}
            check(item!=null,"actual retained weapon identity");CoopFirstShopSmoke.moveFixture(r,h,cell);r.party.refreshVision();ReclaimGeoSmoke.ownerBoundary(r,h);int handle=groundHandle(r,r.party.slotOf(h),cell);check(handle>0,"actual now-visible physical pickup handle");act(r,h,Kind.PICKUP_ITEM,handle,0,true);check(h.belongings.contains(item)&&r.party.ownerOf(item)==h&&!item.disarmClueFor(r.party.heroes()[seat])&&location(r,item)==-1,"actual either seat pickup clears old map clue without duplication");
        }
        /** Physical authority result for the real Desktop map diagnostic.
         * Native disarm first, then move only the controlled viewing fixture
         * near that dark cell so both clients can see its viewport location. */
        public static int graphicalFixture(CoopGeneratedRun r,int seat)throws Exception{
            int trap=prepare(r,seat,"direct");int cell=step(r,seat,trap,"direct");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(cell>=0,"actual native disarmed cell");int[] choices=new int[2];int n=0;
            for(int c=0;c<r.floor.length()&&n<2;c++){
                int dx=Math.abs(c%r.floor.width()-cell%r.floor.width()),dy=Math.abs(c/r.floor.width()-cell/r.floor.width());
                if(Math.max(dx,dy)<3||Math.max(dx,dy)>4||!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||Actor.findChar(c)!=null||r.floor.getTransition(c)!=null||r.floor.traps.get(c)!=null||r.floor.heaps.get(c)!=null)continue;
                choices[n++]=c;
            }
            check(n==2,"actual safe nearby cells for both graphical cameras");
            h.viewDistance=1;p.viewDistance=1;CoopFirstShopSmoke.moveFixture(r,h,choices[0]);CoopFirstShopSmoke.moveFixture(r,p,choices[1]);r.party.refreshVision();clue(r,seat,cell);
            return cell;
        }
        private static void secondRelocation(CoopGeneratedRun r,int seat,int cell)throws Exception{
            Hero h=r.party.heroes()[seat];Item item=r.floor.heaps.get(cell).peek();
            check(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon&&((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)item).disarmClueAt(h,cell),"actual marked physical weapon at original clue");
            Trap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap();Level.set(cell,Terrain.TRAP);r.floor.setTrap(trap,cell);trap.reveal();
            // Native trigger setup runs before activation, including its
            // unrelated Bestiary/audio work. Seed immediately at the real
            // activation callback rather than predicting those RNG calls.
            trap.disarm();r.floor.discover(cell,null);
            java.lang.reflect.Method allowed=com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap.class.getDeclaredMethod("destinationAllowed",int.class);allowed.setAccessible(true);
            long seed=-1;int expected=-1;
            java.lang.reflect.Field rosterField=com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel.class.getDeclaredField("rooms");rosterField.setAccessible(true);
            @SuppressWarnings("unchecked") java.util.List<com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room> roster=(java.util.List<com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room>)rosterField.get(r.floor);
            java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room> initialRoster=new java.util.ArrayList<>(roster);
            java.util.IdentityHashMap<com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room,java.util.Random> originalStreams=new java.util.IdentityHashMap<>();
            for(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room room:initialRoster)originalStreams.put(room,room.swapLayoutRandom(null));
            try{
            // Native randomRespawnCell shuffles its actual room roster in
            // place, so restore that order after each fixture-only preview.
            // Choose a deterministic first native RNG draw that is legal on
            // the genuine floor, not a synthetic relocate or fabricated clue.
            for(long k=1;k<=500&&seed<0;k++){
                com.watabou.utils.Random.pushGenerator(k);int next;
                try{next=r.floor.randomRespawnCell(null);}finally{com.watabou.utils.Random.popGenerator();roster.clear();roster.addAll(initialRoster);}
                if(next>=0&&next!=cell&&Boolean.TRUE.equals(allowed.invoke(null,next))){seed=k;expected=next;}
            }
            check(seed>=0,"actual second relocation legal native RNG fixture");
            check(Actor.findChar(cell)==null,"actual unoccupied native environmental trap");
            com.watabou.utils.Random.pushGenerator(seed);try{trap.activate();}finally{com.watabou.utils.Random.popGenerator();}
            check(!trap.active&&location(r,item)==expected&&!((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)item).disarmClueFor(h),"actual unowned second relocation does not leak new location inactive="+!trap.active+" expected="+expected+" actual="+location(r,item)+" clue="+((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)item).disarmClueFor(h));
            check(r.driver.journal().snapshot(seat).disarmClues().length==0&&r.driver.journal().snapshot(1-seat).disarmClues().length==0,"actual old private clue retired on ambient relocation");
            }finally{for(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room room:initialRoster)room.swapLayoutRandom(originalStreams.get(room));}
        }
        private static void tcp(int seat)throws Exception{
            String t0=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken(),t1=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer.newToken();
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer server=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] fixture=new int[3];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-disarm-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int c=prepare(r,seat,"direct");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Item original=weapon(h),peer=weapon(p);int peerPos=p.pos;
                    fixture[0]=c;fixture[1]=h.id();fixture[2]=p.id();ready.countDown();server.serve(r);
                    int cell=location(r,original);
                    check(h.pos==c&&weapon(h)==null&&weapon(p)==peer&&p.pos==peerPos&&cell>=0&&((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)original).disarmClueFor(h),"actual authority same physical weapon and stable peer");
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"actual-native-disarm-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority fixture "+failure.get());
                try(ReclaimDartSmoke.DartClient a=new ReclaimDartSmoke.DartClient(server.port(),0,t0);ReclaimDartSmoke.DartClient b=new ReclaimDartSmoke.DartClient(server.port(),1,t1)){
                    ReclaimDartSmoke.DartClient d=seat==0?a:b,other=seat==0?b:a;
                    ReclaimDartSmoke.await(a,b,()->ReclaimRimeSmoke.quietBoundary(a,b,fixture)&&d.frame().getInt("dueSlot")==seat);
                    check(d.frame().get("disarmClues").size==0&&other.frame().get("disarmClues").size==0,"no clue before real pressure");
                    long seq=d.client.submit(Kind.CELL,fixture[0],0);
                    ReclaimDartSmoke.await(a,b,()->d.ack(seq)&&NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1])!=null);
                    com.badlogic.gdx.utils.JsonValue f=NaturalRayLandingSmoke.stepFrame(d,seq,fixture[1]);long rev=f.getLong("revision");
                    ReclaimDartSmoke.await(a,b,()->other.revision(rev)!=null);
                    int[] cells=f.get("disarmClues").asIntArray();check(cells.length==1&&other.revision(rev).get("disarmClues").size==0,"actual native TCP owner-only single coordinate");
                    for(com.badlogic.gdx.utils.JsonValue frame:new com.badlogic.gdx.utils.JsonValue[]{f,other.revision(rev)}){
                        check(frame.get("terrain").asIntArray()[cells[0]]>=0&&frame.getString("renderFov").charAt(cells[0])!='1',"actual shared known terrain but dark cell");
                        for(com.badlogic.gdx.utils.JsonValue heap:frame.get("heaps"))check(heap.getInt("cell")!=cells[0],"actual TCP does not expose hidden physical handle");
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("actual native authority failed",failure.get());check(!auth.isAlive(),"actual authority retired");
        }
        private static void travel(CoopGeneratedRun r,boolean down){ReclaimRimeSmoke.travel(r,down?com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT:com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);}
        private static void retained(CoopGeneratedRun r,int seat,int cell,int origin){
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2&&r.driver.journal().snapshot(seat).disarmClues().length==0,"actual next shared floor has no orphan disarm clue");
            travel(r,false);check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==1,"actual retained origin floor");
            Hero h=r.party.heroes()[seat];check(weapon(h)==null&&weapon(r.party.heroes()[1-seat])!=null,"actual private weapons remain detached or equipped across transition");
            check(r.floor.heaps.get(cell)!=null,"actual retained weapon heap");
            com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon item=null;for(Item i:r.floor.heaps.get(cell).items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon&&((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)i).disarmClueFor(h))item=(com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)i;
            check(item!=null&&location(r,item)==cell,"actual persistent physical weapon and owner identity on original floor");
            CoopFirstShopSmoke.moveFixture(r,h,origin);r.party.refreshVision();
            // The shared return stair can already reveal the known clue;
            // it must never become a foreign hidden coordinate or duplicate item.
            check(r.driver.journal().snapshot(1-seat).disarmClues().length==0,"no foreign clue after actual return");
            pickup(r,seat,cell,false);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];if(mode.equals("tcp")){tcp(seat);System.out.println("PASS actual natural disarming "+seat+" "+mode);return;}CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-disarm-"),"0.3.2fix1",1006);
            if(mode.equals("read")||mode.equals("read-away"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));com.watabou.utils.Bundle root=room.read();int cell=root.getInt("disarmed_test_cell");check(weapon(r.party.heroes()[seat])==null&&weapon(r.party.heroes()[1-seat])!=null,"actual private weapon slots restored");if(mode.equals("read-away"))retained(r,seat,cell,root.getInt("disarmed_test_origin"));else{clue(r,seat,cell);pickup(r,seat,cell,true);}
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,mode.equals("mage")&&seat==0?HeroClass.MAGE:HeroClass.WARRIOR,mode.equals("mage")&&seat==1?HeroClass.MAGE:HeroClass.WARRIOR)){
                int actor=seat;int c=prepare(r,actor,mode);
                int cell=step(r,actor,c,mode);
                if(mode.equals("away")||mode.equals("write-away")){travel(r,true);if(mode.equals("away"))retained(r,seat,cell,c);else try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){com.watabou.utils.Bundle root=r.checkpoint();root.put("disarmed_test_cell",cell);root.put("disarmed_test_origin",c);room.write(root);}}
                else if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){com.watabou.utils.Bundle root=r.checkpoint();root.put("disarmed_test_cell",cell);room.write(root);}
                else if(mode.equals("ambient"))secondRelocation(r,seat,cell);
                else if(cell>=0)pickup(r,actor,cell,mode.equals("other"));
            }System.out.println("PASS actual natural disarming "+seat+" "+mode);
        }
    }

    /** Foundation for natural Guardian admission: actual native Statue and
     * ArmoredStatue physical gear death/custody, no class or trap gate changes. */
    public static final class StatueFoundationSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue> STATUE=
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue.class;
        static void rank(Hero h,Talent talent,int n){
            for(java.util.Map<Talent,Integer> tier:h.talents)tier.remove(talent);
            if(n>0)h.talents.get(1).put(talent,n);
            check(h.pointsInTalent(talent)==n,"actual controlled native rank");
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean armored,boolean revive){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+r.floor.width());
            h.HP=h.HT=p.HP=p.HT=1000;
            rank(h,Talent.WEALTH_STATUE,2);rank(p,Talent.WEALTH_STATUE,3);
            rank(h,Talent.RESURRECTION,0);rank(p,Talent.RESURRECTION,3);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item=24;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword sword=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();sword.level(2);sword.identify(false);
            Armor armor=null;if(armored){armor=new ClothArmor();armor.level(1);armor.identify(false);}
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue statue=
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue.fromContent(c,
                            com.shatteredpixel.shatteredpixeldungeon.Dungeon.scalingDepth(),sword,armor);
            statue.HP=1;statue.HT=100;statue.state=statue.PASSIVE;r.floor.mobs.add(statue);Actor.addDelayed(statue,100);
            if(revive){
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Resurrection.REsurrection mark=
                        Buff.affect(statue,com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Resurrection.REsurrection.class,100);
                mark.recordNativeCaster(p);
            }
            CoopWandAreaSmoke.collect(h,new WandOfMagicMissile(),0);
            r.party.refreshVision();return c;
        }
        static int count(CoopGeneratedRun r,Item item){
            int n=0;for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:r.floor.heaps.valueList())
                for(Item i:heap.items)if(i==item)n++;
            for(Hero h:r.party.heroes())for(Item i:h.belongings.backpack)if(i==item)n++;
            return n;
        }
        static void finish(CoopGeneratedRun r,int seat,boolean armored,boolean revive,boolean natural,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue s=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue)Actor.findChar(c);
            Item weapon=s.weapon();Item armor=armored?((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue)s).armor():null;
            long out=r.party.combatStats().run(seat).dealt;
            int budgetStart=com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item;
            boolean reward=!natural&&budgetStart<25;
            WandOfMagicMissile wand=h.belongings.getItem(WandOfMagicMissile.class);
            if(revive){
                CoopWandAreaSmoke.zap(r,h,wand,c,true);
                check(s.isAlive()&&s.HP==s.HT&&s.buff(Bless.class)!=null&&count(r,weapon)==0
                        &&(armor==null||count(r,armor)==0)&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item==24,
                        "native revival interception by actual persisted caster rank, no item or reward leaked; alive="+s.isAlive()
                        +" HP="+s.HP+"/"+s.HT+" bless="+(s.buff(Bless.class)!=null)+" weapon="+count(r,weapon)
                        +" armor="+(armor==null?-1:count(r,armor))+" budget="+com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item
                        +" owner ranks="+h.pointsInTalent(Talent.WEALTH_STATUE)+"/"+p.pointsInTalent(Talent.RESURRECTION));
                s.HP=1; // explicit fixture acceleration; next actual lethal wand required
            }
            if(natural){
                Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                    s.damage(500,this,DamageTag.PHYSICAL);Actor.remove(this);return true;
                }};Actor.addDelayed(event,0);CoopTransitionSmoke.advance(r);
            }else CoopWandAreaSmoke.zap(r,h,wand,c,true);
            check(!s.isAlive()&&Actor.findById(s.id())!=s&&count(r,weapon)==1&&(armor==null||count(r,armor)==1),
                    "actual native physical weapons/armor exactly once");
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.heaps.get(c);int rings=0;
            for(Item i:heap.items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring){
                rings++;check(i.level()==3,"original genuine killer's rank plus one, not primary/peer rank");
            }
            check(rings==(reward?1:0)&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item==budgetStart+(reward?1:0)
                    &&(natural?r.party.combatStats().run(seat).dealt==out:r.party.combatStats().run(seat).dealt>out),
                    "original globally capped reward, correct owner or no owner");
            s.die(h);check(count(r,weapon)==1&&(armor==null||count(r,armor)==1),"reentrant duplicate death cannot duplicate original gear");
            // Real other player retrieves the native physical drop.
            CoopFirstShopSmoke.moveFixture(r,p,c);r.party.refreshVision();
            for(int n=0;n<(reward?2:1)+(armored?1:0);n++){
                int ground=-1;for(CoopWorldJournal.HeapView g:r.driver.journal().snapshot(1-seat).visibleHeaps)if(g.cell==c)ground=g.itemHandle;
                check(ground>0,"published physical statue heap");
                CoopEquipmentSmoke.act(r,p,Kind.PICKUP_ITEM,ground,0,true);
            }
            check(p.belongings.backpack.contains(weapon)&&(armor==null||p.belongings.backpack.contains(armor))
                    &&count(r,weapon)==1&&(armor==null||count(r,armor)==1),
                    "real other seat native pickup preserves singular physical gear");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean armored=Boolean.parseBoolean(args[1]);String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-statue-foundation-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    Char statue=Actor.findChar(h.pos+2);
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Resurrection.REsurrection mark=
                            statue.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Resurrection.REsurrection.class);
                    com.watabou.utils.Bundle preserved=new com.watabou.utils.Bundle();mark.storeInBundle(preserved);
                    check(preserved.getInt("native_caster")==p.id()&&p.id()!=h.id()
                            &&com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item==24,
                            "fresh JVM actual caster actor ID and shared reward budget");
                    // These two ranks were controlled, out-of-class test fixture
                    // injections; native Hero restoration discards them, as it
                    // should. Reapply only the fixture ranks, not the saved mark,
                    // identity, budget, HP, item or effect itself.
                    check(h.pointsInTalent(Talent.WEALTH_STATUE)==0&&p.pointsInTalent(Talent.RESURRECTION)==0,
                            "unadmitted ranks are not retained as native class progression");
                    rank(h,Talent.WEALTH_STATUE,2);rank(p,Talent.WEALTH_STATUE,3);rank(p,Talent.RESURRECTION,3);
                    finish(r,seat,armored,true,false,h.pos+2);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                boolean revive=mode.equals("revive")||mode.equals("write");
                int c=fixture(r,seat,armored,revive);
                if(mode.equals("cap"))com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item=25;
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){room.write(r.checkpoint());}
                else finish(r,seat,armored,revive,mode.equals("natural"),c);
            }
            System.out.println("PASS original Statue foundation seat="+seat+" armored="+armored+" mode="+mode);
        }
    }

    /** Actual original D16 GuardianTrap: world hostile, not the caster's ally. */
    public static final class ReclaimGuardianSmoke {
        static final Class<? extends Trap> TYPE=com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.class;
        public static long seed(){return CoopDM300Smoke.seed();}
        public static void travel(CoopGeneratedRun r){
            CoopDM300Smoke.prepare(r,false);
            check(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.coopPlacementSupported(),"specialized D15 boss respawn policy stays closed");
            CoopDM300Smoke.enter(r);CoopDM300Smoke.finish(r);
            check(com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.coopPlacementSupported(),"verified original D16 regular policy");
            check(Dungeon.depth==16&&Dungeon.branch==0,"actual original D16 reached via native D10/D15 deaths and transition");
            CoopTransitionSmoke.clearThreats(r);
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean natural){
            travel(r);int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            h.HP=h.HT=p.HP=p.HT=1000;
            if(!natural){ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);check(spell.collect(h.belongings.backpack),"native physical spell");}
            Trap t=com.watabou.utils.Reflection.newInstance(TYPE);Level.set(c-1,natural?Terrain.SECRET_TRAP:Terrain.TRAP);r.floor.setTrap(t,c-1);
            if(!natural)t.reveal();
            r.party.refreshVision();return c;
        }
        static java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian> all(CoopGeneratedRun r){
            java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian> a=new java.util.ArrayList<>();
            for(Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian)a.add((com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian)m);
            a.sort((x,y)->Integer.compare(x.id(),y.id()));return a;
        }
        static int target(Mob m){com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();m.storeInBundle(b);return b.getInt("target");}
        public static void verify(CoopGeneratedRun r,int seat,boolean initial){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian> a=all(r);
            check(a.size()==2,"native D16 two original attempts all succeeded, actual "+a.size());
            for(com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian g:a){
                check(Actor.findById(g.id())==g&&Actor.findChar(g.pos)==g&&g.alignment==Char.Alignment.ENEMY
                        &&g.weapon()!=null&&!g.weapon().cursed&&g.weapon().enchantment==null&&g.weapon().level()==0
                        &&g.HT==15+Dungeon.scalingDepth()*5&&!g.levelGenStatue,
                        "same actual hostile native Guardian with original normalized physical weapon, HP, registration");
                if(initial)check(g.state==g.WANDERING&&target(g)==h.pos&&!r.floor.heroFOV[g.pos]
                        &&!h.fieldOfView[g.pos]&&!p.fieldOfView[g.pos],"native hostile spawn outside union visibility and beckons to real source");
            }
        }
        static void release(CoopGeneratedRun r,int seat,int c,boolean natural){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];long old=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
            if(natural){
                // actual hidden ordinary pressure via authenticated action driver
                CoopEquipmentSmoke.act(r,h,Kind.CELL,c-1,0,true);
                check(h.pos==c-1&&!r.floor.traps.get(c-1).active,"actual hidden Guardian plate triggered once by real moving owner");
            }else{
                ReclaimTrap spell=ReclaimSpellActorSmoke.spell(h);
                ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c-1,true,2);
                check(spell.quantity()==2&&spell.coopStoredFor(h)==TYPE&&!r.floor.traps.get(c-1).active,"native physical capture and stored trap");
                ReclaimSpellActorSmoke.privacy(r,seat,TYPE);
                ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c,true,1);
                check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"actual native trap spent once");
            }
            verify(r,seat,true);
            check(r.party.combatStats().run(seat).dealt==old&&r.party.combatStats().run(1-seat).dealt==peer
                    &&h.HP==1000&&p.HP==1000,"immediate spawn no player-owned damage or ally conversion");
        }
        static void finish(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian g=all(r).get(0);
            // Explicit fixture accelerates proximity/vitality only; real attack
            // proc, source resolution, native death and pickup remain active.
            h.HP=h.HT=p.HP=p.HT=1000;g.pos=c;
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+1);
            r.party.refreshVision();
            long mine=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            Actor e=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                for(int i=0;i<20&&h.HP==1000;i++)g.attack(h);
                for(int i=0;i<20&&p.HP==1000;i++)g.attack(p);
                Actor.remove(this);return true;
            }};Actor.addDelayed(e,0);CoopTransitionSmoke.advance(r);
            check(h.HP<1000&&p.HP<1000&&r.party.combatStats().run(seat).dealt==mine&&r.party.combatStats().run(1-seat).dealt==other,
                    "real hostile original Guardian can hit both heroes without attributing dealt damage to player");
            // The native class-specific ring bonus uses exactly the actual
            // killer's fixture rank, unlike regular Statue rank+1. The
            // public WEALTH_STATUE gate remains closed.
            h.talents.get(0).put(Talent.WEALTH_STATUE,2);p.talents.get(0).put(Talent.WEALTH_STATUE,1);
            check(h.pointsInTalent(Talent.WEALTH_STATUE)==2&&p.pointsInTalent(Talent.WEALTH_STATUE)==1,"controlled exact distinct unadmitted talent ranks");
            Dungeon.talent_item=24;g.HP=1;g.state=g.PASSIVE;
            Item weapon=g.weapon();CoopWandAreaSmoke.collect(h,new WandOfMagicMissile(),0);r.party.refreshVision();
            CoopWandAreaSmoke.zap(r,h,h.belongings.getItem(WandOfMagicMissile.class),c,true);
            check(!g.isAlive()&&Actor.findById(g.id())==null&&StatueFoundationSmoke.count(r,weapon)==1&&Dungeon.talent_item==25
                    &&r.party.combatStats().run(seat).dealt==mine+1&&r.party.combatStats().run(1-seat).dealt==other,
                    "actual summoned Guardian native lethal owner, shared original cap, one physical weapon");
            Heap heap=r.floor.heaps.get(c);int ring=0;for(Item i:heap.items)if(i instanceof Ring){ring++;check(i.level()==2,"Guardian original actual killer rank (not +1)");}
            check(ring==1,"one native ring");g.die(h);check(StatueFoundationSmoke.count(r,weapon)==1,"duplicate native death no duplicate weapon");
            CoopFirstShopSmoke.moveFixture(r,p,c);r.party.refreshVision();
            for(int n=0;n<2;n++){
                int handle=-1;for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(1-seat).visibleHeaps)if(v.cell==c)handle=v.itemHandle;
                check(handle>0,"actual allowed physical weapon/ring pickup handle");CoopEquipmentSmoke.act(r,p,Kind.PICKUP_ITEM,handle,0,true);
            }
            check(p.belongings.backpack.contains(weapon)&&StatueFoundationSmoke.count(r,weapon)==1,"real native physical weapon retrieved by other seat");
        }
        static void downed(CoopGeneratedRun r,int seat,int c){
            Hero p=r.party.heroes()[1-seat];p.HP=1;CoopTransitionSmoke.kill(r,1-seat);
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian g=all(r).get(0);
            int hp=p.HP;long dealt=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
            Actor e=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                check(!g.attack(p),"native actual hostile delivery blocked for downed body");Actor.remove(this);return true;
            }};Actor.addDelayed(e,0);CoopTransitionSmoke.advance(r);
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&p.HP==hp&&r.party.combatStats().run(seat).dealt==dealt
                    &&r.party.combatStats().run(1-seat).dealt==peer,"downed body protected and no owner attribution");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-guardian-native-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    verify(r,seat,true);finish(r,seat,r.party.heroes()[seat].pos+2);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=fixture(r,seat,mode.equals("natural"));release(r,seat,c,mode.equals("natural"));
                if(mode.equals("write")){try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){room.write(r.checkpoint());}}
                else if(mode.equals("downed"))downed(r,seat,c);
                else finish(r,seat,c);
            }
            System.out.println("PASS native D16 GuardianTrap seat="+seat+" mode="+mode);
        }
    }

    /** Reclaimed original Tengu dart retains exact challenge duration and
     * actual Tengu exemption, while natural D10 boss darts are unchanged. */
    public static final class ReclaimTenguDartSmoke {
        public static long bossSeed(){return CoopTenguSmoke.seed();}
        static final Class<? extends Trap> TYPE=com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap.class;
        public static int fixture(CoopGeneratedRun r,int seat,boolean stronger){
            CoopTransitionSmoke.clearThreats(r);if(stronger)Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w*2+2);h.HP=h.HT=p.HP=p.HT=100;
            ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);check(spell.collect(h.belongings.backpack),"native physical spell");
            Trap t=com.watabou.utils.Reflection.newInstance(TYPE);Level.set(c-1,Terrain.TRAP);r.floor.setTrap(t,c-1).reveal();r.party.refreshVision();return c;
        }
        static void capture(CoopGeneratedRun r,Hero h,int at){
            ReclaimTrap spell=ReclaimSpellActorSmoke.spell(h);int qty=spell.quantity();ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),at,true,2);
            check(spell.coopStoredFor(h)==TYPE&&spell.quantity()==qty&&!r.floor.traps.get(at).active,"actual original physical Tengu dart captured");
        }
        public static int rat(CoopGeneratedRun r,int c){Rat rat=CoopWandAreaSmoke.rat(r,c,100,100);Actor.rebaseCoopActor(rat,1000);return rat.id();}
        static void launch(CoopGeneratedRun r,Hero h,int c){
            ReclaimTrap spell=ReclaimSpellActorSmoke.spell(h);
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c,true,1);
            check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"one exact physical reclaimed Tengu dart spent");
            check(pending(r,h).cooldown()==0,"actual instantly due original VFX launch");
        }
        static com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.PendingDart pending(CoopGeneratedRun r,Hero h){
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.PendingDart d=ReclaimDartSmoke.pending(r,h,true);
            check(d.tengu()&&!d.grim(),"exact original Tengu-specific persisted event type");return d;
        }
        static void effect(CoopGeneratedRun r,int seat,Char target,Char other,boolean hit,boolean stronger){
            Hero h=r.party.heroes()[seat];int before=ReclaimDartSmoke.hp(target),oldPeer=ReclaimDartSmoke.hp(other);
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.PendingDart d=pending(r,h);
            check(r.driver.due()==d,"native VFX priority");
            ReclaimDartSmoke.impact(r,seat,true,target,other,hit,false);
            if(hit){Poison poison=target.buff(Poison.class);
                check(poison!=null&&poison.responsibleChar(target)==h&&poison.iconTextDisplay().equals(stronger?"15":"8"),
                        "actual original exact Tengu poison duration and source");
            }else check(ReclaimDartSmoke.hp(target)==before&&ReclaimDartSmoke.hp(other)==oldPeer&&target.buff(Poison.class)==null,
                    "protected target blocks both delivery and silent retarget");
        }
        static int captureNative(CoopGeneratedRun r,Hero h,boolean negatives){
            int at=-1,approach=-1;
            for(Trap trap:r.floor.traps.valueList())if(trap.getClass()==TYPE&&trap.active&&Actor.findChar(trap.pos)==null){
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=trap.pos+off;
                    if(r.floor.insideMap(c)&&r.floor.adjacent(c,trap.pos)&&r.floor.passable[c]&&!r.floor.pit[c]&&Actor.findChar(c)==null&&r.floor.traps.get(c)==null){at=trap.pos;approach=c;break;}}
                if(at>=0)break;
            }
            check(at>=0,"actual generated native Tengu dart fixture");CoopFirstShopSmoke.moveFixture(r,h,approach);
            Trap original=r.floor.traps.get(at);ReclaimTrap spell=ReclaimSpellActorSmoke.spell(h);
            if(negatives){
                original.hide();r.party.refreshVision();check(!original.visible&&spell.coopCanBegin(h),"public stage capability independent of hidden target");
                ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),at,false,0);check(original.active&&!original.visible,"hidden exact Tengu trap cannot be probed or captured");
                int terrain=r.floor.map[at];Trap foreign=new GrippingTrap();r.floor.setTrap(foreign,at).reveal();Level.set(at,Terrain.TRAP);r.party.refreshVision();
                ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),at,false,0);check(foreign.active&&spell.coopStoredFor(h)==null,"visible otherwise-admitted foreign trap stays closed on boss stage");
                r.floor.setTrap(original,at);Level.set(at,terrain);
            }
            original.reveal();r.party.refreshVision();capture(r,h,at);return at;
        }
        public static int bossPrepare(CoopGeneratedRun r,int seat,boolean stronger){
            if(stronger)Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES;
            CoopTenguSmoke.travelToPrison(r);Hero a=r.party.heroes()[0],b=r.party.heroes()[1],h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HP=h.HT=p.HP=p.HT=1000;ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);check(spell.collect(h.belongings.backpack),"physical reclaim spell");
            check(CoopTenguSmoke.prison(r).state()==com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State.START&&!spell.coopCanBegin(h),"actual pre-boss START still denies empty spell");
            CoopFirstShopSmoke.moveFixture(r,a,CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey.class));
            CoopFirstShopSmoke.act(r,a,Kind.PICKUP_KEY,-1);CoopTenguSmoke.position(r,a,10,22);CoopTenguSmoke.position(r,b,10,21);
            CoopFirstShopSmoke.act(r,a,Kind.UNLOCK,CoopTenguSmoke.cell(r,10,23));CoopTenguSmoke.step(r,a,10,23);CoopTenguSmoke.step(r,a,10,24);
            check(!r.floor.locked&&!spell.coopCanBegin(h),"one entrant does not unlock Reclaim");CoopTenguSmoke.step(r,a,9,24);
            CoopTenguSmoke.position(r,b,10,23);CoopTenguSmoke.step(r,b,10,24);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu t=CoopTenguSmoke.boss(r);
            int initial=t.HP;CoopFirstShopSmoke.damageBoss(r,t,p,10000);CoopTenguSmoke.finishPending(r,t);
            check(t.HP<initial&&t.isAlive()&&!r.floor.traps.valueList().isEmpty(),"actual native boss damage/jump regenerated darts");
            check(Dungeon.depth==10&&r.floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel&&r.floor.locked,"real D10 native first stage and trap-generation jump");
            Actor.rebaseCoopActor(t,1000);captureNative(r,h,true);
            int c=-1;
            for(int x=0;x<r.floor.length();x++)if(r.floor.insideMap(x)&&r.floor.insideMap(x-2)&&r.floor.insideMap(x+1)&&r.floor.adjacent(x,x-1)&&r.floor.adjacent(x,x+1)
                    &&r.floor.passable[x]&&r.floor.passable[x-1]&&r.floor.passable[x-2]&&r.floor.passable[x+1]
                    &&r.floor.traps.get(x)==null&&r.floor.traps.get(x-1)==null&&r.floor.traps.get(x-2)==null&&r.floor.traps.get(x+1)==null
                    &&Actor.findChar(x)==null&&Actor.findChar(x-1)==null&&Actor.findChar(x-2)==null&&Actor.findChar(x+1)==null){c=x;break;}
            check(c>=0,"controlled clear real boss-room geometry");t.pos=c;CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+1);r.party.refreshVision();return c;
        }
        public static void bossImpact(CoopGeneratedRun r,int seat,boolean stronger,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu t=CoopTenguSmoke.boss(r);
            check(t.pos==c&&ReclaimSpellActorSmoke.spell(h).coopStoredFor(h)==TYPE&&Dungeon.depth==10
                    &&CoopTenguSmoke.prison(r).state()==com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State.FIGHT_START,"exact native stage/captured type and real Tengu target cell");
            h.HP=h.HT=p.HP=p.HT=1000;Actor.rebaseCoopActor(t,1000);
            ReclaimDartSmoke.ff(r,true,seat);int before=t.HP;double score=com.shatteredpixel.shatteredpixeldungeon.Statistics.bossScores[1];
            launch(r,h,c);effect(r,seat,p,t,true,stronger);
            check(t.HP==before&&t.buff(Poison.class)==null&&com.shatteredpixel.shatteredpixeldungeon.Statistics.bossScores[1]==score-100
                    &&!com.shatteredpixel.shatteredpixeldungeon.Statistics.qualifiedForBossChallengeBadge,
                    "real Tengu excluded by its original trap predicate, actual eligible hero receives original D10 penalty");
        }
        static void bossCarry(CoopGeneratedRun r,int seat,boolean stronger){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu t=CoopTenguSmoke.boss(r);
            ReclaimTrap spell=ReclaimSpellActorSmoke.spell(h);Buff.detach(p,Poison.class);ReclaimDartSmoke.ff(r,false,seat);
            captureNative(r,h,false);check(spell.quantity()==1&&spell.coopStoredFor(h)==TYPE,"new actual second native capture for carry");
            int bossId=t.id();for(int n=0;CoopTenguSmoke.prison(r).state()==com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State.FIGHT_START;n++){
                check(n<10,"actual native first boss stage progresses");CoopFirstShopSmoke.damageBoss(r,t,h,10000);CoopTenguSmoke.finishPending(r,t);
            }
            check(CoopTenguSmoke.prison(r).state()==com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State.FIGHT_PAUSE&&!spell.coopCanBegin(h)
                    &&spell.coopStoredFor(h)==TYPE,"actual intermission closes stored Tengu dart without consuming");
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),h.pos,false,0);
            CoopTenguSmoke.enterArena(r,bossId);check(!spell.coopCanBegin(h),"actual second boss arena remains closed");
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),h.pos,false,0);
            t=CoopTenguSmoke.boss(r);for(int n=0;CoopTenguSmoke.prison(r).state()==com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State.FIGHT_ARENA;n++){
                check(n<10,"actual native second boss stage progresses");CoopFirstShopSmoke.damageBoss(r,t,p,10000);CoopTenguSmoke.finishPending(r,t);
            }
            check(CoopTenguSmoke.prison(r).state()==com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State.WON&&!r.floor.locked&&!t.isAlive()
                    &&CoopTenguSmoke.countAsh(r)==1&&!spell.coopCanBegin(h),"actual boss death, physical ash, WON boss floor still closed");
            CoopFirstShopSmoke.moveFixture(r,p,CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal.class));
            CoopFirstShopSmoke.act(r,p,Kind.PICKUP_ASH,-1);CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
            check(Dungeon.depth==11&&r.party.ledger().seals()==1&&spell.coopCanBegin(h)&&spell.coopStoredFor(h)==TYPE&&spell.quantity()==1,
                    "actual native D11 transition preserves exact captured subtype and owner");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w+2);
            Rat enemy=(Rat)Actor.findById(rat(r,c));ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c,true,1);
            check(ReclaimSpellActorSmoke.spell(h)==null,"last exact physically stored spell spent after transition");effect(r,seat,enemy,p,true,stronger);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean stronger=Boolean.parseBoolean(args[1]);String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tengu-dart-native-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                if(mode.equals("read-boss")){bossImpact(r,seat,stronger,h.pos+2);bossCarry(r,seat,stronger);}
                else {Char enemy=Actor.findChar(h.pos+2);check(enemy instanceof Rat,"real restored native rat");
                check(Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES)==stronger,"persisted original challenge");
                if(mode.equals("read-pending"))effect(r,seat,enemy,p,true,stronger);
                else {check(enemy.buff(Poison.class).iconTextDisplay().equals(stronger?"15":"8"),"persisted original duration");ReclaimDartSmoke.poisonTick(r,seat,enemy,false);}}
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(mode.startsWith("boss")?CoopTenguSmoke.seed():123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.startsWith("boss")){
                    int c=bossPrepare(r,seat,stronger);
                    if(mode.equals("boss-write"))ReclaimDartSmoke.save(r,args[3]);
                    else {bossImpact(r,seat,stronger,c);bossCarry(r,seat,stronger);}
                }else{
                    int c=fixture(r,seat,stronger),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];capture(r,h,c-1);
                    boolean ally=mode.equals("safe")||mode.equals("ff")||mode.equals("revoked"),revoked=mode.equals("revoked"),downed=mode.equals("downed");
                    if(ally||downed)CoopFirstShopSmoke.moveFixture(r,p,c);
                    if(downed){p.HP=1;CoopTransitionSmoke.kill(r,1-seat);}
                    Rat enemy=(Rat)Actor.findById(rat(r,ally||downed?c+w:c));Char target=ally?p:enemy,other=ally?enemy:p;
                    if(ally&&!mode.equals("safe"))ReclaimDartSmoke.ff(r,true,seat);
                    launch(r,h,c);check(ReclaimDartSmoke.hp(target)==100&&target.buff(Poison.class)==null,"actual delayed Tengu dart no inline effect");
                    if(revoked)ReclaimDartSmoke.ff(r,false,seat);
                    if(mode.equals("owner-down")){h.HP=1;h.damage(h.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);check(r.party.life(seat)==CoopParty.Life.DOWNED,"controlled actual caster downed after committed VFX");}
                    if(mode.equals("write-pending"))ReclaimDartSmoke.save(r,args[3]);
                    else {boolean hit=!mode.equals("safe")&&!revoked;effect(r,seat,target,other,hit,stronger);
                        if(mode.equals("write-poison"))ReclaimDartSmoke.save(r,args[3]);
                        else if(hit)ReclaimDartSmoke.poisonTick(r,seat,target,ally);}
                }
            }
            System.out.println("PASS native Tengu reclaimed dart seat="+seat+" stronger="+stronger+" mode="+mode);
        }
    }

    /** Real authority chasm arrival: one physical item, or the exact native
     * passive shatter callback, consumed only by a committed floor change. */
    public static final class ChasmDeliverySmoke {
        static final int TEST_LEVEL=7,FIRE_AMOUNT=37;
        static final String[] BOTTLES={
            "PotionOfExperience","PotionOfHaste","PotionOfHealing","PotionOfInvisibility","PotionOfMindVision","PotionOfPurity",
            "exotic.PotionOfDivineInspiration","exotic.PotionOfDragonsBreath","exotic.PotionOfEarthenArmor",
            "exotic.PotionOfMagicalSight","exotic.PotionOfMastery","exotic.PotionOfShielding","exotic.PotionOfStamina",
            "elixirs.ElixirOfAquaticRejuvenation","elixirs.ElixirOfArcaneArmor","elixirs.ElixirOfDragonsBlood",
            "elixirs.ElixirOfFeatherFall","elixirs.ElixirOfIcyTouch","elixirs.ElixirOfMight","elixirs.ElixirOfToxicEssence"};
        static Shortsword sword(){Shortsword item=new Shortsword();item.level(TEST_LEVEL);item.identify(false);return item;}
        static boolean proof(Item item){return item.getClass()==Shortsword.class&&item.level()==TEST_LEVEL;}
        static Item queued(){
            java.util.ArrayList<Item> q=Dungeon.droppedItems.get(Dungeon.droppedItemsKeyForLocation(2,0));
            Item item=null;check(q!=null,"original physical chasm queue exists");
            for(Item next:q)if(proof(next)){check(item==null,"one exact physical chasm queue weapon");item=next;}
            check(item!=null,"actual native physical item in queue");return item;
        }
        static int emptyChasm(CoopGeneratedRun r){
            int cell=CoopItemTransferSmoke.freshCell(r,r.party.heroes()[0]);Level.set(cell,Terrain.CHASM);return cell;
        }
        public static void prepare(CoopGeneratedRun r,int seat,boolean pitfall){
            check(Dungeon.depth==1&&Dungeon.branch==0,"actual original D1");CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Item item=sword();owner.HP=owner.HT=p.HP=p.HT=100;
            if(pitfall){
                int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                CoopFirstShopSmoke.moveFixture(r,owner,c-w);CoopFirstShopSmoke.moveFixture(r,p,c+2);
                check(item.collect(owner.belongings.backpack),"controlled original owned physical gear");
                CoopEquipmentSmoke.act(r,owner,Kind.DROP_ITEM,handle(r,owner,item),1,true);
                check(r.floor.heaps.get(owner.pos).items.contains(item),"actual native owner drop before trap");
                CoopFirstShopSmoke.moveFixture(r,owner,c-1);
                Level.set(c,Terrain.SECRET_TRAP);Trap pit=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap();
                r.floor.setTrap(pit,c);pit.hide();r.party.refreshVision();CoopEquipmentSmoke.act(r,owner,Kind.CELL,c,0,true);
                Actor timer=null;for(Actor actor:Actor.all()) if(actor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit){
                    check(timer==null,"one native hidden pitfall timer");timer=actor;
                }
                check(timer!=null,"actual original hidden Pitfall action schedules timer");ReclaimDartSmoke.next(r,timer);
                check(r.floor.heaps.get(c-w)==null&&Dungeon.depth==1,"actual environmental collapse transfers physical gear");
            }else{
                int c=emptyChasm(r);r.floor.drop(item,c);check(r.floor.heaps.get(c)==null,"native natural chasm no heap on originating cell");
            }
            check(queued()==item,"same original physical item, not clone");
        }
        static int find(CoopGeneratedRun r,Item item){
            int cell=-1;for(Heap heap:r.floor.heaps.valueList())for(Item next:heap.items)if(proof(next)){
                check(cell==-1&&(item==null||item==next),"one original physical gear in destination");cell=heap.pos;
            }
            check(cell>=0,"native D2 original physical heap missing");return cell;
        }
        static void leave(CoopGeneratedRun r,LevelTransition.Type type,int depth){
            CoopTransitionSmoke.clearThreats(r);LevelTransition t=CoopTransitionSmoke.stair(r.floor,type);
            CoopTransitionSmoke.place(r,t);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,t);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==depth,"actual two-seat transition to D"+depth);
        }
        static boolean delivered(){
            java.util.ArrayList<Item> q=Dungeon.droppedItems.get(Dungeon.droppedItemsKeyForLocation(2,0));
            if(q!=null)for(Item item:q)if(proof(item))return false;return true;
        }
        static int arrive(CoopGeneratedRun r,Item item){
            leave(r,LevelTransition.Type.REGULAR_EXIT,2);check(delivered(),"authority drains exact physical destination queue");return find(r,item);
        }
        static void recover(CoopGeneratedRun r,int seat,Item item){
            int cell=find(r,item);Hero peer=r.party.heroes()[1-seat],owner=r.party.heroes()[seat];
            if(item==null)for(Item i:r.floor.heaps.get(cell).items)if(proof(i))item=i;
            check(item!=null&&delivered(),"actual physical gear delivered");CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.moveFixture(r,peer,cell);
            for(int n=0;!peer.belongings.contains(item)&&n<10;n++){int top=ground(r,cell);check(top>0,"native ground capability");CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,top,0,true);}
            check(peer.belongings.contains(item)&&!owner.belongings.contains(item)&&r.party.ownerOf(item)==peer,"only actual retrieving peer owns shared loot");
            leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)check(!proof(i),"no clone on revisiting real floor");
            int n=0;for(Hero h:r.party.heroes())for(Item i:h.belongings)if(proof(i))n++;
            check(n==1&&peer.belongings.contains(item)&&delivered(),"single physical gear survives actual return");
        }
        public static int networkStair(CoopGeneratedRun r,int seat,String family)throws Exception{
            if(family.equals("direct"))prepare(r,seat,false);else prepareBottle(r,family);
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);CoopTransitionSmoke.place(r,t);return t.cell();
        }
        public static void networkVerify(CoopGeneratedRun r,String family){
            check(Dungeon.depth==2,"actual authenticated native destination");
            if(family.equals("direct"))check(delivered()&&find(r,null)>=0,"actual authenticated transition delivers original physical object");
            else {
                check(Dungeon.droppedItems.get(2)==null,"exact native physical bottle consumed, not duplicated");
                Fire fire=(Fire)r.floor.blobs.get(Fire.class);int n=0;
                for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&(r.floor.passable[c]||c==r.floor.entrance()))n++;
                check(fire!=null&&(family.equals("PotionOfPurity")?fire.volume<(n-1)*FIRE_AMOUNT:fire.volume==(n-1)*FIRE_AMOUNT),
                        "actual native callback clears original destination fire over real authenticated transition");
            }
        }
        static Potion bottle(String name)throws Exception{
            @SuppressWarnings("unchecked") Class<? extends Potion> type=(Class<? extends Potion>)Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.potions."+name);
            return com.watabou.utils.Reflection.newInstance(type);
        }
        /** Retain a genuine original D2 with delayed Fire everywhere a native
         * arrival can legally select, then queue an actual physical bottle
         * on D1. Only the native shatter callback can clear this test fire. */
        static void prepareBottle(CoopGeneratedRun r,String name)throws Exception{
            CoopTransitionSmoke.clearThreats(r);leave(r,LevelTransition.Type.REGULAR_EXIT,2);CoopTransitionSmoke.clearThreats(r);
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(r,t);CoopTransitionSmoke.untilHero(r);
            Fire fire=(Fire)r.floor.blobs.get(Fire.class);if(fire!=null)fire.fullyClear();
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&(r.floor.passable[c]||c==r.floor.entrance()))
                fire=Blob.seed(c,FIRE_AMOUNT,Fire.class);
            check(fire!=null&&fire.volume>0,"real native retained destination fire");
            if(!Actor.all().contains(fire))com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(fire);
            Actor.rebaseCoopActor(fire,1000);
            CoopTransitionSmoke.vote(r,t);check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==1,"native return with retained delayed fire");
            Potion item=bottle(name);check(item.coopChasmShatterAllowed(),"exact tested passive bottle family");item.quantity(2);
            r.floor.drop(item,emptyChasm(r));
            java.util.ArrayList<Item> queue=Dungeon.droppedItems.get(2);
            check(queue!=null&&queue.contains(item)&&item.quantity()==2,"actual physical bottle stack fell to queue");
        }
        static void verifyBottle(CoopGeneratedRun r,String name,int seat)throws Exception{
            Item selected=null;for(Item item:Dungeon.droppedItems.get(2))if(item.getClass()==bottle(name).getClass())selected=item;
            check(selected!=null&&selected.quantity()==2,"actual native queued bottle stack");
            Hero stale=r.party.heroes()[seat];
            java.lang.reflect.Field user=Item.class.getDeclaredField("curUser"),cur=Item.class.getDeclaredField("curItem"),owner=Potion.class.getDeclaredField("coopEffectOwner");
            user.setAccessible(true);cur.setAccessible(true);owner.setAccessible(true);
            Object oldUser=user.get(null),oldItem=cur.get(null),oldOwner=owner.get(null);
            Item staleItem=new SmallRation();int hp0=r.party.heroes()[0].HP,hp1=r.party.heroes()[1].HP;
            try{
                user.set(null,stale);cur.set(null,staleItem);owner.set(null,stale);
                leave(r,LevelTransition.Type.REGULAR_EXIT,2);
                check(user.get(null)==stale&&cur.get(null)==staleItem&&owner.get(null)==stale,"exact unrelated static item context restored");
            }finally{user.set(null,oldUser);cur.set(null,oldItem);owner.set(null,oldOwner);}
            check(r.party.heroes()[0].HP==hp0&&r.party.heroes()[1].HP==hp1,"arrival did not drink or deal damage to either seat");
            java.util.ArrayList<Item> queue=Dungeon.droppedItems.get(2);
            check(queue==null||!queue.contains(selected),"exact native bottle consumed once by arrival");
            for(Heap heap:r.floor.heaps.valueList())check(!heap.items.contains(selected),"not replaced by physical pickup");
            for(Hero h:r.party.heroes())check(!h.belongings.contains(selected),"no private transfer or drink");
            Fire fire=(Fire)r.floor.blobs.get(Fire.class);check(fire!=null,"actual native fire object retained");
            int n=0,cleared=0,volume=0;boolean[] empty=new boolean[r.floor.length()];
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&(r.floor.passable[c]||c==r.floor.entrance())){
                n++;int value=fire.cur[c];check(value==0||value==FIRE_AMOUNT,"no actor tick or false effect");
                if(value==0){empty[c]=true;cleared++;}volume+=value;
            }
            check(fire.volume==volume&&n>cleared,"exact native fire volume");
            if(name.equals("PotionOfPurity")){
                boolean shape=false;
                for(int c=0;c<r.floor.length()&&!shape;c++)if(empty[c]){
                    com.watabou.utils.PathFinder.buildDistanceMap(c,com.watabou.utils.BArray.not(r.floor.solid,null),3);
                    boolean matches=true;
                    for(int cell=0;cell<r.floor.length();cell++)if(r.floor.insideMap(cell)&&(r.floor.passable[cell]||cell==r.floor.entrance()))
                        if(empty[cell]!=(com.watabou.utils.PathFinder.distance[cell]<Integer.MAX_VALUE)){matches=false;break;}
                    if(matches)shape=true;
                }
                check(cleared>1&&shape,"actual original radius-three Purity area, not just single splash");
            }else check(cleared==1,"actual original single-cell splash shatters entire physical stack once");
            // Revisit without a new queued bottle: no repeat of native effect.
            leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            check(((Fire)r.floor.blobs.get(Fire.class)).volume==volume,"no replay of shatter on genuine return");
        }
        static void mixed(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);int cell=emptyChasm(r);Item strength=new PotionOfStrength().quantity(2),frost=new PotionOfFrost();
            Item seed=new com.shatteredpixel.shatteredpixeldungeon.plants.Icecap.Seed(),honey=new com.shatteredpixel.shatteredpixeldungeon.items.Honeypot();
            for(Item i:new Item[]{strength,frost,seed,honey})r.floor.drop(i,cell);
            leave(r,LevelTransition.Type.REGULAR_EXIT,2);check(Dungeon.droppedItems.get(2).equals(java.util.Arrays.asList(frost,seed)),"retain exact unaudited special queue in native order");
            boolean pot=false;for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)
                if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot)pot=true;
            check(pot,"mixed chasm native broken pot arrived with the physical loot");
            Heap found=null;for(Heap heap:r.floor.heaps.valueList())if(heap.items.contains(strength)){check(found==null,"native strength not duplicated");found=heap;}
            check(found!=null&&strength.quantity()==2,"native Strength exception delivers physical stack");
            Hero peer=r.party.heroes()[1-seat];CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.moveFixture(r,peer,found.pos);
            for(int i=0;!peer.belongings.contains(strength)&&i<10;i++)CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,ground(r,found.pos),0,true);
            check(peer.belongings.contains(strength)&&strength.quantity()==2,"actual shared Strength stack retrieved");
            Item d3=sword();r.floor.drop(d3,emptyChasm(r));check(Dungeon.droppedItems.get(3).contains(d3),"physical other-depth queue isolated");
            leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);Item d2=sword();r.floor.drop(d2,emptyChasm(r));leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            check(find(r,d2)>=0&&Dungeon.droppedItems.get(3).contains(d3)&&Dungeon.droppedItems.get(2).equals(java.util.Arrays.asList(frost,seed)),"retained floor delivery and unrelated queued items conserved");
            leave(r,LevelTransition.Type.REGULAR_EXIT,3);check(find(r,d3)>=0&&Dungeon.droppedItems.get(3)==null,"exact next-destination original item arrives");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1],mode=args[2];boolean physical=family.equals("direct")||family.equals("pitfall");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-chasm-arrival-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                if(physical){Item item=null;if(mode.equals("read-queue")){item=queued();arrive(r,item);}recover(r,seat,item);}
                else verifyBottle(r,family,seat);
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(family.equals("mixed"))mixed(r,seat);
                else if(physical){prepare(r,seat,family.equals("pitfall"));Item item=queued();if(mode.equals("write-queue"))ReclaimDartSmoke.save(r,args[3]);
                    else {arrive(r,item);if(mode.equals("write-arrival"))ReclaimDartSmoke.save(r,args[3]);else recover(r,seat,item);}}
                else {prepareBottle(r,family);if(mode.equals("write-queue"))ReclaimDartSmoke.save(r,args[3]);else verifyBottle(r,family,seat);}
            }
            System.out.println("PASS native actual Chasm delivery seat="+seat+" family="+family+" mode="+mode);
        }
    }


    /** Actual two-seat native natural Honeypot arrival and its native
     * physical broken-pot/hostile Bee custody. No class impersonation. */
    public static final class ChasmHoneySmoke {
        static void talent(CoopGeneratedRun r,int seat){
            Hero slime=r.party.heroes()[seat];
            check(slime.heroClass==HeroClass.SLIMEGIRL,"actual generated Slime class");
            // HONEY_FISH survives in legacy source, not in the current
            // native available tier list. Do not fabricate a player rank.
            check(slime.pointsInTalent(Talent.HONEY_FISH)==0,"no legacy talent injected");
            for(Hero h:r.party.heroes())h.HP=h.HT=100;
        }
        static Bee bee(CoopGeneratedRun r){
            Bee found=null;
            for(Mob m:r.floor.mobs)if(m instanceof Bee){
                check(found==null,"exact single native Bee");found=(Bee)m;
            }
            check(found!=null&&found.isAlive()&&found.alignment==Char.Alignment.ENEMY
                    &&Actor.findById(found.id())==found,"actual registered native hostile Bee");
            return found;
        }
        static Honeypot.ShatteredPot pot(CoopGeneratedRun r,Bee b){
            check(b.potPos()>=0&&r.floor.insideMap(b.potPos())&&b.potHolderID()==-1,"natural Bee has physical ground pot, no owner");
            Heap heap=r.floor.heaps.get(b.potPos());check(heap!=null,"actual associated broken-pot heap");
            Honeypot.ShatteredPot found=null;int n=0;
            for(Heap h:r.floor.heaps.valueList())for(Item item:h.items){
                if(item instanceof Honeypot.ShatteredPot){n+=item.quantity();if(h==heap)found=(Honeypot.ShatteredPot)item;}
            }
            check(found!=null&&found.quantity()==1&&n==1,"native original whole stack makes one physical broken pot");return found;
        }
        public static void prepare(CoopGeneratedRun r,int seat){
            talent(r,seat);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            CoopTransitionSmoke.clearThreats(r);
            for(Heap heap:r.floor.heaps.valueList())for(Item i:new java.util.ArrayList<>(heap.items))
                if(i instanceof Honeypot||i instanceof Honeypot.ShatteredPot)heap.remove(i);
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);
            Honeypot item=new Honeypot();item.quantity(2);
            r.floor.drop(item,ChasmDeliverySmoke.emptyChasm(r));
            check(Dungeon.droppedItems.get(2).contains(item)&&item.quantity()==2,"real native physical honeypot chasm queue");
        }
        public static int networkStair(CoopGeneratedRun r,int seat){
            prepare(r,seat);
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);CoopTransitionSmoke.place(r,t);
            return t.cell();
        }
        public static void networkVerify(CoopGeneratedRun r){
            check(Dungeon.depth==2&&Dungeon.droppedItems.get(2)==null,"actual natural pot queue consumed on exact destination");
            Bee b=bee(r);pot(r,b);
            for(Mob m:r.floor.mobs)check(!(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha),"no false Slime source talent on natural pot");
        }
        static Bee arrive(CoopGeneratedRun r){
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);networkVerify(r);return bee(r);
        }
        static void custody(CoopGeneratedRun r,int seat,Bee b){
            Honeypot.ShatteredPot item=pot(r,b);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            h.HP=h.HT=peer.HP=peer.HT=100;
            int cell=b.potPos();
            // Move only test actors, real Bee stays a native active enemy.
            if(b.pos==cell)b.pos=CoopItemTransferSmoke.freshCell(r,h);
            Actor.rebaseCoopActor(b,100);
            CoopFirstShopSmoke.moveFixture(r,h,cell);
            for(int n=0;!h.belongings.contains(item)&&n<10;n++)CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,ground(r,cell),0,true);
            check(h.belongings.contains(item)&&!peer.belongings.contains(item)&&r.party.ownerOf(item)==h
                    &&b.potHolderID()==h.id()&&b.potPos()==-1,"actual owner retrieval retargets exact hostile Bee");
            CoopEquipmentSmoke.act(r,h,Kind.DROP_ITEM,handle(r,h,item),1,true);
            check(b.potPos()==h.pos&&b.potHolderID()==-1&&r.floor.heaps.get(h.pos).items.contains(item),"actual physical drop releases holder");
            cell=h.pos;CoopFirstShopSmoke.moveFixture(r,h,CoopItemTransferSmoke.freshCell(r,h));CoopFirstShopSmoke.moveFixture(r,peer,cell);
            CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,ground(r,cell),0,true);
            check(peer.belongings.contains(item)&&r.party.ownerOf(item)==peer&&b.potHolderID()==peer.id()&&b.potPos()==-1,
                    "actual shared custody transfer is seat independent");
            b.pos=CoopTransitionSmoke.adjacent(r.floor,peer.pos);b.state=b.HUNTING;r.party.refreshVision();
            Actor.rebaseCoopActor(b,0f);
            ReclaimDartSmoke.next(r,b);
            check(b.enemy()==peer,"actual original Bee AI targets current pot holder despite FF default off");
        }
        static void edge(CoopGeneratedRun r,int seat,boolean blocked){
            talent(r,seat);CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);
            if(blocked){
                int w=r.floor.width();CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,peer,c+2);
                for(int n:new int[]{-w,-1,1,w})Level.set(c+n,Terrain.WALL);
                Honeypot intact=new Honeypot();intact.quantity(2);
                intact.shatterForCoopChasmArrival(c);
                check(r.floor.heaps.get(c)!=null&&r.floor.heaps.get(c).items.contains(intact)&&intact.quantity()==2,"native blocked spawn returns exact intact stack");
                for(Mob m:r.floor.mobs)check(!(m instanceof Bee),"no fake Bee from intact fallback");
            }else {
                // A legal native selected destination with a locked chest:
                // directly exercise the real arrival callback and native
                // Level.drop redirect, not RNG or a replacement algorithm.
                Heap locked=r.floor.drop(new SmallRation(),c);locked.type=Heap.Type.LOCKED_CHEST;
                Bee preexisting=new Bee();preexisting.spawn(Dungeon.scalingDepth());preexisting.pos=c-2;preexisting.HP=preexisting.HT;
                preexisting.setPotInfo(c,null);r.floor.mobs.add(preexisting);Actor.addDelayed(preexisting,100);
                new Honeypot().shatterForCoopChasmArrival(c);
                Bee spawned=null;for(Mob m:r.floor.mobs)if(m instanceof Bee&&m!=preexisting){check(spawned==null,"single actually created Bee");spawned=(Bee)m;}
                check(spawned!=null&&spawned.potPos()!=c&&spawned.potHolderID()==-1
                        &&preexisting.potPos()==c,"only newly created native Bee follows redirected pot");
                check(r.floor.heaps.get(c)==locked&&locked.type==Heap.Type.LOCKED_CHEST,"original locked chest conserved");
                pot(r,spawned);
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-honey-arrival-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                CoopChainsSmoke.CoopHoneySmoke.connect(r);talent(r,seat);
                Bee b;if(mode.equals("read-queue"))b=arrive(r);else {networkVerify(r);b=bee(r);}
                custody(r,seat,b);
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,seat==1?HeroClass.SLIMEGIRL:HeroClass.WARRIOR)){
                if(mode.equals("redirect")||mode.equals("blocked"))edge(r,seat,mode.equals("blocked"));
                else {
                    prepare(r,seat);if(mode.equals("write-queue"))ReclaimDartSmoke.save(r,args[2]);
                    else {Bee b=arrive(r);if(mode.equals("write-arrival"))ReclaimDartSmoke.save(r,args[2]);else custody(r,seat,b);}
                }
            }
            System.out.println("PASS native actual Chasm Honeypot seat="+seat+" mode="+mode);
        }
    }


    /** Native environmental chasm seed arrival: original plant/terrain,
     * physical whole stack, later actual pressure and protected body guards. */
    public static final class ChasmSeedSmoke {
        static final String[] FAMILIES={"Sungrass","Earthroot","Starflower","Mageroyal","Swiftthistle"};
        static com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed seed(String name)throws Exception{
            @SuppressWarnings("unchecked") Class<? extends com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed> type=
                (Class<? extends com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed>)Class.forName("com.shatteredpixel.shatteredpixeldungeon.plants."+name+"$Seed");
            return com.watabou.utils.Reflection.newInstance(type);
        }
        static Class<?> plantType(String name)throws Exception{return Class.forName("com.shatteredpixel.shatteredpixeldungeon.plants."+name);}
        static Buff effect(Char h,String family){
            switch(family){
                case "Sungrass":return h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);
                case "Earthroot":return h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class);
                case "Starflower":return h.buff(Bless.class);
                case "Mageroyal":return h.buff(Weakness.class);
                case "Swiftthistle":return h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class);
                case "Blindweed":return h.buff(Blindness.class);
                case "Stormvine":return h.buff(Vertigo.class);
                case "Sorrowmoss":return h.buff(Poison.class);
                default:throw new AssertionError("unknown test family");
            }
        }
        public static void prepare(CoopGeneratedRun r,String family,boolean challenge)throws Exception{
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);CoopTransitionSmoke.clearThreats(r);
            for(com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant:r.floor.plants.valueList())r.floor.uproot(plant.pos);
            for(Heap heap:r.floor.heaps.valueList())for(Item i:new java.util.ArrayList<>(heap.items))
                if(i.getClass()==seed(family).getClass()||family.equals("BlandfruitBush")&&i.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit.class)heap.remove(i);
            if(hazardFamily(family)){
                for(Class<? extends Blob> type:java.util.Arrays.<Class<? extends Blob>>asList(Fire.class,ToxicGas.class,Freezing.class)){
                    Blob b=r.floor.blobs.get(type);if(b!=null)b.fullyClear();
                }
            }
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);
            if(challenge)Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HERBALISM;
            com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed item=seed(family);
            int units=family.equals("Rotberry")||family.equals("BlandfruitBush")?1:2;item.quantity(units);
            check(item.coopChasmPlantAllowed(),"exact reviewed seed family");
            r.floor.drop(item,ChasmDeliverySmoke.emptyChasm(r));
            check(Dungeon.droppedItems.get(2).contains(item)&&item.quantity()==units,"actual physical whole seed stack fell");
        }
        public static int networkStair(CoopGeneratedRun r,String family)throws Exception{
            prepare(r,family,false);
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);CoopTransitionSmoke.place(r,t);return t.cell();
        }
        static com.shatteredpixel.shatteredpixeldungeon.plants.Plant planted(CoopGeneratedRun r,String family)throws Exception{
            check(Dungeon.depth==2&&Dungeon.droppedItems.get(2)==null,"actual original destination drains exact seed queue");
            com.shatteredpixel.shatteredpixeldungeon.plants.Plant found=null;
            for(com.shatteredpixel.shatteredpixeldungeon.plants.Plant p:r.floor.plants.valueList())if(p.getClass()==plantType(family)){
                check(found==null,"one original native plant from whole stack");found=p;
            }
            check(found!=null&&r.floor.insideMap(found.pos)&&r.floor.plants.get(found.pos)==found,"actual native planted floor entity");
            for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)check(i.getClass()!=seed(family).getClass(),"no duplicate physical seed heap");
            for(Hero h:r.party.heroes())check(h.belongings.getItem(seed(family).getClass())==null,
                    "no forced personal physical transfer");
            return found;
        }
        public static void networkVerify(CoopGeneratedRun r,String family)throws Exception{planted(r,family);}
        static boolean hazardFamily(String family){return family.equals("Firebloom")||family.equals("Rotberry")||family.equals("BlandfruitBush");}
        static Class<? extends Blob> hazardType(String family){
            return family.equals("Firebloom")?Fire.class:ToxicGas.class;
        }
        static Hero hazardOwner(Blob field,int cell){
            return field instanceof Fire?((Fire)field).provenOwnerAt(cell):((ToxicGas)field).provenOwnerAt(cell);
        }
        static Char hazardSource(Blob field,int cell,Char victim){
            return field instanceof Fire?((Fire)field).provenSourceAt(cell,victim):((ToxicGas)field).provenSourceAt(cell,victim);
        }
        static int hazardAmount(String family){return family.equals("Firebloom")?2:100;}
        static int physicalOutputCount(CoopGeneratedRun r,String family){
            Class<?> expected=family.equals("Rotberry")?com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry.Seed.class:
                    com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit.class;
            int count=0;for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)if(i.getClass()==expected)count+=i.quantity();
            return count;
        }
        static void actualHazardTick(CoopGeneratedRun r,int seat,String family,int cell){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Blob field=r.floor.blobs.get(hazardType(family));
            check(field!=null&&field.cur[cell]==hazardAmount(family)&&hazardSource(field,cell,h)==null
                    &&Actor.findById(field.id())==field&&!r.party.friendlyFire(),"exact native natural field amount, registered actor, no false signed owner");
            int hp=h.HP,other=peer.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            ReclaimDartSmoke.next(r,field);
            if(family.equals("Firebloom")){
                Burning burn=h.buff(Burning.class);
                check(burn!=null&&burn.responsibleChar(h)==null&&peer.buff(Burning.class)==null,"actual native environmental burn despite FF off");
                ReclaimDartSmoke.next(r,burn);
            }
            check(h.HP<hp&&peer.HP==other&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "actual natural native harm without player attribution");
        }
        static int hazardPressure(CoopGeneratedRun r,int seat,String family)throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant=planted(r,family);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];h.HP=h.HT=peer.HP=peer.HT=100;
            int cell=plant.pos;CoopTransitionSmoke.clearThreats(r);
            int far=-1;for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                    &&r.floor.traps.get(i)==null&&Actor.findChar(i)==null&&r.floor.distance(i,cell)>4){far=i;break;}
            check(far>=0,"actual isolated other-seat fixture");CoopFirstShopSmoke.moveFixture(r,peer,far);
            int near=CoopTransitionSmoke.adjacent(r.floor,cell);CoopFirstShopSmoke.moveFixture(r,h,near);
            if(r.floor.traps.get(cell)!=null){r.floor.traps.remove(cell);Level.set(cell,Terrain.GRASS);}
            CoopEquipmentSmoke.act(r,h,Kind.CELL,cell,0,true);
            check(h.pos==cell&&r.floor.plants.get(cell)==null,"actual movement triggered native hazard/fruit plant");
            if(family.equals("BlandfruitBush")||family.equals("Rotberry")){
                check(physicalOutputCount(r,family)==1,"exact native one physical regenerated seed or fruit");
                Heap heap=r.floor.heaps.get(cell);check(heap!=null,"native output at plant cell");
                Class<?> expected=family.equals("Rotberry")?com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry.Seed.class:com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit.class;
                Item result=null;for(Item i:heap.items)if(i.getClass()==expected)result=i;
                check(result!=null&&result.quantity()==1&&!h.belongings.contains(result)&&!peer.belongings.contains(result),"shared physical output, not conjured personal inventory");
            }
            if(!family.equals("BlandfruitBush")){
                Blob field=r.floor.blobs.get(hazardType(family));
                check(field!=null&&field.cur[cell]==hazardAmount(family)&&hazardOwner(field,cell)==null,"exact native ownerless hazard field at actual trigger");
            }
            return cell;
        }
        static void resolveHazard(CoopGeneratedRun r,int seat,String family,int cell){
            Hero h=r.party.heroes()[seat];
            if(!family.equals("BlandfruitBush"))actualHazardTick(r,seat,family,cell);
            if(!family.equals("Firebloom")){
                // Original quest seed/fruit is a real physical shared heap,
                // and the pressing player's subsequent pickup spends native time.
                Heap heap=r.floor.heaps.get(cell);
                Class<?> expected=family.equals("Rotberry")?com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry.Seed.class:com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit.class;
                Item result=null;for(Item i:heap.items)if(i.getClass()==expected)result=i;
                check(result!=null,"actual output persisted");for(int n=0;!h.belongings.contains(result)&&n<10;n++)CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,ground(r,cell),0,true);
                check(h.belongings.contains(result)&&r.party.ownerOf(result)==h,"actual native physical output pickup by pressing seat");
            }
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            check(r.floor.plants.get(cell)==null&&Dungeon.droppedItems.get(2)==null,"no original plant replay on real return");
            if(!family.equals("Firebloom"))check(physicalOutputCount(r,family)==0,"no duplicate original physical output on revisit");
        }
        static void writeHazard(CoopGeneratedRun r,int seat,String family,String path)throws Exception{
            int cell=hazardPressure(r,seat,family);
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("seed_hazard_cell",cell);
                if(!family.equals("BlandfruitBush")){
                    Blob field=r.floor.blobs.get(hazardType(family));b.put("seed_hazard_id",field.id());b.put("seed_hazard_deadline",Actor.absoluteTime()+field.cooldown());
                }
                room.write(b);
            }
        }
        static void readHazard(CoopGeneratedRun r,int seat,String family,com.watabou.utils.Bundle b){
            int cell=b.getInt("seed_hazard_cell");check(r.party.heroes()[seat].pos==cell&&r.floor.plants.get(cell)==null&&Dungeon.droppedItems.get(2)==null,"actual triggered plant checkpoint, no replay");
            if(!family.equals("BlandfruitBush")){
                Blob field=r.floor.blobs.get(hazardType(family));check(field!=null&&field.id()==b.getInt("seed_hazard_id")&&Math.abs(Actor.absoluteTime()+field.cooldown()-b.getFloat("seed_hazard_deadline"))<.001f,"actual native hazard actor and exact due deadline restored");
            }
            resolveHazard(r,seat,family,cell);
        }
        static void mixHazard(CoopGeneratedRun r,int seat,String family)throws Exception{
            CoopTransitionSmoke.clearThreats(r);Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int cell=CoopItemTransferSmoke.freshCell(r,owner);check(Actor.findChar(cell)==null,"actual empty mixed source cell");
            Blob previous=family.equals("Firebloom")?Fire.seedFromCast(cell,3,owner):ToxicGas.seedFromCast(cell,3,owner);
            check(hazardOwner(previous,cell)==owner,"controlled prior proven native field");
            final com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed unit=seed(family);
            CoopDM300Smoke.event(r,()->{
                r.floor.plant(unit,cell);r.floor.pressCell(cell);
                check(r.floor.plants.get(cell)==null,"real ordinary empty-cell native pressure");
            });
            check(previous.cur[cell]==hazardAmount(family)+3&&hazardOwner(previous,cell)==null,"exact native amount added with mixed provenance revocation");
            if(family.equals("Rotberry"))check(physicalOutputCount(r,family)==1,"native regenerated unique seed, not duplicated");
        }
        static void consume(CoopGeneratedRun r,int seat,String family)throws Exception{consume(r,seat,family,false);}
        static void consume(CoopGeneratedRun r,int seat,String family,boolean statusOnly)throws Exception{
            if(hazardFamily(family)){resolveHazard(r,seat,family,hazardPressure(r,seat,family));return;}
            com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant=planted(r,family);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];h.HP=h.HT=peer.HP=peer.HT=100;
            int cell=plant.pos;CoopTransitionSmoke.clearThreats(r);
            // Preserve the genuine native plant; isolate the pressure test
            // from unrelated generated occupants and a concurrent trap.
            if(Actor.findChar(cell)==peer)CoopFirstShopSmoke.moveFixture(r,peer,CoopItemTransferSmoke.freshCell(r,peer));
            int near=CoopTransitionSmoke.adjacent(r.floor,cell);
            CoopFirstShopSmoke.moveFixture(r,h,near);
            if(r.floor.traps.get(cell)!=null){r.floor.traps.remove(cell);Level.set(cell,Terrain.GRASS);}
            check(effect(h,family)==null&&effect(peer,family)==null,"clean personal activation fixture");
            if(family.equals("Mageroyal")){Buff.prolong(h,Weakness.class,100f);Buff.prolong(peer,Weakness.class,100f);}
            CoopEquipmentSmoke.act(r,h,Kind.CELL,cell,0,true);
            check(h.pos==cell&&r.floor.plants.get(cell)==null,"actual original movement pressure consumes exactly one plant");
            if(family.equals("Mageroyal"))check(effect(h,family)==null&&effect(peer,family)!=null,"actual personal native cure not teammate cure");
            else check(effect(h,family)!=null&&effect(peer,family)==null,"actual personal original seed effect only on pressing seat");
            if(family.equals("Blindweed"))check(h.buff(Cripple.class)!=null&&peer.buff(Cripple.class)==null
                    &&h.buff(Blindness.class).cooldown()>=Blindness.DURATION-.001f
                    &&h.buff(Cripple.class).cooldown()>=Cripple.DURATION-.001f,"actual native Blindweed two exact statuses");
            if(family.equals("Stormvine"))check(h.buff(Vertigo.class).cooldown()>=Vertigo.DURATION-.001f,"actual native Stormvine duration");
            if(family.equals("Sorrowmoss")){
                Poison poison=h.buff(Poison.class);
                check(poison!=null&&poison.responsibleChar(h)==null&&!r.party.friendlyFire(),"actual natural poison remains ownerless with FF off");
                if(statusOnly)return;
                int hp=h.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
                ReclaimDartSmoke.next(r,poison);
                check(h.HP<hp&&peer.buff(Poison.class)==null&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                        "actual natural poison tick hurts pressing seat without assigning teammate output");
            }
            if(statusOnly)return;
            if(family.equals("Swiftthistle")){
                // The native personal time bubble intentionally blocks
                // transition while active. Let the real owner spend it.
                int turns=0;while(effect(h,family)!=null&&turns++<16)CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
                check(effect(h,family)==null&&turns>0,"actual personal time bubble naturally expires before stair");
            }
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            check(r.floor.plants.get(cell)==null&&Dungeon.droppedItems.get(2)==null,"no duplicate native seed on revisit");
        }
        static void challenge(CoopGeneratedRun r,int seat)throws Exception{
            prepare(r,"Sungrass",true);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            check(Dungeon.droppedItems.get(2)==null,"challenge destination queue consumed");
            Item result=null;int cell=-1;
            for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)if(i.getClass()==seed("Sungrass").getClass()){
                check(result==null,"one original physical challenged stack");result=i;cell=heap.pos;
            }
            check(result!=null&&result.quantity()==2,"NO_HERBALISM original physical seed exception");
            for(com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant:r.floor.plants.valueList())check(plant.getClass()!=plantType("Sungrass"),"not planted under challenge");
            Hero other=r.party.heroes()[1-seat];CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.moveFixture(r,other,cell);
            CoopEquipmentSmoke.act(r,other,Kind.PICKUP_ITEM,ground(r,cell),0,true);
            check(other.belongings.contains(result)&&r.party.ownerOf(result)==other,"actual shared challenged physical seed collected by peer");
        }
        static void lotus(CoopGeneratedRun r,int seat)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=500;
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth.Lotus lotus=CoopWandAreaSmoke.regrowth(r,h,p);
            CoopTransitionSmoke.clearThreats(r);
            // The actual native regrowth action created the Lotus. Position
            // the bodies for its real immediate-activation path.
            int c=lotus.pos,w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-w);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            check(lotus.inRange(h.pos)&&lotus.inRange(p.pos),"actual original Lotus range on both seats");
            r.floor.uproot(h.pos);r.floor.uproot(p.pos);
            Buff.detach(h,Bless.class);Buff.detach(p,Bless.class);
            final com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed liveSeed=seed("Starflower");
            CoopDM300Smoke.event(r,()->check(r.floor.plant(liveSeed,h.pos)==null,"ordinary live Lotus trigger consumed native plant"));
            check(h.buff(Bless.class)!=null&&p.buff(Bless.class)==null,"actual ordinary live Lotus benefit retained");
            p.HP=1;p.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&Actor.findChar(p.pos)==p,"actual downed physical target");
            int cell=p.pos;final com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed downSeed=seed("Starflower");
            CoopDM300Smoke.event(r,()->{
                com.shatteredpixel.shatteredpixeldungeon.plants.Plant planted=r.floor.plant(downSeed,cell);
                check(planted!=null&&r.floor.plants.get(cell)==planted,"protected Lotus leaves same native plant");
                r.floor.pressCell(cell);check(r.floor.plants.get(cell)==planted,"protected ordinary environmental pressure leaves plant intact");
            });
            check(p.HP==0&&p.buff(Bless.class)==null&&r.party.life(1-seat)==CoopParty.Life.DOWNED,"no downed personal status mutation");
        }
        static void writeStatus(CoopGeneratedRun r,int seat,String family,String path)throws Exception{
            consume(r,seat,family,true);Hero h=r.party.heroes()[seat];Buff first=effect(h,family);
            check(first!=null,"actual active natural status before checkpoint");
            Buff second=family.equals("Blindweed")?h.buff(Cripple.class):null;
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("seed_status_cell",h.pos);b.put("seed_status_id",first.id());
                b.put("seed_status_deadline",Actor.absoluteTime()+first.cooldown());
                if(second!=null){b.put("seed_status_second",second.id());b.put("seed_status_second_deadline",Actor.absoluteTime()+second.cooldown());}
                room.write(b);
            }
        }
        static void readStatus(CoopGeneratedRun r,int seat,String family,com.watabou.utils.Bundle b){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Buff first=effect(h,family);
            check(h.pos==b.getInt("seed_status_cell")&&r.floor.plants.get(h.pos)==null&&Dungeon.droppedItems.get(2)==null
                    &&first!=null&&first.id()==b.getInt("seed_status_id")&&Math.abs(Actor.absoluteTime()+first.cooldown()-b.getFloat("seed_status_deadline"))<.001f
                    &&effect(peer,family)==null,"actual consumed plant, personal status actor ID and deadline restored");
            if(family.equals("Blindweed")){
                Buff second=h.buff(Cripple.class);check(second!=null&&second.id()==b.getInt("seed_status_second")
                        &&Math.abs(Actor.absoluteTime()+second.cooldown()-b.getFloat("seed_status_second_deadline"))<.001f&&peer.buff(Cripple.class)==null,
                        "actual second native status deadline restored");
            }
            if(family.equals("Sorrowmoss")){
                Poison poison=(Poison)first;check(poison.responsibleChar(h)==null,"restored exact natural ownerless poison");
                int hp=h.HP;long a=r.party.combatStats().run(0).dealt,x=r.party.combatStats().run(1).dealt;
                ReclaimDartSmoke.next(r,poison);
                check(h.HP<hp&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==x,"actual restored environmental poison hurt only victim without false output");
            }
        }
        static void statusMob(CoopGeneratedRun r,int seat,String family)throws Exception{
            CoopTransitionSmoke.clearThreats(r);Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,owner,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
            Rat rat=new Rat();rat.pos=c;rat.HT=rat.HP=300;rat.state=rat.HUNTING;r.floor.mobs.add(rat);Actor.addDelayed(rat,100f);
            check(Actor.findChar(c)==rat,"actual native target actor");
            // A prior genuinely signed buff is a controlled test setup, not
            // source evidence for the new environmental plant's own damage.
            if(family.equals("Sorrowmoss")){Poison previous=Buff.affect(rat,Poison.class);previous.setFromCast(2f,owner);check(previous.responsibleChar(rat)==owner,"controlled prior signed poison");}
            final com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed item=seed(family);
            CoopDM300Smoke.event(r,()->{
                check(r.floor.plant(item,c)!=null,"actual ordinary native status plant");
                r.floor.pressCell(c);
            });
            check(r.floor.plants.get(c)==null&&effect(rat,family)!=null&&effect(owner,family)==null&&effect(peer,family)==null
                    &&rat.buff(Trap.HazardAssistTracker.class)!=null,"actual natural native mob status and environmental assist");
            if(family.equals("Blindweed"))check(rat.buff(Cripple.class)!=null&&rat.state==rat.WANDERING,"actual native blindweed changes enemy behavior");
            if(family.equals("Sorrowmoss")){
                Poison p=rat.buff(Poison.class);check(p.responsibleChar(rat)==null,"natural plant mixing revokes unrelated old signed poison");
                int hp=rat.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
                ReclaimDartSmoke.next(r,p);
                check(rat.HP<hp&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                        "actual mixed environmental poison damage not assigned to either seat");
            }
        }
        static void hazardDowned(CoopGeneratedRun r,int seat,String family)throws Exception{
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HP=h.HT=p.HP=p.HT=100;
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+1);
            p.HP=1;p.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&Actor.findChar(p.pos)==p,"actual paused downed body");
            final int cell=p.pos;final com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed unit=seed(family);
            r.floor.uproot(cell);
            int items=physicalOutputCount(r,family);
            Blob field=r.floor.blobs.get(hazardType(family));int volume=field==null?0:field.volume;
            CoopDM300Smoke.event(r,()->{
                com.shatteredpixel.shatteredpixeldungeon.plants.Plant planted=r.floor.plant(unit,cell);
                check(planted!=null,"actual plant on downed physical cell");r.floor.pressCell(cell);
                check(r.floor.plants.get(cell)==planted,"actual protected pressure preserves physical plant");
            });
            field=r.floor.blobs.get(hazardType(family));
            check(p.HP==0&&r.party.life(1-seat)==CoopParty.Life.DOWNED&&(field==null?0:field.volume)==volume
                    &&physicalOutputCount(r,family)==items&&p.buff(Burning.class)==null,"no hazard, physical output, or status created against paused body");
        }
        static void statusDowned(CoopGeneratedRun r,int seat,String family)throws Exception{
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HP=h.HT=p.HP=p.HT=100;
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+1);
            p.HP=1;p.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&Actor.findChar(p.pos)==p,"actual paused downed body");
            final int cell=p.pos;final com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed unit=seed(family);
            CoopDM300Smoke.event(r,()->{
                com.shatteredpixel.shatteredpixeldungeon.plants.Plant planted=r.floor.plant(unit,cell);
                check(planted!=null,"actual plant on downed physical cell");r.floor.pressCell(cell);
                check(r.floor.plants.get(cell)==planted,"actual protected pressure preserves physical plant");
            });
            check(p.HP==0&&effect(p,family)==null&&effect(h,family)==null&&r.party.life(1-seat)==CoopParty.Life.DOWNED
                    &&(family.equals("Blindweed")?p.buff(Cripple.class)==null:true),"no actual harmful status on downed body or unaffected peer");
        }
        static void emptyPressure(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);int cell=CoopItemTransferSmoke.freshCell(r,r.party.heroes()[seat]);
            check(Actor.findChar(cell)==null,"actual empty pressure cell");
            r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom.Seed(),cell);
            CoopDM300Smoke.event(r,()->r.floor.pressCell(cell));
            Fire fire=(Fire)r.floor.blobs.get(Fire.class);
            check(r.floor.plants.get(cell)==null&&fire!=null&&fire.cur[cell]==2,"unchanged real empty-cell native Firebloom environmental activation");
        }
        static void warProtection()throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            Dungeon.depth=1;int target=Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual original diagnostic War selection");Dungeon.depth=target;
            Hero mate=new Hero();mate.enableIndependentQuickSlots();mate.live();com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(mate,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(mate);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)Dungeon.newLevel();
            Dungeon.installCoopInitialLevel(tower);Hero h=Dungeon.hero;int spawn=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=h.pos+k;if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}}
            check(spawn>=0,"actual original entrance companion cell");mate.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,h,mate,spawn)){
                int arena=-1;for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"actual original open War arena");h.pos=arena;tower.occupyCell(h);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"actual original War preparation");Char boss=battle.liveOwner();
                for(Char ch:new Char[]{h,mate,boss}){
                    check(ch!=null&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch),"actual native protection lease");
                    final int cell=ch.pos;int hp=ch.HP;float due=Actor.absoluteTime()+ch.cooldown();
                    final com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed[] tested={
                        seed("Starflower"),seed("Blindweed"),seed("Stormvine"),seed("Sorrowmoss"),
                        seed("Firebloom"),seed("Rotberry"),seed("BlandfruitBush"),seed("Fadeleaf")};
                    Blob oldFire=tower.blobs.get(Fire.class),oldGas=tower.blobs.get(ToxicGas.class);
                    int fireVolume=oldFire==null?0:oldFire.volume,gasVolume=oldGas==null?0:oldGas.volume;
                    boolean[] called={false};Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                        for(com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed unit:tested){
                            tower.uproot(cell); // isolate successive actual original plant fixtures
                            com.shatteredpixel.shatteredpixeldungeon.plants.Plant p=tower.plant(unit,cell);
                            check(p!=null,"actual native War plant on protected cell");tower.pressCell(cell);
                            check(tower.plants.get(cell)==p,"actual War pressure did not consume plant");
                        }
                        called[0]=true;Actor.remove(this);return true;
                    }};
                    Actor.addDelayed(event,0f);check(Actor.earliestScheduledActor()==event&&Actor.runCoopEvent(event)&&called[0],"actual native scheduled War plant pressure");
                    Blob newFire=tower.blobs.get(Fire.class),newGas=tower.blobs.get(ToxicGas.class);
                    check(ch.HP==hp&&ch.buff(Bless.class)==null&&ch.buff(Blindness.class)==null&&ch.buff(Cripple.class)==null
                            &&ch.buff(Vertigo.class)==null&&ch.buff(Poison.class)==null&&(newFire==null?0:newFire.volume)==fireVolume
                            &&(newGas==null?0:newGas.volume)==gasVolume&&Math.abs(Actor.absoluteTime()+ch.cooldown()-due)<.001f,"no protected status, hazard or clock mutation");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1],mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-seed-arrival-"),"0.3.2fix1",1006);
            if(family.equals("war")){warProtection();System.out.println("PASS actual native War protected plant pressure");return;}
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);
                    if(mode.equals("read-status"))readStatus(r,seat,family,saved);
                    else if(mode.equals("read-hazard"))readHazard(r,seat,family,saved);
                    else {
                        if(mode.equals("read-queue"))ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
                        consume(r,seat,family);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("mix"))mixHazard(r,seat,family);
                else if(mode.equals("mob"))statusMob(r,seat,family);
                else if(mode.equals("downed")){if(hazardFamily(family))hazardDowned(r,seat,family);else statusDowned(r,seat,family);}
                else if(family.equals("challenge"))challenge(r,seat);
                else if(family.equals("lotus"))lotus(r,seat);
                else if(family.equals("empty"))emptyPressure(r,seat);
                else {
                    prepare(r,family,false);
                    if(mode.equals("write-queue"))ReclaimDartSmoke.save(r,args[3]);
                    else {ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);planted(r,family);
                        if(mode.equals("write-arrival"))ReclaimDartSmoke.save(r,args[3]);
                        else if(mode.equals("write-status"))writeStatus(r,seat,family,args[3]);
                        else if(mode.equals("write-hazard"))writeHazard(r,seat,family,args[3]);
                        else consume(r,seat,family);}
                }
            }
            System.out.println("PASS actual native Chasm Seed seat="+seat+" family="+family+" mode="+mode);
        }
    }

    /** Controlled positions/HP only. Capture and release use actual authoritative actions;
     * the native delayed actor executes on its real turn, not a synthetic damage call. */
    public static final class ReclaimedPitfallSmoke {
        static PitfallTrap.DelayedPit pending(){
            PitfallTrap.DelayedPit timer=null;
            for(Actor a:Actor.all())if(a instanceof PitfallTrap.DelayedPit){
                check(timer==null,"one original pending pitfall");timer=(PitfallTrap.DelayedPit)a;
            }
            check(timer!=null,"original native pending pitfall");
            return timer;
        }
        static void waitTo(CoopGeneratedRun r,Actor timer){
            for(int i=0;i<1000;i++){
                Actor due=r.driver.due();
                long epoch=r.party.inputs().epoch();
                if(due==timer){CoopTransitionSmoke.advance(r);return;}
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopFloorDriver.Result step=r.driver.advanceOne();
                if(step==CoopFloorDriver.Result.NEED_INPUT&&epoch!=r.party.inputs().epoch())continue; // genuine mode/epoch invalidation
                check(step==CoopFloorDriver.Result.ADVANCED,"advance to pending timer: "+step+" due="+due+" mode="+r.party.inputs().mode());
            }
            throw new AssertionError("original scheduled collapse never due");
        }
        static void prepare(CoopGeneratedRun r,int seat,String mode){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);
            h.HP=h.HT=p.HP=p.HT=100;
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            CoopFirstShopSmoke.moveFixture(r,p,c+1);
            if(mode.equals("natural")){
                CoopFirstShopSmoke.moveFixture(r,h,c-1);
                Level.set(c,Terrain.SECRET_TRAP);r.floor.setTrap(new PitfallTrap(),c).hide();
                r.party.refreshVision();
                CoopEquipmentSmoke.act(r,h,Kind.CELL,c,0,true);
            }else{
                ReclaimTrap item=new ReclaimTrap();item.quantity(2);
                check(item.collect(h.belongings.backpack),"actual physical spell");
                Level.set(c-1,Terrain.TRAP);PitfallTrap trap=new PitfallTrap();
                r.floor.setTrap(trap,c-1).reveal();r.party.refreshVision();
                CoopEquipmentSmoke.ReclaimSpellActorSmoke.cast(r,h,handle(r,h,item),c-1,true,2);
                check(!trap.active&&item.quantity()==2&&item.coopStoredFor(h)==PitfallTrap.class,"actual capture");
                if(mode.equals("on")||mode.equals("write")||mode.equals("toggle")||mode.equals("flying"))CoopWandAreaSmoke.allowFriendlyFire(r);
                if(mode.equals("self"))CoopFirstShopSmoke.moveFixture(r,h,c-1);
                if(mode.equals("loot")){
                    r.floor.drop(CoopEquipmentSmoke.ChasmDeliverySmoke.sword(),c+r.floor.width());
                    CoopWandAreaSmoke.rat(r,c-r.floor.width(),100,100);
                }
                if(mode.equals("flying"))p.flying=true;
                r.party.refreshVision();
                CoopEquipmentSmoke.ReclaimSpellActorSmoke.cast(r,h,handle(r,h,item),c,true,1);
                check(item.quantity()==1&&item.coopStoredFor(h)==null,"actual release spends one spell");
            }
            PitfallTrap.DelayedPit timer=pending();
            for(int member=0;member<2;member++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(member);
                boolean[] vision=frame.renderFov();
                for(int cell:timer.positions)if(vision[cell])
                    check(CoopWandAreaSmoke.hasHazard(frame,cell,com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING),"both seats see native visible collapse warning");
            }
            if(mode.equals("toggle")){
                check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0),"actual consent withdrawal before delayed collapse");
                check(!r.party.friendlyFire(),"FF off at impact");
            }
            if(mode.equals("downed")){
                r.party.defeat(h);
                if(r.party.awaitingAnkhDecision()){
                    check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.ANKH_DECLINE,-1,0),"actual decline decision");
                    CoopTransitionSmoke.advance(r);
                }
            }
        }
        static void finish(CoopGeneratedRun r,int seat,String mode){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int a=h.HP,b=p.HP;PitfallTrap.DelayedPit timer=pending();
            waitTo(r,timer);
            check(Actor.findById(timer.id())!=timer&&Dungeon.depth==1,"native timer consumed once without unilateral level change");
            boolean peerHit=mode.equals("on")||mode.equals("read")||mode.equals("natural");
            boolean selfHit=mode.equals("self")||mode.equals("natural");
            check((p.HP<b)==peerHit,"peer collapse follows real FF permission");
            check((h.HP<a)==selfHit,"original self/environmental collapse");
            check((p.buff(Cripple.class)!=null)==peerHit&&(p.buff(Bleeding.class)!=null)==peerHit,"native peer landing status");
            if(peerHit)check(p.buff(Bleeding.class).responsibleChar(p)==(mode.equals("natural")?null:h),"native landing bleed caster");
            if(mode.equals("self"))check(h.buff(Bleeding.class).responsibleChar(h)==h,"native self landing caster");
            if(mode.equals("loot")){
                check(CoopEquipmentSmoke.ChasmDeliverySmoke.queued()!=null,"original physical loot queues to D2");
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                    check(!(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat),"actual native rat falls");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaimed-pitfall-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    finish(r,seat,mode);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                prepare(r,seat,mode);
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){room.write(r.checkpoint());}
                else finish(r,seat,mode);
            }
            System.out.println("PASS actual native delayed pitfall "+seat+" "+mode);
        }
    }
    public static final class ReclaimedDisarmSmoke {
        public static int networkFixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            CoopFirstShopSmoke.moveFixture(r,p,c);
            ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);
            check(spell.collect(h.belongings.backpack),"actual physical network spell");
            Level.set(c-1,Terrain.TRAP);
            r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap(),c-1).reveal();
            check(h.belongings.weapon!=null&&p.belongings.weapon!=null,"actual independent network weapons");
            h.quickSlots().setSlot(0,h.belongings.weapon);p.quickSlots().setSlot(0,p.belongings.weapon);
            r.party.refreshVision();return c;
        }
        private static int where(CoopGeneratedRun r,Item item){return NaturalDisarmLandingSmoke.location(r,item);}
        private static void exercise(CoopGeneratedRun r,int seat,String mode){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat],victim=mode.equals("self")?h:p;
            Hero other=victim==h?p:h;
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            CoopFirstShopSmoke.moveFixture(r,p,c+2);
            ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);
            check(spell.collect(h.belongings.backpack),"actual physical ReclaimTrap stack");
            Level.set(c-1,Terrain.TRAP);
            Trap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap();
            r.floor.setTrap(trap,c-1).reveal();r.party.refreshVision();
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c-1,true,2);
            check(!trap.active&&spell.quantity()==2&&spell.coopStoredFor(h)==trap.getClass(),"actual captured native DisarmingTrap");
            ReclaimSpellActorSmoke.privacy(r,seat,trap.getClass());
            if(mode.equals("on")||mode.equals("cursed")||mode.equals("flying")||mode.equals("write"))CoopWandAreaSmoke.allowFriendlyFire(r);
            Item ground=null,armor=null;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue statue=null;
            if(mode.equals("ground")||mode.equals("blocked")||mode.equals("empty")){
                if(mode.equals("ground"))ground=new Shortsword();
                if(mode.equals("blocked"))ground=new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();
                if(ground!=null)r.floor.drop(ground,c);
            }else if(mode.equals("statue")||mode.equals("armored")){
                ground=new Shortsword();
                armor=mode.equals("armored")?new com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor():null;
                statue=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue.fromContent(c,1,
                    (com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)ground,
                    (com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)armor);
                r.floor.mobs.add(statue);Actor.add(statue);
            }else{
                CoopFirstShopSmoke.moveFixture(r,victim,c);
                if(mode.equals("flying"))victim.flying=true;
                if(mode.equals("cursed"))victim.belongings.weapon.cursed=true;
            }
            com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon old=victim.belongings.weapon,unchanged=other.belongings.weapon;
            check(old!=null&&unchanged!=null,"independent original starter weapons");
            victim.quickSlots().setSlot(0,old);other.quickSlots().setSlot(0,unchanged);
            r.party.refreshVision();
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c,true,1);
            check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"actual original release consumes exactly one spell");
            check(other.belongings.weapon==unchanged&&other.quickSlots().getItem(0)==unchanged,"unaffected other equipment and quick slot unchanged");
            boolean disarm=mode.equals("on")||mode.equals("self")||mode.equals("write");
            if(disarm){
                int found=where(r,old);
                check(found>=0&&found!=c&&victim.belongings.weapon==null&&victim.quickSlots().getItem(0)!=old
                    &&r.party.ownerOf(old)==null,"actual native original weapon relocated intact");
                com.watabou.utils.PathFinder.buildDistanceMap(c,r.floor.passable);
                check(com.watabou.utils.PathFinder.distance[found]>=10&&com.watabou.utils.PathFinder.distance[found]<=20,"native distance-constrained relocation");
                check(old.disarmClueFor(victim)&&!old.disarmClueFor(other),"only affected victim owns durable clue");
                NaturalDisarmLandingSmoke.clue(r,r.party.slotOf(victim),found);
            }else check(victim.belongings.weapon==old&&victim.quickSlots().getItem(0)==old,"protected or non-target equipment retained");
            if(mode.equals("ground")){
                int dest=where(r,ground);
                check(dest>=0&&dest!=c&&r.floor.visited[dest],"original ground item relocated exactly once");
                check(((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)ground).disarmClueFor(h)
                    &&!((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)ground).disarmClueFor(p),"actual caster-only ground clue");
            }
            if(mode.equals("blocked"))check(where(r,ground)==c,"unaudited dangerous heap retained intact without free probing");
            if(statue!=null){
                check(!statue.isAlive()&&!r.floor.mobs.contains(statue)&&where(r,ground)==c,"actual statue death and original physical weapon loot");
                if(armor!=null)check(where(r,armor)==c,"actual armored statue original physical armor loot");
            }
            ReclaimSpellActorSmoke.privacy(r,seat,null);
        }
        private static void restored(CoopGeneratedRun r,int seat){
            Hero victim=r.party.heroes()[1-seat],caster=r.party.heroes()[seat];
            check(victim.belongings.weapon==null&&caster.belongings.weapon!=null,"actual restored personal disarm");
            int found=-1;Item weapon=null;
            for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon&&
                ((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)i).disarmClueFor(victim)){
                check(weapon==null,"exactly one durable disarm clue after load");weapon=i;found=heap.pos;
            }
            check(found>=0&&weapon!=null,"actual physical restored weapon");
            NaturalDisarmLandingSmoke.clue(r,1-seat,found);
            NaturalDisarmLandingSmoke.pickup(r,1-seat,found,false);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaimed-disarm-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    restored(r,seat);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                exercise(r,seat,mode);
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){room.write(r.checkpoint());}
            }
            System.out.println("PASS actual native reclaimed disarming "+seat+" "+mode);
        }
    }

    /** Natural original chasm bottle shatter: exact typed environmental
     * flame/gas geometry, no phantom player/Fury source or duplicate stack. */
    public static final class ChasmTypedBottleSmoke {
        static final int MARK=37,MIX=3;
        static Class<? extends Blob> type(String family){
            switch(family){
                case "PotionOfLiquidFlame":return Fire.class;
                case "PotionOfToxicGas":return ToxicGas.class;
                case "PotionOfParalyticGas":return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class;
                case "PotionOfLevitation":return ConfusionGas.class;
                case "exotic.PotionOfCorrosiveGas":return CorrosiveGas.class;
                case "exotic.PotionOfShroudingFog":return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.class;
                case "brews.InfernalBrew":return Inferno.class;
                case "brews.ShockingBrew":return Electricity.class;
                case "exotic.PotionOfStormClouds":return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.class;
                default:throw new AssertionError("unsupported test bottle");
            }
        }
        static Hero owner(Blob b,int cell){
            if(b instanceof Inferno)return ((Inferno)b).provenOwnerAt(cell);
            if(b instanceof Electricity)return ((Electricity)b).provenOwnerAt(cell);
            if(b instanceof Fire)return ((Fire)b).provenOwnerAt(cell);
            if(b instanceof ToxicGas)return ((ToxicGas)b).provenOwnerAt(cell);
            if(b instanceof ConfusionGas)return ((ConfusionGas)b).provenOwnerAt(cell);
            if(b instanceof CorrosiveGas)return ((CorrosiveGas)b).provenOwnerAt(cell);
            if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud)return ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud)b).provenOwnerAt(cell);
            if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen)b).provenOwnerAt(cell);
            return ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas)b).provenOwnerAt(cell);
        }
        static Blob seed(String family,int cell,Hero h){
            if(type(family)==Inferno.class)return Inferno.seedFromCast(cell,MIX,h);
            if(type(family)==Electricity.class)return Electricity.seedFromCast(cell,MIX,h);
            if(type(family)==Fire.class)return Fire.seedFromCast(cell,MIX,h);
            if(type(family)==ToxicGas.class)return ToxicGas.seedFromCast(cell,MIX,h);
            if(type(family)==ConfusionGas.class)return ConfusionGas.seedFromCast(cell,MIX,h);
            if(type(family)==CorrosiveGas.class)return CorrosiveGas.seedFromCast(cell,MIX,h).setStrength(1);
            if(fog(family))return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.seedFromCast(cell,MIX,h);
            if(storm(family))return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.seedFromCast(cell,MIX,h);
            return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.seedFromCast(cell,MIX,h);
        }
        static boolean fog(String family){return type(family)==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.class;}
        static boolean storm(String family){return type(family)==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.class;}
        static boolean ring(String family){return type(family)==CorrosiveGas.class||fog(family)||storm(family)||type(family)==Inferno.class;}
        static boolean legal(Level f,int cell){return f.insideMap(cell)&&(f.passable[cell]||cell==f.entrance());}
        static void delay(Blob b){
            if(!Actor.all().contains(b))com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(b);
            Actor.rebaseCoopActor(b,1000f);
        }
        public static void prepare(CoopGeneratedRun r,int seat,String family,boolean mixed)throws Exception{
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);CoopTransitionSmoke.clearThreats(r);
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);CoopTransitionSmoke.place(r,t);CoopTransitionSmoke.untilHero(r);
            for(Class<? extends Blob> k:java.util.Arrays.<Class<? extends Blob>>asList(Fire.class,CursedFlame.class,Freezing.class,ToxicGas.class,
                    ConfusionGas.class,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class,
                    CorrosiveGas.class,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.class,Electricity.class,Inferno.class,Blizzard.class)){
                Blob field=r.floor.blobs.get(k);if(field!=null)field.fullyClear();
            }
            CursedFlame marker=null;Blob previous=null;Hero source=r.party.heroes()[seat];
            for(int cell=0;cell<r.floor.length();cell++)if(legal(r.floor,cell)){
                marker=Blob.seed(cell,MARK,CursedFlame.class);
                if(mixed)previous=seed(family,cell,source);
            }
            check(marker!=null&&marker.volume>0,"actual retained native marker field");delay(marker);
            if(mixed){check(previous!=null&&previous.volume>0,"actual retained prior signed field");delay(previous);}
            CoopTransitionSmoke.vote(r,t);check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==1,"actual native return with retained delayed fields");
            Potion item=ChasmDeliverySmoke.bottle(family);item.quantity(2);
            check(item.coopChasmShatterAllowed(),"exact reviewed typed bottle");
            r.floor.drop(item,ChasmDeliverySmoke.emptyChasm(r));
            check(Dungeon.droppedItems.get(2).contains(item)&&item.quantity()==2,"actual original whole bottle stack fell");
        }
        static int markerCell(CoopGeneratedRun r){
            CursedFlame marker=(CursedFlame)r.floor.blobs.get(CursedFlame.class);check(marker!=null,"actual retained marker");
            int cell=-1,total=0;for(int i=0;i<r.floor.length();i++)if(legal(r.floor,i)){
                check(marker.cur[i]==0||marker.cur[i]==MARK,"no fake marker evolution");
                if(marker.cur[i]==0){check(cell==-1,"exact one native shatter splash center");cell=i;}
                total+=marker.cur[i];
            }
            check(cell>=0&&total==marker.volume,"exact native shatter center clear and marker volume");return cell;
        }
        static java.util.BitSet geometry(CoopGeneratedRun r,String family,int cell){
            java.util.BitSet affected=new java.util.BitSet(r.floor.length());
            if(type(family)==Electricity.class){
                com.watabou.utils.PathFinder.buildDistanceMap(cell,com.watabou.utils.BArray.not(r.floor.solid,null),3);
                for(int i=0;i<r.floor.length();i++)if(com.watabou.utils.PathFinder.distance[i]<Integer.MAX_VALUE)affected.set(i);
            }else if(type(family)==Fire.class||ring(family)){
                for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS9){int n=cell+offset;
                    if(r.floor.insideMap(n)&&!r.floor.solid[n])affected.set(n);}
            }else affected.set(cell);
            return affected;
        }
        public static int verifyField(CoopGeneratedRun r,int seat,String family,boolean mixed)throws Exception{
            check(Dungeon.depth==2&&Dungeon.droppedItems.get(2)==null,"native exact physical visited destination queue consumed");
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)check(!(item.getClass()==ChasmDeliverySmoke.bottle(family).getClass()&&item.quantity()==2),"no duplicate dropped bottle stack");
            int cell=markerCell(r);java.util.BitSet affected=geometry(r,family,cell);
            Blob field=r.floor.blobs.get(type(family));check(field!=null&&Actor.findById(field.id())==field,"actual native typed field registered");
            Hero prior=r.party.heroes()[seat];int total=0;
            for(int i=0;i<r.floor.length();i++){
                int expected=mixed&&legal(r.floor,i)?MIX:0;
                if(type(family)==Fire.class&&i==cell)expected=0; // native splash clears prior center fire
                if(affected.get(i)){
                    if(ring(family)){
                        int amount=fog(family)?180:storm(family)||type(family)==Inferno.class?120:25;
                        // Native exotic ring moves each walled-neighbour
                        // contribution back to its non-solid center.
                        expected+=i==cell?amount*(10-affected.cardinality()):amount;
                    }else expected+=type(family)==Fire.class?2:type(family)==Electricity.class?20:1000;
                }
                check(field.cur[i]==expected,"exact original native field amount/radius "+family+" cell="+i);
                if(expected>0)check(owner(field,i)==(mixed&&!affected.get(i)?prior:null),"exact native environmental source/mixing per cell "+i);
                total+=expected;
            }
            check(field.volume==total&&affected.get(cell),"exact original native field total, not narrowed radius");
            return cell;
        }
        static void arrive(CoopGeneratedRun r,int seat,String family,boolean mixed)throws Exception{
            Hero stale=r.party.heroes()[seat];Item staleItem=new SmallRation();
            java.lang.reflect.Field user=Item.class.getDeclaredField("curUser"),cur=Item.class.getDeclaredField("curItem"),
                    effect=Potion.class.getDeclaredField("coopEffectOwner"),restricted=Potion.class.getDeclaredField("restrictedFreezeShatter");
            for(java.lang.reflect.Field f:new java.lang.reflect.Field[]{user,cur,effect,restricted})f.setAccessible(true);
            Object previousUser=user.get(null),previousItem=cur.get(null),previousOwner=effect.get(null),previousRestrict=restricted.get(null);
            try{
                user.set(null,stale);cur.set(null,staleItem);effect.set(null,stale);restricted.set(null,true);
                ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
                check(user.get(null)==stale&&cur.get(null)==staleItem&&effect.get(null)==stale&&restricted.getBoolean(null),
                        "scoped native ownerless arrival restores unrelated prior restricted context");
            }finally{user.set(null,previousUser);cur.set(null,previousItem);effect.set(null,previousOwner);restricted.set(null,previousRestrict);}
            verifyField(r,seat,family,mixed);
        }
        public static int networkStair(CoopGeneratedRun r,int seat,String family,boolean mixed)throws Exception{
            prepare(r,seat,family,mixed);LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);CoopTransitionSmoke.place(r,t);return t.cell();
        }
        static void verifyFogVisibility(CoopGeneratedRun r,Blob fog){
            // Real original vision algorithm: enemy vision is blocked by the
            // same environmental SmokeScreen, allies see through it. Locate
            // a legitimate native comparison cell on this generated floor.
            Rat witness=new Rat();witness.viewDistance=r.floor.viewDistance;
            boolean compared=false;
            for(int i=0;i<r.floor.length()&&!compared;i++)if(legal(r.floor,i)&&Actor.findChar(i)==null){
                witness.pos=i;boolean[] ally=new boolean[r.floor.length()],enemy=new boolean[r.floor.length()];
                witness.alignment=Char.Alignment.ALLY;r.floor.updateFieldOfView(witness,ally);
                witness.alignment=Char.Alignment.ENEMY;r.floor.updateFieldOfView(witness,enemy);
                for(int j=0;j<ally.length;j++)if(ally[j]&&!enemy[j]){compared=true;break;}
            }
            check(compared&&fog.volume>0,"actual native SmokeScreen blocks enemy vision but not ally vision");
        }
        static void tick(CoopGeneratedRun r,int seat,String family,boolean mixed)throws Exception{tick(r,seat,family,mixed,false);}
        static void tick(CoopGeneratedRun r,int seat,String family,boolean mixed,boolean downed)throws Exception{
            if(type(family)==Inferno.class){ChasmInfernoSmoke.tick(r,seat,mixed,downed,null);return;}
            if(type(family)==Electricity.class){ChasmElectricSmoke.tick(r,seat,mixed,downed,null);return;}
            int cell=verifyField(r,seat,family,mixed);java.util.BitSet affected=geometry(r,family,cell);
            Blob field=r.floor.blobs.get(type(family));Blob marker=r.floor.blobs.get(CursedFlame.class);marker.fullyClear();
            // Geometry/source verified on the real complete native outcome.
            // Isolate its actual next scheduled effect from the test marker
            // and the unrelated pre-existing field outside its radius.
            for(int i=0;i<r.floor.length();i++)if(!affected.get(i)&&field.cur[i]>0)field.clear(i);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];h.HT=h.HP=peer.HT=peer.HP=100;
            CoopTransitionSmoke.clearThreats(r);
            int far=-1;for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                    &&r.floor.traps.get(i)==null&&Actor.findChar(i)==null&&r.floor.distance(i,cell)>4){far=i;break;}
            check(far>=0,"actual distant unaffected peer fixture");CoopFirstShopSmoke.moveFixture(r,peer,far);CoopFirstShopSmoke.moveFixture(r,h,cell);
            if(downed){
                h.HP=1;h.damage(h.HT*4,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual genuinely downed body in the new native environmental field");
            }
            int hp=h.HP,other=peer.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            int wet=-1;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental fiery=null;
            if(storm(family)){
                // Exact original future field is already verified. Place a
                // real hidden trap, flame, cursed flame and fiery creature on
                // its native affected area; the next scheduled storm must
                // use original water/terrain/damage logic, not a substitute.
                for(int i=affected.nextSetBit(0);i>=0;i=affected.nextSetBit(i+1))
                    if(i!=cell&&r.floor.passable[i]&&i!=r.floor.entrance()&&i!=r.floor.exit()&&Actor.findChar(i)==null){wet=i;break;}
                check(wet>=0,"actual affected non-stair terrain fixture");
                r.floor.traps.remove(wet);Level.set(wet,Terrain.SECRET_TRAP);
                RockfallTrap trap=new RockfallTrap();r.floor.setTrap(trap,wet);
                check(r.floor.traps.get(wet)==trap&&r.floor.map[wet]==Terrain.SECRET_TRAP,"actual physical hidden original trap");
                delay(Blob.seed(wet,5,Fire.class));delay(Blob.seed(cell,7,CursedFlame.class));
                fiery=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
                fiery.pos=wet;fiery.HP=fiery.HT=100;r.floor.mobs.add(fiery);Actor.addDelayed(fiery,1000f);
                check(Char.hasProp(fiery,Char.Property.FIERY)&&Actor.findChar(wet)==fiery,"actual native fiery victim");
            }
            Actor.rebaseCoopActor(field,0f);
            if(downed||storm(family)){
                // Direct fixture damage or new enemy did not itself run a boundary.
                // First settle the resulting input-epoch change, then issue
                // the surviving hero's real WAIT if he is due before the blob.
                for(int i=0;;i++){
                    check(i<1000,"actual native field due after fixture settles");
                    Actor due=r.driver.due();long epoch=r.party.inputs().epoch();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopFloorDriver.Result result=r.driver.advanceOne();
                    if(result==CoopFloorDriver.Result.NEED_INPUT&&r.party.inputs().epoch()!=epoch)continue;
                    check(result==CoopFloorDriver.Result.ADVANCED,"actual native field scheduler result "+result);
                    if(due==field)break;
                }
            }else ReclaimDartSmoke.next(r,field); // real native delayed evolution, no additional resource
            if(downed)check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.HP==hp&&h.buff(Burning.class)==null
                    &&h.buff(Vertigo.class)==null&&h.buff(Paralysis.class)==null&&h.buff(Corrosion.class)==null,"actual new native field cannot harm or control the downed body");
            else if(type(family)==Fire.class){
                Burning burn=h.buff(Burning.class);
                check(burn!=null&&burn.responsibleChar(h)==null&&peer.buff(Burning.class)==null,"actual natural native burn source");
                ReclaimDartSmoke.next(r,burn);
                check(h.HP<hp,"actual real environmental burn tick");
            }else if(type(family)==ToxicGas.class)check(h.HP<hp,"actual real native environmental gas damage");
            else if(type(family)==CorrosiveGas.class){
                Corrosion corrosion=h.buff(Corrosion.class);
                check(corrosion!=null&&corrosion.responsibleChar(h)==null&&peer.buff(Corrosion.class)==null,
                        "actual natural native corrosion, no unrelated signed source");
                ReclaimDartSmoke.next(r,corrosion);check(h.HP==hp-(2+Dungeon.scalingDepth()/5),"exact native starting corrosion strength");
            }else if(storm(family))check(h.HP==hp,"actual human not harmed by original water storm");
            else if(fog(family)){
                check(h.HP==hp&&h.buff(Vertigo.class)==null&&h.buff(Paralysis.class)==null,"actual original non-damaging shrouding fog");
                verifyFogVisibility(r,field);
            }else if(type(family)==ConfusionGas.class)check(h.buff(Vertigo.class)!=null&&peer.buff(Vertigo.class)==null,"actual real native confusion effect");
            else check(h.buff(Paralysis.class)!=null&&peer.buff(Paralysis.class)==null,"actual real native paralytic effect");
            if(storm(family)){
                check(wet>=0&&r.floor.map[wet]==Terrain.WATER&&r.floor.water[wet]&&r.floor.traps.get(wet)==null
                        &&Blob.volumeAt(wet,Fire.class)==0&&Blob.volumeAt(cell,CursedFlame.class)==0,
                        "actual original native storm converts hidden trap terrain and extinguishes both flame types");
                check(fiery!=null&&fiery.HP==100-(1+Dungeon.scalingDepth()/5)&&owner(field,wet)==null,
                        "actual original water tick harms fiery native victim only, no player source");
            }
            check(peer.HP==other&&!r.party.friendlyFire()&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,"actual natural environment neither borrows player source nor leaks status to distant peer");
        }
        static void saveWet(CoopGeneratedRun r,int seat,String family,boolean mixed,String path)throws Exception{
            check(storm(family),"storm post-water fixture");tick(r,seat,family,mixed);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental victim=null;
            for(Mob m:r.floor.mobs)if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental.class){
                check(victim==null,"one actual controlled native fiery creature");victim=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental)m;
            }
            check(victim!=null&&r.floor.water[victim.pos]&&r.floor.traps.get(victim.pos)==null,"actual wet trap replacement");
            Blob field=r.floor.blobs.get(type(family));
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();
                b.put("native_storm_wet",victim.pos);b.put("native_storm_victim",victim.id());b.put("native_storm_hp",victim.HP);
                b.put("native_storm_field",field.id());b.put("native_storm_deadline",Actor.absoluteTime()+field.cooldown());b.put("native_storm_grid",field.cur.clone());room.write(b);
            }
        }
        static void readWet(CoopGeneratedRun r,int seat,String family,boolean mixed,com.watabou.utils.Bundle saved){
            check(storm(family)&&Dungeon.depth==2&&Dungeon.droppedItems.get(2)==null,"actual consumed storm arrival after restart");
            int c=saved.getInt("native_storm_wet");
            Actor victim=Actor.findById(saved.getInt("native_storm_victim"));Blob field=r.floor.blobs.get(type(family));
            check(victim instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental
                    &&((Char)victim).pos==c&&((Char)victim).HP==saved.getInt("native_storm_hp")
                    &&r.floor.map[c]==Terrain.WATER&&r.floor.water[c]&&r.floor.traps.get(c)==null,"actual native victim and converted terrain persisted");
            check(field.id()==saved.getInt("native_storm_field")&&Math.abs(Actor.absoluteTime()+field.cooldown()-saved.getFloat("native_storm_deadline"))<.001f
                    &&java.util.Arrays.equals(field.cur,saved.getIntArray("native_storm_grid"))&&owner(field,c)==null,
                    "actual evolving ownerless StormCloud exact grid, actor id and deadline restored");
            int hp=((Char)victim).HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            ReclaimDartSmoke.next(r,field);
            check(((Char)victim).HP==hp-(1+Dungeon.scalingDepth()/5)&&r.floor.water[c]&&r.floor.traps.get(c)==null
                    &&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,"actual later native storm damages only fiery creature without replay or credit");
        }
        static void saveArrival(CoopGeneratedRun r,int seat,String family,boolean mixed,String path)throws Exception{
            int cell=verifyField(r,seat,family,mixed);Blob field=r.floor.blobs.get(type(family));
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("typed_chasm_cell",cell);b.put("typed_chasm_id",field.id());
                b.put("typed_chasm_deadline",Actor.absoluteTime()+field.cooldown());room.write(b);
            }
        }
        static void readArrival(CoopGeneratedRun r,int seat,String family,boolean mixed,com.watabou.utils.Bundle saved)throws Exception{
            int cell=verifyField(r,seat,family,mixed);Blob field=r.floor.blobs.get(type(family));
            check(cell==saved.getInt("typed_chasm_cell")&&field.id()==saved.getInt("typed_chasm_id")
                    &&Math.abs(Actor.absoluteTime()+field.cooldown()-saved.getFloat("typed_chasm_deadline"))<.001f,"actual exact native typed field actor/geometry/deadline restored");
            tick(r,seat,family,mixed);
        }
        static void warProtection(String family)throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            Dungeon.depth=1;int target=Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual original diagnostic War selection");Dungeon.depth=target;
            Hero mate=new Hero();mate.enableIndependentQuickSlots();mate.live();com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(mate,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(mate);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)Dungeon.newLevel();
            Dungeon.installCoopInitialLevel(tower);Hero h=Dungeon.hero;int spawn=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=h.pos+k;if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}}
            check(spawn>=0,"actual original entrance companion cell");mate.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,h,mate,spawn)){
                int arena=-1;for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"actual original open War arena");h.pos=arena;tower.occupyCell(h);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"actual original War preparation");Char boss=battle.liveOwner();
                Char[] protectedActors={h,mate,boss};int[] hp={h.HP,mate.HP,boss.HP};
                for(Char ch:protectedActors)check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch),"actual native War lease before bottle arrival");
                final Potion bottle=ChasmDeliverySmoke.bottle(family);boolean[] called={false};
                Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                    for(Char ch:protectedActors)bottle.shatterForCoopChasmArrival(ch.pos);
                    called[0]=true;Actor.remove(this);return true;
                }};
                Actor.addDelayed(event,0f);check(Actor.earliestScheduledActor()==event&&Actor.runCoopEvent(event)&&called[0],"actual native scheduled ownerless chasm splash event");
                Blob field=tower.blobs.get(type(family));check(field!=null&&Actor.findById(field.id())==field,"actual original typed field in War arena");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);CoopFloorDriver driver=new CoopFloorDriver(party);
                int ticks=0;long sequence=Math.max(party.inputs().lastSequence(0),party.inputs().lastSequence(1));
                for(int i=0;ticks<2;i++){
                    check(i<1000,"actual protected native field becomes due");Actor due=driver.due();if(due==field)ticks++;
                    if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                        check(party.inputs().submit(party.slotOf((Hero)due),++sequence,party.inputs().epoch(),Kind.WAIT,-1,0),"actual native arena wait accepted");
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual protected arena typed field scheduler advances");
                    for(int j=0;j<protectedActors.length;j++)check(protectedActors[j].HP==hp[j]&&protectedActors[j].buff(Burning.class)==null
                            &&protectedActors[j].buff(Vertigo.class)==null&&protectedActors[j].buff(Paralysis.class)==null&&protectedActors[j].buff(Corrosion.class)==null
                            &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(protectedActors[j]),
                            "actual War protected live actor and boss not damaged or controlled by native bottle field");
                }
            }
        }
        static void privateWitness(int seat,String family)throws Exception{
            // The existing private-vision diagnostic is intentionally closed
            // to ordinary party creation; this is a controlled native room.
            java.lang.reflect.Method start=CoopGeneratedRun.class.getDeclaredMethod("startVisionDiagnostic",long.class,HeroClass.class,HeroClass.class);
            start.setAccessible(true);
            try(CoopGeneratedRun r=(CoopGeneratedRun)start.invoke(null,123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                check(r.party.privateVision(),"actual private native vision fixture");
                CoopTransitionSmoke.clearThreats(r);Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                Potion unit=ChasmDeliverySmoke.bottle(family);
                check(!r.party.knowsType(owner,unit.getClass())&&!r.party.knowsType(peer,unit.getClass()),"actual both initially unknown canonical bottle type");
                int c=-1,far=-1;
                for(int i=0;i<r.floor.length()&&c<0;i++)if(legal(r.floor,i)&&Actor.findChar(i)==null&&r.floor.traps.get(i)==null){
                    for(int j=0;j<r.floor.length();j++)if(legal(r.floor,j)&&Actor.findChar(j)==null&&r.floor.traps.get(j)==null&&r.floor.distance(i,j)>owner.viewDistance+peer.viewDistance){
                        c=i;far=j;break;
                    }
                }
                check(c>=0,"actual separated private observer fixture");CoopFirstShopSmoke.moveFixture(r,owner,c);CoopFirstShopSmoke.moveFixture(r,peer,far);
                final int cell=c;
                check(owner.fieldOfView[cell]&&!peer.fieldOfView[cell]&&r.floor.heroFOV[cell],"actual sole witness, not global primary or borrowed peer FOV");
                CoopDM300Smoke.event(r,()->unit.shatterForCoopChasmArrival(cell));
                if(type(family)==Electricity.class||type(family)==Inferno.class){
                    // Brews are intrinsically known in the original game,
                    // and native Shocking shatter never identifies a potion.
                    check(unit.isKnown()&&!r.party.knowsType(owner,unit.getClass())&&!r.party.knowsType(peer,unit.getClass()),
                            "actual original intrinsically known brew does not create private identification event");
                }else check(r.party.knowsType(owner,unit.getClass())&&!r.party.knowsType(peer,unit.getClass()),
                        "native environment visible identification only for genuine private witness");
                check(owner(r.floor.blobs.get(type(family)),cell)==null&&peer.pos==far,"actual hazard source remains ownerless despite witness");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1],mode=args[2];boolean mixed=Boolean.parseBoolean(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-typed-chasm-bottle-"),"0.3.2fix1",1006);
            if(mode.equals("private")){privateWitness(seat,family);System.out.println("PASS native actual private chasm bottle witness seat="+seat+" family="+family);return;}
            if(mode.equals("war")){warProtection(family);System.out.println("PASS native actual War typed Chasm bottle field "+family);return;}
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[4]))){
                com.watabou.utils.Bundle saved=room.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);
                    if(mode.equals("read-arrival"))readArrival(r,seat,family,mixed,saved);
                    else if(mode.equals("read-wet"))readWet(r,seat,family,mixed,saved);
                    else {arrive(r,seat,family,mixed);tick(r,seat,family,mixed);}
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                prepare(r,seat,family,mixed);
                if(mode.equals("write-queue"))ReclaimDartSmoke.save(r,args[4]);
                else {arrive(r,seat,family,mixed);if(mode.equals("write-arrival"))saveArrival(r,seat,family,mixed,args[4]);else if(mode.equals("write-wet"))saveWet(r,seat,family,mixed,args[4]);else tick(r,seat,family,mixed,mode.equals("downed"));}
            }
            System.out.println("PASS native actual typed Chasm bottle seat="+seat+" family="+family+" mode="+mode+" mixed="+mixed);
        }
    }

    public static final class WarpingMemorySmoke {
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c);
            ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);
            check(spell.collect(h.belongings.backpack),"actual network warping spell");
            Level.set(c-1,Terrain.TRAP);
            r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap(),c-1).reveal();
            r.party.refreshVision();int[] marks=remember(r,seat);
            return new int[]{c,marks[0],marks[1],marks[2]};
        }
        static int[] remember(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            boolean[] av=r.party.personalVisited(seat),bv=r.party.personalVisited(1-seat);
            int[] marks=new int[3];int n=0;
            for(int k=0;k<r.floor.length()&&n<3;k++)
                if(r.floor.insideMap(k)&&r.floor.discoverable[k]&&!r.floor.heroFOV[k]&&!av[k]&&!bv[k])marks[n++]=k;
            check(n==3,"three actual undisclosed terrain cells");
            for(int j=0;j<3;j++){
                if(j!=1)r.party.noteCoopMappedCell(h,marks[j]);
                if(j!=0)r.party.noteCoopMappedCell(p,marks[j]);
                r.floor.mapped[marks[j]]=true;
            }
            CoopWorldJournal.Frame before=r.driver.journal().snapshot(seat);
            for(int m:marks)check(before.terrain()[m]>=0,"actual shared marked terrain");
            return marks;
        }
        static void verify(CoopGeneratedRun r,int seat,int[] marks,boolean first,boolean second){
            boolean[] a=r.party.personalMapped(seat),b=r.party.personalMapped(1-seat);
            check(a[marks[0]]==!first&&!a[marks[1]]&&a[marks[2]]==!first
                    &&!b[marks[0]]&&b[marks[1]]==!second&&b[marks[2]]==!second,"only affected personal mapping lost");
            check(r.floor.mapped[marks[0]]==!first&&r.floor.mapped[marks[1]]==!second
                    &&r.floor.mapped[marks[2]]==(!first||!second),"shared flags reconstructed from remaining memory");
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
                for(int m:marks)check((f.terrain()[m]>=0)==(r.floor.mapped[m]||r.floor.visited[m]),"same disclosed remembered union");
                Hero h=r.party.heroes()[slot];
                if(h.isAlive())check(r.floor.heroFOV[h.pos]&&r.party.personalVisited(slot)[h.pos]&&r.party.personalTerrain(slot)[h.pos]>=0,"newly observed position relearned");
            }
            check(Dungeon.hero==r.party.heroes()[0],"no singleton hero swap");
        }
        static int[] exercise(CoopGeneratedRun r,int seat,String mode){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            boolean natural=mode.startsWith("natural"),both=mode.endsWith("both"),
                    ff=mode.equals("on")||mode.equals("write"),self=mode.equals("self");
            if(natural){
                CoopFirstShopSmoke.moveFixture(r,h,c-1);
                CoopFirstShopSmoke.moveFixture(r,p,both?c+w:c+2);
                Level.set(c,Terrain.TRAP);
                Trap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap();
                r.floor.setTrap(trap,c).reveal();r.party.refreshVision();
                int[] marks=remember(r,seat);
                ReclaimGeoSmoke.ownerBoundary(r,h);
                check(CoopFloorDriver.safeAbilityLanding(h,c),"actual supported natural warping pressure");
                int peerFrom=p.pos;long spent=h.actionSpendCount();
                CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&!trap.active&&h.actionSpendCount()==spent+1,"actual native warping movement, trap spent and personal action");
                check(Actor.findChar(h.pos)==h&&h.pos!=c&&Actor.findChar(p.pos)==p&&(both?p.pos!=peerFrom:p.pos==peerFrom),"native area teleport on precisely nearby active actors");
                verify(r,seat,marks,true,both);
                return marks;
            }
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            CoopFirstShopSmoke.moveFixture(r,p,c+2);
            ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);
            check(spell.collect(h.belongings.backpack),"actual physical reclaim spell");
            Level.set(c-1,Terrain.TRAP);
            Trap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap();
            r.floor.setTrap(trap,c-1).reveal();r.party.refreshVision();
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c-1,true,2);
            check(!trap.active&&spell.coopStoredFor(h)==trap.getClass(),"actual native stored warping trap");
            ReclaimSpellActorSmoke.privacy(r,seat,trap.getClass());
            if(ff)CoopWandAreaSmoke.allowFriendlyFire(r);
            CoopFirstShopSmoke.moveFixture(r,self?h:p,c);
            r.party.refreshVision();int[] marks=remember(r,seat);
            int from=h.pos,peerFrom=p.pos;
            ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c,true,1);
            check(spell.quantity()==1&&spell.coopStoredFor(h)==null,"actual physical release consumed");
            check((self?h.pos!=from:h.pos==from)&&(ff?p.pos!=peerFrom:p.pos==peerFrom),"real consent and caster-specific teleport");
            verify(r,seat,marks,self,ff);
            return marks;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-warping-memory-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    verify(r,seat,room.read().getIntArray("warp_test_markers"),false,true);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int[] marks=exercise(r,seat,mode);
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("warp_test_markers",marks);room.write(b);
                }
            }
            System.out.println("PASS actual native warping memory "+seat+" "+mode);
        }
    }


    /** Natural Fadeleaf arrive, press and teleport the actual actor, never a
     * proxy primary Hero. Ordinary same-floor native co-op route only; the
     * unadmitted Warden previous-floor mode is not claimed here. */
    public static final class ChasmFadeleafSmoke {
        static final String FAMILY="Fadeleaf";
        static int preparePressure(CoopGeneratedRun r,int seat)throws Exception{
            int c=ChasmSeedSmoke.planted(r,FAMILY).pos;CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];h.HP=h.HT=peer.HP=peer.HT=100;
            int far=-1;
            for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                    &&r.floor.traps.get(i)==null&&Actor.findChar(i)==null&&r.floor.distance(c,i)>4){far=i;break;}
            check(far>=0,"actual independent distant peer fixture");CoopFirstShopSmoke.moveFixture(r,peer,far);
            CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,c));
            if(r.floor.traps.get(c)!=null){r.floor.traps.remove(c);Level.set(c,Terrain.GRASS);}
            return c;
        }
        static void verify(CoopGeneratedRun r,Char target,int origin,int peerCell,Hero peer){
            check(Dungeon.depth==2&&Dungeon.branch==0&&r.floor.plants.get(origin)==null&&Dungeon.droppedItems.get(2)==null,
                    "actual ordinary Fadeleaf consumed only once, no unseen transition");
            check(target.pos!=origin&&r.floor.insideMap(target.pos)&&r.floor.passable[target.pos]&&!r.floor.pit[target.pos]
                    &&!r.floor.secret[target.pos]&&r.floor.traps.get(target.pos)==null&&r.floor.plants.get(target.pos)==null
                    &&Actor.findChar(target.pos)==target,"actual existing native co-op teleport landing and physical actor identity");
            check(peer.pos==peerCell&&Actor.findChar(peerCell)==peer,"actual unaffected teammate identity and location");
            check(target.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null,"actual native teleport root removal");
        }
        static int pressure(CoopGeneratedRun r,int seat,String mode)throws Exception{
            int c=preparePressure(r,seat);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int peerCell=peer.pos,hp=h.HP,pp=peer.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            if(mode.equals("immovable")){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher lasher=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher();
                lasher.pos=c;lasher.HT=lasher.HP=100;r.floor.mobs.add(lasher);Actor.addDelayed(lasher,100f);
                check(Char.hasProp(lasher,Char.Property.IMMOVABLE),"actual original immovable plant mob");
                CoopDM300Smoke.event(r,()->r.floor.pressCell(c));
                check(lasher.pos==c&&Actor.findChar(c)==lasher&&r.floor.plants.get(c)==null
                        &&lasher.buff(Trap.HazardAssistTracker.class)==null&&peer.pos==peerCell,
                        "actual original immovable Fadeleaf pressure consumes plant, no move or assist");
            }else if(mode.equals("mob")){
                Rat rat=new Rat();rat.pos=c;rat.HP=rat.HT=100;rat.state=rat.HUNTING;r.floor.mobs.add(rat);Actor.addDelayed(rat,100f);
                int hc=h.pos;Buff.prolong(rat,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,20f);
                CoopDM300Smoke.event(r,()->r.floor.pressCell(c));
                verify(r,rat,c,peerCell,peer);
                check(h.pos==hc&&rat.buff(Trap.HazardAssistTracker.class)!=null,"real native mob teleport and original assist without player relocation");
            }else if(mode.equals("downed")){
                // Put actual body on the original plant without pressure;
                // the subsequent real environmental event must preserve it.
                CoopFirstShopSmoke.moveFixture(r,h,c);h.HP=1;h.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual downed physical target");
                CoopDM300Smoke.event(r,()->r.floor.pressCell(c));
                check(r.floor.plants.get(c)!=null&&h.pos==c&&h.HP==0&&peer.pos==peerCell,
                        "actual environmental downed pressure preserves original plant and both positions");return c;
            }else if(mode.equals("rooted")){
                CoopFirstShopSmoke.moveFixture(r,h,c);Buff.prolong(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,20f);
                CoopDM300Smoke.event(r,()->r.floor.pressCell(c));verify(r,h,c,peerCell,peer);
            }else{
                CoopEquipmentSmoke.act(r,h,Kind.CELL,c,0,true);verify(r,h,c,peerCell,peer);
                check(h.fieldOfView[h.pos]&&peer.fieldOfView[peerCell]&&h.curAction==null&&Dungeon.hero==r.party.heroes()[0],
                        "actual both native personal views refreshed, pressing actor interrupted, primary identity unchanged");
            }
            check(!r.party.friendlyFire()&&h.HP==hp&&peer.HP==pp&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "actual environmental relocation no player damage, cost or consent side effect");
            return c;
        }
        public static int networkPressureFixture(CoopGeneratedRun r,int seat)throws Exception{
            ChasmSeedSmoke.prepare(r,FAMILY,false);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            return preparePressure(r,seat);
        }
        public static void networkVerify(CoopGeneratedRun r,int seat,int c,int peerCell){
            verify(r,r.party.heroes()[seat],c,peerCell,r.party.heroes()[1-seat]);
        }
        static void revisit(CoopGeneratedRun r,int c){
            // Teleport legitimately separates the actors. Regroup the test
            // at the actual stairs before asking the native exploration
            // clock and both independent inputs to authorize departure.
            CoopTransitionSmoke.place(r,CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE));
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_ENTRANCE,1);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            check(r.floor.plants.get(c)==null&&Dungeon.droppedItems.get(2)==null,"actual two native transitions no Fadeleaf replay");
        }
        static void saveMoved(CoopGeneratedRun r,int seat,int c,String path)throws Exception{
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("chasm_fadeleaf_origin",c);
                b.put("chasm_fadeleaf_actor",h.id());b.put("chasm_fadeleaf_position",h.pos);b.put("chasm_fadeleaf_peer",peer.pos);
                b.put("chasm_fadeleaf_deadline",Actor.absoluteTime()+h.cooldown());room.write(b);
            }
        }
        static void readMoved(CoopGeneratedRun r,int seat,com.watabou.utils.Bundle saved){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int c=saved.getInt("chasm_fadeleaf_origin");verify(r,h,c,saved.getInt("chasm_fadeleaf_peer"),peer);
            check(h.id()==saved.getInt("chasm_fadeleaf_actor")&&h.pos==saved.getInt("chasm_fadeleaf_position")
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-saved.getFloat("chasm_fadeleaf_deadline"))<.001f,
                    "actual original post-teleport actor, position and native action deadline restored");
            revisit(r,c);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chasm-fadeleaf-"),"0.3.2fix1",1006);
            if(mode.equals("war")){
                ChasmSeedSmoke.warProtection();System.out.println("PASS native actual War protected Fadeleaf pressure");return;
            }
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){
                com.watabou.utils.Bundle saved=room.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);
                    if(mode.equals("read-moved"))readMoved(r,seat,saved);
                    else{
                        if(mode.equals("read-queue"))ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
                        int c=pressure(r,seat,"normal");revisit(r,c);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                ChasmSeedSmoke.prepare(r,FAMILY,false);
                if(mode.equals("write-queue"))ReclaimDartSmoke.save(r,args[2]);
                else{
                    ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
                    if(mode.equals("write-arrival"))ReclaimDartSmoke.save(r,args[2]);
                    else{
                        int c=pressure(r,seat,mode);
                        if(mode.equals("write-moved"))saveMoved(r,seat,c,args[2]);
                        else if(!mode.equals("downed"))revisit(r,c);
                    }
                }
            }
            System.out.println("PASS native actual Chasm Fadeleaf seat="+seat+" mode="+mode);
        }
    }


    /** Native immediate natural splashes do not borrow voluntary caster
     * state, and friendly-fire off cannot erase neutral environmental acid. */
    public static final class ChasmImmediateSmoke {
        static final String CLEAN="exotic.PotionOfCleansing",HONEY="elixirs.ElixirOfHoneyedHealing",ACID="brews.CausticBrew";
        static Class<? extends Buff> buff(String family){
            if(family.equals(CLEAN))return com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse.class;
            if(family.equals(HONEY))return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class;
            if(family.equals(ACID))return Ooze.class;throw new AssertionError("unknown immediate family");
        }
        static void splash(CoopGeneratedRun r,String family,int cell)throws Exception{
            Potion unit=ChasmDeliverySmoke.bottle(family);check(unit.coopChasmShatterAllowed(),"exact reviewed original immediate family");
            CoopDM300Smoke.event(r,()->unit.shatterForCoopChasmArrival(cell));
        }
        static void distant(CoopGeneratedRun r,Hero h,Hero peer){
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,h,c);
            int far=-1;for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                    &&Actor.findChar(i)==null&&r.floor.traps.get(i)==null&&r.floor.distance(c,i)>5){far=i;break;}
            check(far>=0,"actual distant unaffected peer");CoopFirstShopSmoke.moveFixture(r,peer,far);
        }
        static void live(CoopGeneratedRun r,int seat,String family,String mode)throws Exception{
            boolean challenge=mode.equals("challenge");
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];CoopTransitionSmoke.clearThreats(r);
            h.HT=peer.HT=100;h.HP=peer.HP=50;distant(r,h,peer);
            int c=h.pos,other=peer.pos;Buff.affect(h,Poison.class).set(10);Buff.affect(peer,Poison.class).set(10);
            if(challenge)Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HEALING;
            if(mode.equals("own-vial")||mode.equals("peer-vial")){
                Hero carrier=mode.equals("own-vial")?h:peer;
                com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood vial=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood();
                vial.level(3);check(vial.collect(carrier.belongings.backpack),"actual controlled native target or foreign Vial");
            }
            int hp=h.HP,pp=peer.HP;splash(r,family,c);
            check(h.pos==c&&peer.pos==other&&h.HP==hp&&peer.HP==pp&&peer.buff(Poison.class)!=null&&peer.buff(buff(family))==null,
                    "actual direct original splash does not affect unrelated seat or instantaneously heal");
            if(challenge){
                check(family.equals(HONEY)&&h.buff(Poison.class)!=null&&h.buff(buff(family))==null,"actual native Pharm challenge effect only on real contact hero");
                return;
            }
            check(h.buff(Poison.class)==null&&h.buff(buff(family))!=null,"actual native original cure and specific effect on contacted seat");
            if(family.equals(CLEAN))check(h.buff(buff(family)).cooldown()>=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse.DURATION-.001f,
                    "actual original five-turn Cleanse duration");
            else{
                Buff.detach(peer,Poison.class); // isolate the proven untouched teammate from a later independent poison tick
                ReclaimDartSmoke.next(r,h.buff(buff(family)));
                int expected=mode.equals("own-vial")?com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood.maxHealPerTurn(3,h.HT):Math.round((int)(.8f*h.HT+14)*.25f);
                check(h.HP==hp+expected&&peer.HP==pp,"actual first native HoneyedHealing pulse and independent peer");
            }
        }
        static void bee(CoopGeneratedRun r,int seat,String path)throws Exception{
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HP=h.HT=p.HP=p.HT=100;distant(r,h,p);int c=CoopItemTransferSmoke.freshCell(r,h);
            com.shatteredpixel.shatteredpixeldungeon.items.Honeypot pot=new com.shatteredpixel.shatteredpixeldungeon.items.Honeypot();
            CoopDM300Smoke.event(r,()->pot.shatterForCoopChasmArrival(c));Bee bee=ChasmHoneySmoke.bee(r);
            check(bee!=null&&bee.alignment!=Char.Alignment.ALLY&&bee.potHolderID()<0,"actual original unowned hostile native Bee");
            int anchor=bee.potPos();Char.Alignment alignment=bee.alignment;
            // An unrelated player carries an actual highly-limiting Vial of
            // Blood. A neutral environment-healed Bee has no such equipment.
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood vial=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood();
            r.party.heroes()[0].HT=r.party.heroes()[0].HP=20;vial.level(3);check(vial.collect(r.party.heroes()[0].belongings.backpack)
                    &&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood.bloodVialLevel(r.party.heroes()[0])==3,
                    "controlled unrelated primary native Vial");bee.HP=1;Buff.affect(bee,Poison.class).set(10);
            splash(r,HONEY,bee.pos);
            check(bee.alignment==alignment&&bee.potPos()==anchor&&bee.potHolderID()<0&&bee.buff(Poison.class)==null
                    &&bee.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class)!=null,
                    "actual environment heals/cures native Bee without stealing or converting its allegiance");
            Buff healing=bee.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class);
            if(path!=null){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                    com.watabou.utils.Bundle b=r.checkpoint();b.put("chasm_native_bee",bee.id());b.put("chasm_native_healing",healing.id());
                    b.put("chasm_native_healing_time",Actor.absoluteTime()+healing.cooldown());room.write(b);
                }
                return;
            }
            ReclaimDartSmoke.next(r,healing);
            check(bee.HP==Math.min(bee.HT,1+Math.round((int)(.8f*bee.HT+14)*.25f))&&bee.alignment==alignment,
                    "actual native unowned Bee tick cannot borrow unrelated primary Vial of Blood; HP="+bee.HP);
        }
        static void readBee(CoopGeneratedRun r,com.watabou.utils.Bundle saved){
            Bee bee=ChasmHoneySmoke.bee(r);Buff h=bee.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class);
            check(bee.id()==saved.getInt("chasm_native_bee")&&bee.HP==1&&bee.alignment!=Char.Alignment.ALLY&&bee.potHolderID()<0
                    &&h!=null&&h.id()==saved.getInt("chasm_native_healing")&&Math.abs(Actor.absoluteTime()+h.cooldown()-saved.getFloat("chasm_native_healing_time"))<.001f
                    &&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood.bloodVialLevel(r.party.heroes()[0])==3,
                    "actual native Bee, private unrelated Vial and unrestricted healing actor survive restart");
            ReclaimDartSmoke.next(r,h);
            check(bee.HP==Math.min(bee.HT,1+Math.round((int)(.8f*bee.HT+14)*.25f))&&bee.alignment!=Char.Alignment.ALLY,
                    "actual restored native environmental Bee tick cannot borrow primary Vial");
        }
        static void downed(CoopGeneratedRun r,int seat,String family)throws Exception{
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];h.HP=h.HT=peer.HP=peer.HT=100;distant(r,h,peer);
            int c=h.pos;h.HP=1;h.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual downed body");
            splash(r,family,c);
            check(h.HP==0&&r.party.life(seat)==CoopParty.Life.DOWNED&&h.buff(buff(family))==null&&peer.buff(buff(family))==null,
                    "actual native immediate effect cannot mutate protected body or remote teammate");
        }
        static void acid(CoopGeneratedRun r,int seat,boolean both)throws Exception{
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];h.HP=h.HT=peer.HP=peer.HT=100;
            distant(r,h,peer);int c=h.pos;Level.set(c,Terrain.EMPTY);
            if(both)CoopFirstShopSmoke.moveFixture(r,peer,c+1);
            int mobCell=c-r.floor.width();check(r.floor.passable[mobCell]&&Actor.findChar(mobCell)==null,"actual near native enemy cell");
            Rat rat=new Rat();rat.pos=mobCell;rat.HP=rat.HT=100;rat.state=rat.HUNTING;r.floor.mobs.add(rat);Actor.addDelayed(rat,1000f);
            Buff.affect(rat,Ooze.class).setFrom(3,peer);
            check(rat.buff(Ooze.class).provenOwner()==peer,"controlled previous exact signed dose");
            long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            splash(r,ACID,c);
            check(h.buff(Ooze.class)!=null&&h.buff(Ooze.class).provenOwner()==null
                    &&rat.buff(Ooze.class)!=null&&rat.buff(Ooze.class).provenOwner()==null
                    &&rat.buff(Ooze.class).iconTextDisplay().equals("20")&&h.buff(Ooze.class).iconTextDisplay().equals("20")
                    &&(peer.buff(Ooze.class)!=null)==both&&(!both||peer.buff(Ooze.class).provenOwner()==null)&&!r.party.friendlyFire(),
                    "actual native acid radius, exact refreshed unowned 20-turn status for real actors");
            actualAcidTick(r,h);
        }
        static void actualAcidTick(CoopGeneratedRun r,Hero h){
            int hp=h.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            // D1 native ooze damage rolls at 50%; use the actual scheduler
            // until a real roll deals damage, rather than manufacture damage.
            int ticks=0;
            for(int i=0;h.HP==hp&&ticks<15;i++){
                check(i<1000&&h.buff(Ooze.class)!=null,"actual native Ooze becomes due");
                Actor due=r.driver.due();long epoch=r.party.inputs().epoch();
                if(due==h.buff(Ooze.class))ticks++;
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopFloorDriver.Result result=r.driver.advanceOne();
                if(result==CoopFloorDriver.Result.NEED_INPUT&&r.party.inputs().epoch()!=epoch)continue;
                check(result==CoopFloorDriver.Result.ADVANCED,"actual environment native ooze tick scheduler");
            }
            check(h.HP<hp&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "actual native environmental ooze tick damages hit hero without credit");
        }
        static void saveStatus(CoopGeneratedRun r,int seat,String family,String path)throws Exception{
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];CoopTransitionSmoke.clearThreats(r);distant(r,h,peer);
            Level.set(h.pos,Terrain.EMPTY);
            if(family.equals(HONEY))h.HP=1;
            Buff.affect(h,Poison.class).set(10);splash(r,family,h.pos);
            Buff status=h.buff(buff(family));
            check(status!=null&&peer.buff(buff(family))==null,"actual own native status before checkpoint");
            if(family.equals(ACID)){
                Buff.detach(h,Poison.class);check(((Ooze)status).provenOwner()==null&&((Ooze)status).provenFuryActor()==null,"actual ordinary acid source unowned");
            }else check(h.buff(Poison.class)==null,"actual pre-save original cure");
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle b=r.checkpoint();b.put("chasm_immediate_status_id",status.id());
                b.put("chasm_immediate_deadline",Actor.absoluteTime()+status.cooldown());b.put("chasm_immediate_owner",h.id());room.write(b);
            }
        }
        static void readStatus(CoopGeneratedRun r,int seat,String family,com.watabou.utils.Bundle saved){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Buff status=h.buff(buff(family));
            check(h.id()==saved.getInt("chasm_immediate_owner")&&status!=null&&status.id()==saved.getInt("chasm_immediate_status_id")
                    &&Math.abs(Actor.absoluteTime()+status.cooldown()-saved.getFloat("chasm_immediate_deadline"))<.001f
                    &&peer.buff(buff(family))==null,"actual native own buff actor and exact deadline restored");
            if(family.equals(ACID)){
                check(((Ooze)status).provenOwner()==null&&((Ooze)status).provenFuryActor()==null,"actual native restored Ooze source");
                actualAcidTick(r,h);
            }else if(family.equals(HONEY)){
                int hp=h.HP,other=peer.HP;ReclaimDartSmoke.next(r,status);
                check(h.HP==Math.min(h.HT,hp+Math.round((int)(.8f*h.HT+14)*.25f))&&peer.HP==other,"actual native restored target-only healing pulse");
            }else{
                int ticks=0;for(int i=0;h.buff(buff(family))!=null;i++){
                    check(i<1000,"actual persisted native cleanse expires");
                    Actor due=r.driver.due();if(due==status)ticks++;
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                check(ticks>0&&h.buff(Poison.class)==null,"actual native cleansed actor persisted and later expired");
            }
        }
        static void soloHealing(){
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();Dungeon.depth=1;Level level=Dungeon.newLevel();Dungeon.installCoopInitialLevel(level);
            Hero owner=Dungeon.hero;owner.HT=owner.HP=20;
            check(CoopParty.active()==null,"actual original solo scope");
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood vial=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood();
            vial.level(3);check(vial.collect(owner.belongings.backpack),"actual solo native Vial");
            Bee bee=new Bee();bee.spawn(1);bee.HP=1;
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.heal(bee);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing h=bee.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class);
            check(h!=null,"actual solo native healing actor");h.act();
            check(bee.HP==1+com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood.maxHealPerTurn(3,owner.HT),
                    "unchanged original solo singleton Vial limit for non-Hero");
        }
        static void war(String family)throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.TEST_MODE;
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            Dungeon.depth=1;int target=Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual original diagnostic War selection");Dungeon.depth=target;
            Hero mate=new Hero();mate.enableIndependentQuickSlots();mate.live();com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer.setupNewRun(mate,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(mate);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)Dungeon.newLevel();
            Dungeon.installCoopInitialLevel(tower);Hero h=Dungeon.hero;int spawn=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=h.pos+k;if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}}
            check(spawn>=0,"actual original entrance companion cell");mate.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,h,mate,spawn)){
                int arena=-1;for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
                check(arena>=0,"actual original open War arena");h.pos=arena;tower.occupyCell(h);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"actual original War preparation");Char boss=battle.liveOwner();
                Potion unit=ChasmDeliverySmoke.bottle(family);
                for(Char ch:new Char[]{h,mate,boss}){
                    check(ch!=null&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch),"actual native protected actor");
                    int hp=ch.HP;final int c=ch.pos;boolean[] called={false};Actor event=new Actor(){{actPriority=VFX_PRIO;}@Override protected boolean act(){
                        unit.shatterForCoopChasmArrival(c);called[0]=true;Actor.remove(this);return true;
                    }};
                    Actor.addDelayed(event,0f);check(Actor.earliestScheduledActor()==event&&Actor.runCoopEvent(event)&&called[0],"actual native protected immediate environmental release");
                    check(ch.HP==hp&&ch.buff(buff(family))==null,"actual native War protection before cure, heal or acid");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1],mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chasm-immediate-"),"0.3.2fix1",1006);
            if(mode.equals("solo"))soloHealing();
            else if(mode.equals("war"))war(family);
            else if(mode.equals("read-status"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);readStatus(r,seat,family,saved);
                }
            }
            else if(mode.equals("read-bee"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);readBee(r,saved);
                }
            }
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("write-status"))saveStatus(r,seat,family,args[3]);
                else if(mode.equals("downed"))downed(r,seat,family);
                else if(mode.equals("bee")||mode.equals("write-bee"))bee(r,seat,mode.equals("write-bee")?args[3]:null);
                else if(family.equals(ACID))acid(r,seat,mode.equals("both"));
                else live(r,seat,family,mode);
            }
            System.out.println("PASS native actual Chasm immediate seat="+seat+" family="+family+" mode="+mode);
        }
    }

    /** Native triggered/captured Transformation Trap on real generated floor. */
    public static final class TransformationTrapSmoke {
        public static int networkFixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            fixtureRanks(h);fixtureRanks(p);
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c);
            ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);
            check(spell.collect(h.belongings.backpack),"actual network physical reclaim");
            Level.set(c-1,Terrain.TRAP);
            r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.TransformationTrap(),c-1).reveal();
            r.party.refreshVision();return c;
        }
        static java.util.Map<Talent,Integer> tree(Hero h){
            java.util.Map<Talent,Integer> out=new java.util.LinkedHashMap<>();
            for(java.util.Map<Talent,Integer> tier:h.talents)out.putAll(tier);
            return out;
        }
        static void verify(CoopGeneratedRun r,int slot,java.util.Map<Talent,Integer> before,boolean effect){
            Hero h=r.party.heroes()[slot];java.util.Map<Talent,Integer> after=tree(h);
            int removed=0,added=0,totalOld=0,totalNew=0,rank=-1,newRank=-1;
            for(Talent t:before.keySet()){
                totalOld+=before.get(t);
                if(!after.containsKey(t)){removed++;rank=before.get(t);}
                else check(before.get(t).equals(after.get(t)),"unrelated original talent rank unchanged");
            }
            for(Talent t:after.keySet()){
                totalNew+=after.get(t);
                if(!before.containsKey(t)){
                    added++;newRank=after.get(t);check(CoopMetamorph.safe(t),"actual audited replacement");
                }
            }
            check(totalOld==totalNew&&removed==(effect?1:0)&&added==removed&&rank==newRank,"one actual original replacement, ranks conserved");
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            check(f.talents.size()==after.size(),"actual only personal talent tree in recipient frame");
            for(CoopWorldJournal.TalentView row:f.talents){
                Talent t=Talent.values()[row.id-1];check(after.containsKey(t)&&after.get(t)==row.rank,"actual recipient private talent rows");
            }
        }
        static void fixtureRanks(Hero h){
            for(java.util.Map<Talent,Integer> tier:h.talents)for(java.util.Map.Entry<Talent,Integer> row:tier.entrySet())
                if(row.getKey().isCommonTalentType()&&CoopMetamorph.safe(row.getKey()))row.setValue(1);
        }
        static void exercise(CoopGeneratedRun r,int seat,String mode){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            fixtureRanks(h);fixtureRanks(p);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            boolean natural=mode.startsWith("natural"),both=mode.equals("natural-both"),down=mode.equals("natural-down"),
                    ff=mode.equals("on")||mode.equals("write"),self=mode.equals("self");
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2);
            if(natural){
                CoopFirstShopSmoke.moveFixture(r,h,c-1);
                if(both||down)CoopFirstShopSmoke.moveFixture(r,p,c+w);
                if(down){p.HP=1;p.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual downed victim");}
                Level.set(c,Terrain.TRAP);Trap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.TransformationTrap();
                r.floor.setTrap(trap,c).reveal();Rat rat=CoopWandAreaSmoke.rat(r,c-w,100,100);
                r.party.refreshVision();ReclaimGeoSmoke.ownerBoundary(r,h);
                java.util.Map<Talent,Integer> a=tree(h),b=tree(p);
                long spent=h.actionSpendCount();CoopTransitionSmoke.submit(r,seat,Kind.CELL,c);
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.pos==c&&!trap.active&&h.actionSpendCount()==spent+1,"actual native natural trap spent by movement");
                verify(r,seat,a,true);verify(r,1-seat,b,both);
                check(rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok.class)!=null,"actual native mob Amok");
            }else{
                ReclaimTrap spell=new ReclaimTrap();spell.quantity(2);
                check(spell.collect(h.belongings.backpack),"actual physical reclaim");
                Level.set(c-1,Terrain.TRAP);Trap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.TransformationTrap();
                r.floor.setTrap(trap,c-1).reveal();r.party.refreshVision();
                ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c-1,true,2);
                check(spell.coopStoredFor(h)==trap.getClass()&&!trap.active,"actual native captured transformation trap");
                if(ff)CoopWandAreaSmoke.allowFriendlyFire(r);
                CoopFirstShopSmoke.moveFixture(r,self?h:p,c);
                Rat rat=CoopWandAreaSmoke.rat(r,c-w,100,100);r.party.refreshVision();
                java.util.Map<Talent,Integer> a=tree(h),b=tree(p);
                ReclaimSpellActorSmoke.cast(r,h,handle(r,h,spell),c,true,1);
                verify(r,seat,a,self);verify(r,1-seat,b,ff);
                check(spell.quantity()==1&&spell.coopStoredFor(h)==null&&rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok.class)!=null,"actual physical release, native mob Amok");
            }
            check(Dungeon.hero==r.party.heroes()[0],"no singleton hero swap");
        }
        // Controlled native trap event while an actual zero-time selector is
        // open. Exercise the original trigger, not a mutation of pending state.
        static void pending(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.upLevel(10);fixtureRanks(h);fixtureRanks(p);
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);
            CoopFirstShopSmoke.moveFixture(r,p,c+2);
            Talent old=seat==0?Talent.IRON_STOMACH:Talent.ENERGIZING_MEAL;
            check(h.talents.get(1).containsKey(old),"actual metamorph source");
            Item scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis();
            check(scroll.collect(h.belongings.backpack),"actual physical scroll");
            int code=CoopMetamorph.encode(2,old.ordinal()+1,Talent.TalentType.RESOURCE.ordinal());
            r.party.refreshVision();
            act(r,h,Kind.READ_TARGET_SCROLL,handle(r,h,scroll),code,true);
            CoopMetamorph.Selection choice=r.party.pendingMetamorph(h);
            check(choice!=null&&!choice.preserve&&r.party.pendingReadToken(h)>0&&!h.belongings.contains(scroll),
                    "actual native pending consumed scroll");
            java.util.Map<Talent,Integer> a=tree(h),b=tree(p);
            long action=h.actionSpendCount(),other=p.actionSpendCount();
            Level.set(c,Terrain.TRAP);
            Trap t=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.TransformationTrap();
            r.floor.setTrap(t,c).reveal();
            t.trigger();
            verify(r,seat,a,true);verify(r,1-seat,b,false);
            check(!t.active&&r.party.pendingMetamorph(h)==null&&r.party.pendingReadToken(h)==0
                    &&!r.party.hasPendingRead(h)&&h.belongings.getItem(scroll.getClass())==null
                    &&h.actionSpendCount()==action&&p.actionSpendCount()==other,
                    "original forced change closes stale selector with no new spend or duplicate scroll");
            check(!r.party.hasPendingRead(p),"peer selector unaffected");
            check(r.checkpoint()!=null,"actual owner-private state checkpoint");
        }
        static int[] encoded(CoopGeneratedRun r,int slot){
            java.util.List<CoopWorldJournal.TalentView> t=r.driver.journal().snapshot(slot).talents;
            int[] out=new int[t.size()*3];int i=0;
            for(CoopWorldJournal.TalentView row:t){out[i++]=row.id;out[i++]=row.tier;out[i++]=row.rank;}
            return out;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-transformation-native-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(room.read())){
                    for(int i=0;i<2;i++)check(java.util.Arrays.equals(encoded(r,i),room.read().getIntArray("tree"+i)),"actual own native tree restored");
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("pending"))pending(r,seat);else exercise(r,seat,mode);
                if(mode.equals("write"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[2]))){
                    com.watabou.utils.Bundle b=r.checkpoint();for(int i=0;i<2;i++)b.put("tree"+i,encoded(r,i));room.write(b);
                }
            }
            System.out.println("PASS actual Transformation trap seat="+seat+" mode="+mode);
        }
    }


    /** Actual original ShockingBrew environmental arrival: native radius,
     * conductive water, alternating damage, boss Haste and physical charging. */
    public static final class ChasmElectricSmoke {
        static final String FAMILY="brews.ShockingBrew";
        static void tickDue(CoopGeneratedRun r,Actor field){
            // Native scheduled events and both live input streams; no direct
            // invoke of evolve() or synthetic effect.
            for(int i=0;;i++){
                check(i<1000,"actual electrical field becomes due");
                Actor due=r.driver.due();long epoch=r.party.inputs().epoch();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopFloorDriver.Result result=r.driver.advanceOne();
                if(result==CoopFloorDriver.Result.NEED_INPUT&&r.party.inputs().epoch()!=epoch)continue;
                check(result==CoopFloorDriver.Result.ADVANCED,"actual native electrical scheduler result "+result);
                if(due==field)return;
            }
        }
        static boolean free(CoopGeneratedRun r,int c){
            return r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                    &&r.floor.heaps.get(c)==null&&r.floor.plants.get(c)==null&&Actor.findChar(c)==null
                    &&c!=r.floor.entrance()&&c!=r.floor.exit();
        }
        static void tick(CoopGeneratedRun r,int seat,boolean mixed,boolean downed,String path)throws Exception{
            int center=ChasmTypedBottleSmoke.verifyField(r,seat,FAMILY,mixed);
            java.util.BitSet affected=ChasmTypedBottleSmoke.geometry(r,FAMILY,center);
            Electricity field=(Electricity)r.floor.blobs.get(Electricity.class);
            r.floor.blobs.get(CursedFlame.class).fullyClear();
            for(int i=0;i<r.floor.length();i++)if(!affected.get(i)&&field.cur[i]>0)field.clear(i);
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];h.HP=h.HT=peer.HP=peer.HT=100;
            int far=-1;for(int i=0;i<r.floor.length();i++)if(free(r,i)&&!affected.get(i)&&!r.floor.water[i]
                    &&r.floor.distance(i,center)>4){far=i;break;}
            check(far>=0,"actual dry distant peer outside original area");
            CoopFirstShopSmoke.moveFixture(r,peer,far);CoopFirstShopSmoke.moveFixture(r,h,center);
            int bridge=-1,wet=-1;
            for(int c=affected.nextSetBit(0);c>=0&&wet<0;c=affected.nextSetBit(c+1))if(free(r,c)){
                for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS4){
                    int n=c+offset;
                    if(free(r,n)&&!affected.get(n)){bridge=c;wet=n;break;}
                }
            }
            check(bridge>=0&&wet>=0&&field.cur[wet]==0&&field.cur[bridge]>0,"actual native conductive boundary");
            Level.set(bridge,Terrain.WATER);Level.set(wet,Terrain.WATER);
            int wandCell=bridge,staffCell=wet;
            WandOfMagicMissile wand=new WandOfMagicMissile();wand.curCharges=0;wand.partialCharge=.8f;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff(new WandOfMagicMissile());
            staff.wand().curCharges=0;staff.wand().partialCharge=.8f;
            check(r.floor.drop(wand,wandCell).peek()==wand&&r.floor.drop(staff,staffCell).peek()==staff,
                    "actual original physical ground wand and staff");
            int goldCell=bridge;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster gold=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster();
            gold.HP=gold.HT=100;gold.pos=goldCell;r.floor.mobs.add(gold);Actor.addDelayed(gold,1000f);
            check(Actor.findChar(goldCell)==gold&&gold.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)==null,
                    "actual ordinary GoldBoss native lightning exception");
            int ratCell=wet;Rat rat=new Rat();rat.HP=rat.HT=100;rat.pos=ratCell;r.floor.mobs.add(rat);Actor.addDelayed(rat,1000f);
            check(Actor.findChar(ratCell)==rat,"actual native mob on newly conductive cell");
            if(downed){h.HP=1;h.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual physical downed body before electricity");}
            int hp=h.HP,peerHP=peer.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            int power=field.cur[center],spread=field.cur[bridge];
            Actor.rebaseCoopActor(field,0f);tickDue(r,field);
            check(field.cur[center]==power-1&&field.cur[wet]>=spread-1&&field.cur[wet]>0
                    &&field.provenOwnerAt(wet)==null&&field.provenOwnerAt(center)==null,"actual native water spreads full power and no player claim");
            check(wand.curCharges==1&&Math.abs(wand.partialCharge-.133f)<.001f
                    &&staff.wand().curCharges==1&&Math.abs(staff.wand().partialCharge-.133f)<.001f,
                    "actual top physical ground wand and staff receive original .333 charge");
            check(gold.HP==100&&gold.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)!=null,
                    "actual native GoldBoss gets Haste instead of lightning damage");
            if(!downed&&power%2==0)
                check(h.HP==hp&&h.buff(Paralysis.class)!=null,"actual even native power applies paralysis but no hit");
            if(field.cur[wet]%2==1)check(rat.HP==100&&rat.buff(Paralysis.class)!=null,
                    "actual first even native conductive wave paralyzes ordinary mob");
            for(int i=0;i<5;i++)tickDue(r,field);
            check(Math.abs(wand.partialCharge-.798f)<.002f&&Math.abs(staff.wand().partialCharge-.798f)<.002f,
                    "actual six native ground charge pulses, no duplicate callback");
            // Native random damage includes zero. Observe further actual odd
            // pulses within the original lifetime if the initial rolls were
            // all zero; don't turn a random zero into a failed assertion.
            for(int i=6;i<16&&(rat.HP==100||!downed&&h.HP==hp);i++)tickDue(r,field);
            check((downed?h.HP==hp&&h.buff(Paralysis.class)==null:h.HP<hp)
                    &&rat.HP<100&&gold.HP==100&&peer.HP==peerHP&&peer.buff(Paralysis.class)==null,
                    "actual alternating natural lightning harms active body/mob, never downed/remote peer/GoldBoss: hero "+hp+" -> "+h.HP+" rat "+rat.HP+" boss "+gold.HP+" peer "+peerHP+" -> "+peer.HP);
            check(!r.party.friendlyFire()&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "actual ambient lightning never gains seat attribution or consent");
            if(path!=null)try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle saved=r.checkpoint();saved.put("native_elec_id",field.id());
                saved.put("native_elec_deadline",Actor.absoluteTime()+field.cooldown());saved.put("native_elec_grid",field.cur.clone());
                saved.put("native_elec_wand",wandCell);saved.put("native_elec_staff",staffCell);saved.put("native_elec_wet",wet);
                saved.put("native_elec_wand_partial",wand.partialCharge);saved.put("native_elec_staff_partial",staff.wand().partialCharge);
                saved.put("native_elec_wand_charge",wand.curCharges);saved.put("native_elec_staff_charge",staff.wand().curCharges);
                saved.put("native_elec_gold",gold.id());saved.put("native_elec_rat",rat.id());saved.put("native_elec_rat_hp",rat.HP);
                room.write(saved);
            }
        }
        static void read(CoopGeneratedRun r,int seat,com.watabou.utils.Bundle saved){
            Electricity field=(Electricity)r.floor.blobs.get(Electricity.class);
            int wet=saved.getInt("native_elec_wet");
            check(field.id()==saved.getInt("native_elec_id")&&field.provenOwnerAt(wet)==null&&r.floor.water[wet]
                    &&java.util.Arrays.equals(field.cur,saved.getIntArray("native_elec_grid"))
                    &&Math.abs(Actor.absoluteTime()+field.cooldown()-saved.getFloat("native_elec_deadline"))<.001f,
                    "actual native electrical grid, source, actor and deadline restored");
            Wand wand=(Wand)r.floor.heaps.get(saved.getInt("native_elec_wand")).peek();
            Wand staff=((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)
                    r.floor.heaps.get(saved.getInt("native_elec_staff")).peek()).wand();
            check(wand.curCharges==saved.getInt("native_elec_wand_charge")&&staff.curCharges==saved.getInt("native_elec_staff_charge")
                    &&Math.abs(wand.partialCharge-saved.getFloat("native_elec_wand_partial"))<.001f
                    &&Math.abs(staff.partialCharge-saved.getFloat("native_elec_staff_partial"))<.001f,
                    "actual preserved physical ground wand/staff native charge");
            Char gold=Actor.findCharById(saved.getInt("native_elec_gold")),rat=Actor.findCharById(saved.getInt("native_elec_rat"));
            check(gold instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster&&gold.HP==100
                    &&rat instanceof Rat&&rat.pos==wet&&rat.HP==saved.getInt("native_elec_rat_hp"),
                    "actual original mob identities and damage restored");
            long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            float w=wand.partialCharge,s=staff.partialCharge;int wc=wand.curCharges,sc=staff.curCharges;
            tickDue(r,field);
            check(Math.abs(wand.partialCharge-(w+.333f)%1f)<.001f&&wand.curCharges>=wc
                    &&Math.abs(staff.partialCharge-(s+.333f)%1f)<.001f&&staff.curCharges>=sc&&gold.HP==100
                    &&gold.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)!=null
                    &&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "actual resumed native ground charging and GoldBoss Haste, no replay or wrong credit");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean mixed=Boolean.parseBoolean(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chasm-electric-"),"0.3.2fix1",1006);
            if(args[2].equals("read"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);read(r,seat,saved);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                ChasmTypedBottleSmoke.prepare(r,seat,FAMILY,mixed);ChasmTypedBottleSmoke.arrive(r,seat,FAMILY,mixed);
                tick(r,seat,mixed,false,args[3]);
            }
            System.out.println("PASS native actual Chasm electric persisted water/ground/actors seat="+seat+" mixed="+mixed+" mode="+args[2]);
        }
    }

    /** Actual ownerless InfernalBrew chasm arrival, delayed native flame
     * effects on people, ground items, plants, terrain and opposing clouds. */
    public static final class ChasmInfernoSmoke {
        static final String FAMILY="brews.InfernalBrew";
        static void tick(CoopGeneratedRun r,int seat,boolean mixed,boolean downed,String path)throws Exception{
            int c=ChasmTypedBottleSmoke.verifyField(r,seat,FAMILY,mixed);
            java.util.BitSet affected=ChasmTypedBottleSmoke.geometry(r,FAMILY,c);
            Inferno field=(Inferno)r.floor.blobs.get(Inferno.class);
            r.floor.blobs.get(CursedFlame.class).fullyClear();
            for(int i=0;i<r.floor.length();i++)if(!affected.get(i)&&field.cur[i]>0)field.clear(i);
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            h.HP=h.HT;peer.HP=peer.HT;
            int far=-1,ground=-1,opposing=-1;
            for(int i=0;i<r.floor.length();i++)if(ChasmElectricSmoke.free(r,i)&&!affected.get(i)&&r.floor.distance(i,c)>5){far=i;break;}
            check(far>=0,"actual distant dry unaffected teammate");
            CoopFirstShopSmoke.moveFixture(r,peer,far);CoopFirstShopSmoke.moveFixture(r,h,c);
            for(int i=affected.nextSetBit(0);i>=0;i=affected.nextSetBit(i+1))if(ChasmElectricSmoke.free(r,i)&&i!=c){
                if(ground<0)ground=i;else if(opposing<0)opposing=i;
            }
            // A true radius-one arrival can occupy a narrow dead-end. The
            // ground fixture needs only one original non-stair affected cell.
            check(ground>=0,"actual native affected ground fixture");
            if(r.floor.water[c])Level.set(c,Terrain.EMPTY);
            Level.set(ground,Terrain.HIGH_GRASS);r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),ground);
            com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat raw=
                    new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat();
            raw.quantity(2);ScrollOfIdentify scroll=new ScrollOfIdentify();Shortsword sword=new Shortsword();
            Heap heap=r.floor.drop(raw,ground);r.floor.drop(scroll,ground);r.floor.drop(sword,ground);
            check(heap.items.contains(raw)&&heap.items.contains(scroll)&&heap.items.contains(sword)&&r.floor.plants.get(ground)!=null,
                    "actual physical meat, scroll, equipment and plant");
            ChasmTypedBottleSmoke.delay(Blob.seed(c,8,Fire.class));
            ChasmTypedBottleSmoke.delay(Blob.seed(ground,9,CursedFlame.class));
            ChasmTypedBottleSmoke.delay(Blob.seed(ground,6,Freezing.class));
            if(opposing>=0)ChasmTypedBottleSmoke.delay(Blob.seed(opposing,20,Blizzard.class));
            if(downed){h.HP=1;h.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual physical downed body before native Inferno");}
            int hp=h.HP,other=peer.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            Actor.rebaseCoopActor(field,0f);ChasmElectricSmoke.tickDue(r,field);
            check(Blob.volumeAt(c,Fire.class)==0&&Blob.volumeAt(ground,CursedFlame.class)==0&&Blob.volumeAt(ground,Freezing.class)==0,
                    "actual native Inferno extinguishes competing Fire, CursedFlame and Freezing");
            if(opposing>=0)check(Blob.volumeAt(opposing,Blizzard.class)==0&&Blob.volumeAt(opposing,Inferno.class)==0,
                    "actual native opposite Blizzard/Inferno cancellation");
            int sum=0;for(int v:field.cur)sum+=v;check(field.volume==sum&&sum>0,"actual native post-cancellation blob volume consistent");
            check(r.floor.plants.get(ground)==null&&r.floor.map[ground]==Terrain.EMBERS&&heap.items.contains(sword)
                    &&!heap.items.contains(raw)&&!heap.items.contains(scroll),"actual native original plant withered, vegetation destroyed, scroll burned and weapon preserved");
            Item cooked=null;for(Item item:heap.items)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat)cooked=item;
            check(cooked!=null&&cooked.quantity()==2,"actual original native meat cooking preserves quantity");
            Burning burning=h.buff(Burning.class);
            if(downed)check(h.HP==hp&&burning==null&&r.party.life(seat)==CoopParty.Life.DOWNED,"actual native nearby downed body protected");
            else {
                check(burning!=null&&burning.responsibleChar(h)==null&&field.provenOwnerAt(c)==null,"actual ambient native Burning no borrowed player cause");
                ChasmElectricSmoke.tickDue(r,burning);check(h.HP<hp,"actual native delayed Burning damage");
            }
            check(peer.HP==other&&peer.buff(Burning.class)==null&&!r.party.friendlyFire()
                    &&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "actual natural Inferno no borrowed seat credit or changed consent");
            if(path!=null)try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle saved=r.checkpoint();saved.put("native_inferno_id",field.id());
                saved.put("native_inferno_deadline",Actor.absoluteTime()+field.cooldown());saved.put("native_inferno_grid",field.cur.clone());
                saved.put("native_inferno_ground",ground);saved.put("native_inferno_opposing",opposing);saved.put("native_inferno_hp",h.HP);
                saved.put("native_inferno_burn",burning.id());saved.put("native_inferno_burn_deadline",Actor.absoluteTime()+burning.cooldown());
                room.write(saved);
            }
        }
        static void counter(CoopGeneratedRun r,int seat,boolean mixed)throws Exception{
            int c=ChasmTypedBottleSmoke.verifyField(r,seat,FAMILY,mixed);
            Inferno field=(Inferno)r.floor.blobs.get(Inferno.class);
            java.util.BitSet affected=ChasmTypedBottleSmoke.geometry(r,FAMILY,c);
            r.floor.blobs.get(CursedFlame.class).fullyClear();
            for(int i=0;i<r.floor.length();i++)if(!affected.get(i)&&field.cur[i]>0)field.clear(i);
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int opposite=-1,far=-1,far2=-1;
            for(int i=affected.nextSetBit(0);i>=0;i=affected.nextSetBit(i+1))
                if(i!=c&&ChasmElectricSmoke.free(r,i)){opposite=i;break;}
            for(int i=0;i<r.floor.length();i++)if(ChasmElectricSmoke.free(r,i)&&!affected.get(i)&&r.floor.distance(i,c)>5){
                if(far<0)far=i;else {far2=i;break;}
            }
            check(opposite>=0&&far>=0&&far2>=0,"actual required native cancellation fixture");
            CoopFirstShopSmoke.moveFixture(r,h,far);CoopFirstShopSmoke.moveFixture(r,peer,far2);
            Blizzard cold=Blob.seed(opposite,42,Blizzard.class);ChasmTypedBottleSmoke.delay(cold);
            check(cold.cur[opposite]==42&&field.cur[opposite]>0,"actual opposing original clouds both active");
            int a=h.HP,b=peer.HP;
            Actor.rebaseCoopActor(field,0f);ChasmElectricSmoke.tickDue(r,field);
            check(cold.cur[opposite]==0&&cold.volume==0&&field.cur[opposite]==0,"actual native opposite Inferno and Blizzard mutually canceled");
            int sum=0;for(int v:field.cur)sum+=v;check(sum==field.volume&&sum>0,"exact actual post-cancel active grid volume");
            check(h.HP==a&&peer.HP==b&&h.buff(Burning.class)==null&&peer.buff(Burning.class)==null,
                    "actual distant teammates unaffected by native counter");
        }
        static void read(CoopGeneratedRun r,int seat,com.watabou.utils.Bundle saved){
            Inferno field=(Inferno)r.floor.blobs.get(Inferno.class);Hero h=r.party.heroes()[seat];Burning burning=h.buff(Burning.class);
            int ground=saved.getInt("native_inferno_ground");Heap heap=r.floor.heaps.get(ground);boolean weapon=false,cooked=false,raw=false,scroll=false;
            for(Item item:heap.items){
                if(item instanceof Shortsword)weapon=true;
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat&&item.quantity()==2)cooked=true;
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat)raw=true;
                if(item instanceof ScrollOfIdentify)scroll=true;
            }
            check(r.floor.map[ground]==Terrain.EMBERS&&r.floor.plants.get(ground)==null&&weapon&&cooked&&!raw&&!scroll,
                    "actual cooked food, preserved weapon and terrain persisted without replay");
            check(field.id()==saved.getInt("native_inferno_id")&&java.util.Arrays.equals(field.cur,saved.getIntArray("native_inferno_grid"))
                    &&Math.abs(Actor.absoluteTime()+field.cooldown()-saved.getFloat("native_inferno_deadline"))<.001f
                    &&field.provenOwnerAt(h.pos)==null&&burning!=null&&burning.id()==saved.getInt("native_inferno_burn")
                    &&Math.abs(Actor.absoluteTime()+burning.cooldown()-saved.getFloat("native_inferno_burn_deadline"))<.001f
                    &&burning.responsibleChar(h)==null&&h.HP==saved.getInt("native_inferno_hp"),
                    "actual native flame grid and timed environmental Burning persisted");
            int hp=h.HP;long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            ChasmElectricSmoke.tickDue(r,burning);
            check(h.HP<hp&&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "actual resumed original uncredited Burning without duplicate initial arrival");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean mixed=Boolean.parseBoolean(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chasm-inferno-"),"0.3.2fix1",1006);
            if(args[2].equals("read"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);read(r,seat,saved);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                ChasmTypedBottleSmoke.prepare(r,seat,FAMILY,mixed);ChasmTypedBottleSmoke.arrive(r,seat,FAMILY,mixed);
                if(args[2].equals("counter"))counter(r,seat,mixed);else tick(r,seat,mixed,false,args[3]);
            }
            System.out.println("PASS native actual Chasm Inferno persisted ground and actor effects seat="+seat+" mixed="+mixed+" mode="+args[2]);
        }
    }

    /** Original crown-selected Ninja, exact physical main/child Spider
     * falls and its native fresh fuse at the next real shared floor. */
    public static final class ChasmSpiderSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider> BIG=CoopChainsSmoke.SpiderJarSmoke.BIG;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.SmallSpider> SMALL=CoopChainsSmoke.SpiderJarSmoke.SMALL;
        static final int NEXT=22;
        static com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb queued(Class<?> type){
            java.util.ArrayList<Item> pending=Dungeon.droppedItems.get(NEXT);
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb selected=null;
            check(pending!=null,"actual original queued Spider event");
            for(Item item:pending)if(item.getClass()==type&&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).coopPendingChasmSpider()){
                check(selected==null,"single original queued physical Spider");selected=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item;
            }
            check(selected!=null&&selected.fuse==null&&selected.quantity()==1,"exact owner-marked original unlit queue");return selected;
        }
        static void safeDestination(CoopGeneratedRun r,boolean unsafe){
            // The generated D22 remains the real native destination. These
            // controlled fixture changes guarantee the real random landing
            // has a bounded blast environment; production never resamples.
            CoopTransitionSmoke.clearThreats(r);
            r.floor.heaps.clear();r.floor.plants.clear();r.floor.traps.clear();
            for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.getTransition(i)==null){
                int t=r.floor.map[i];
                if(r.floor.pit[i]||t==Terrain.WELL||t==Terrain.SECRET_TRAP||t==Terrain.TRAP||t==Terrain.INACTIVE_TRAP
                        ||r.floor.flamable[i]&&t!=Terrain.GRASS&&t!=Terrain.HIGH_GRASS&&t!=Terrain.DOOR
                        &&t!=Terrain.OPEN_DOOR&&t!=Terrain.BARRICADE)Level.set(i,Terrain.EMPTY);
                if(unsafe&&r.floor.passable[i])r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),i);
            }
        }
        public static int[] prepare(CoopGeneratedRun r,int seat,String mode){
            CoopChainsSmoke.SpiderJarSmoke.fixture(r,seat,true);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(h.heroClass==HeroClass.NINJA&&h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar
                    &&h.pointsInTalent(Talent.POWER_GUNPOWDER)==4&&h.pointsInTalent(Talent.FIREWORK)==4,"actual original generated Ninja and native D20 crown/ranks");
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,21);
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,NEXT);
            safeDestination(r,mode.equals("unsafe"));
            ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_ENTRANCE,21);
            CoopTransitionSmoke.clearThreats(r);
            int c=-1;
            if(mode.equals("wire")){
                LevelTransition stair=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
                CoopTransitionSmoke.place(r,stair);
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){int i=h.pos+off;
                    if(ChasmElectricSmoke.free(r,i)&&i!=peer.pos){c=i;break;}}
            }else{
                c=CoopWandAreaSmoke.blastCenter(r);
                CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,peer,c-3*r.floor.width());
            }
            check(c>=0,"actual visible native target fixture");
            if(mode.equals("direct")||mode.equals("wire")||mode.equals("unsafe"))Level.set(c,Terrain.CHASM);
            ((com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor).charge=100;
            r.party.refreshVision();CoopConsumableSmoke.waitDue(r,h);
            check(h.fieldOfView[c],"actual selected native target visible");
            int stair=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT).cell();
            return new int[]{c,stair};
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb ground(CoopGeneratedRun r,int c,Class<?> type){
            return CoopChainsSmoke.SpiderJarSmoke.bomb(r,c,type);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse fuse(
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb b,Hero owner){
            check(b!=null&&b.fuse instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse
                    &&!b.coopPendingChasmSpider()&&!b.coopLitPickupAllowed(),"actual native nonloot live Spider");
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse f=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse)b.fuse;
            check(f.ownerId()==owner.id()&&Actor.findById(f.id())==f,"actual live scheduled owner-specific Spider");return f;
        }
        static void cast(CoopGeneratedRun r,int seat,int c,String mode){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)owner.belongings.armor;
            float expected=armor.charge-owner.armorAbility.chargeUse(owner);
            CoopEquipmentSmoke.act(r,peer,Kind.TARGET_ARMOR_ABILITY,c,0,false);CoopConsumableSmoke.waitDue(r,owner);
            float time=Actor.absoluteTime()+owner.cooldown();
            CoopEquipmentSmoke.act(r,owner,Kind.TARGET_ARMOR_ABILITY,c,0,true);
            check(Math.abs(armor.charge-expected)<.001f&&Math.abs(Actor.absoluteTime()+owner.cooldown()-time-1)<.001f,
                    "actual original crown charge and one personal turn, not free deferred effect");
            if(r.floor.pit[c]){
                check(queued(BIG)!=null&&r.floor.heaps.get(c)==null&&!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(r.floor),
                        "exact native pit throw remains unlit, no old-floor phantom");
                if(mode.equals("unsafe")){
                    // Controlled old-save orphan: it never gets either seat's
                    // actual casting identity merely by sharing the queue.
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider old=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider();
                    r.floor.drop(old,c);check(!old.coopPendingChasmSpider()&&old.fuse==null&&Dungeon.droppedItems.get(NEXT).contains(old),
                            "actual old unproven physical unit remains unauthenticated");
                }
                return;
            }
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb physical=ground(r,c,BIG);
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse old=fuse(physical,owner);
            if(mode.equals("child")){
                for(int n=0;ground(r,c,SMALL)==null;n++){
                    check(n<20,"actual original main detonates to child");ChasmElectricSmoke.tickDue(r,old);}
                physical=ground(r,c,SMALL);old=fuse(physical,owner);
                for(int i=0;i<2;i++)ChasmElectricSmoke.tickDue(r,old);
                check(old.ticks()==2,"actual original child had live progressed counter before fall");
            }
            int oldId=old.id();
            Level.set(c,Terrain.TRAP);com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap pit=
                    new com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap();
            r.floor.setTrap(pit,c).reveal();
            CoopDM300Smoke.event(r,()->r.floor.pressCell(c));
            Actor timer=null;
            for(Actor a:Actor.all())if(a instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit){
                check(timer==null,"one actual native physical Pitfall timer");timer=a;}
            check(timer!=null,"actual native Pitfall trap callback");
            ChasmElectricSmoke.tickDue(r,timer);
            check(queued(mode.equals("child")?SMALL:BIG)==physical&&Actor.findById(oldId)==null
                    &&r.floor.heaps.get(c)==null&&!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(r.floor),
                    "actual active physical Spider preserved by native fall, old fuse no longer scheduled");
        }
        public static int arrival(CoopGeneratedRun r,int seat,Class<?> type,boolean unsafe){
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb pending=queued(type);
            CoopTransitionSmoke.clearThreats(r);
            LevelTransition stair=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,stair);
            for(int i=0;r.driver.recovery(0)!=null||r.driver.recovery(1)!=null
                    ||r.party.heroes()[0].paralysed>0||r.party.heroes()[1].paralysed>0
                    ||r.party.heroes()[0].rooted||r.party.heroes()[1].rooted
                    ||r.party.inputs().mode()!=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.EXPLORATION;i++){
                check(i<200,"actual original cast/status recovery before floor vote");CoopWandAreaSmoke.next(r);}
            CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.place(r,stair);CoopTransitionSmoke.vote(r,stair);
            CoopFloorDriver.Result result=r.driver.advanceOne();
            check(result==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==NEXT,"actual Spider queue transition result="+result+" depth="+Dungeon.depth+" life0="+r.party.life(0)+" life1="+r.party.life(1)+" due="+r.driver.due()+" vote="+r.party.votedTransition());
            if(unsafe){
                check(queued(type)==pending&&!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(r.floor),
                        "unadmitted selected destination leaves same physical queue unlit, not removed or rerolled");
                java.util.ArrayList<Item> q=Dungeon.droppedItems.get(NEXT);boolean orphan=false;
                for(Item item:q)if(item!=pending&&item.getClass()==BIG){
                    com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb b=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item;
                    check(!b.coopPendingChasmSpider()&&b.fuse==null&&!orphan,"old unproven physical unit was never assigned a seat");
                    orphan=true;
                }
                check(orphan&&q.size()==2,"exact retained original physical typed and unproven units");
                return -1;
            }
            return inspect(r,seat,type,pending);
        }
        public static int inspect(CoopGeneratedRun r,int seat,Class<?> type,Item expected){
            check(Dungeon.depth==NEXT,"actual original next destination");int found=-1;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item.getClass()==type){
                check(found==-1&&(expected==null||expected==item),"exact physically single native arrival, not duplicate-drop");
                found=heap.pos;
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb b=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item;
                check(fuse(b,r.party.heroes()[seat]).ticks()==0,"actual newly armed original fuse resets counter after falling");
            }
            check(found>=0&&Dungeon.droppedItems.get(NEXT)==null
                    &&java.util.Arrays.stream(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopWarningCells(r.floor)).anyMatch(i->i==foundCell(r,type)),
                    "native armed arrival physical heap, queue consumed and visible warning geometry");
            return found;
        }
        static int foundCell(CoopGeneratedRun r,Class<?> type){for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item.getClass()==type)return heap.pos;return -1;}
        static void finish(CoopGeneratedRun r,int seat,int c,Class<?> type){finish(r,seat,c,type,"normal");}
        static void finish(CoopGeneratedRun r,int seat,int c,Class<?> type,String consent){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            // An actual live Spider fuse itself is a threat. Do not run the
            // exploration-clearing helper through its native timers.
            for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
            r.party.refreshVision();
            for(Hero owner:r.party.heroes())if(owner.pos==c){
                int n=-1;for(int k=0;k<r.floor.length();k++)if(ChasmElectricSmoke.free(r,k)&&r.floor.distance(k,c)>3){n=k;break;}
                check(n>=0,"actual empty safe fixture outside blast");CoopFirstShopSmoke.moveFixture(r,owner,n);
            }
            int peerCell=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int n=c+off;if(ChasmElectricSmoke.free(r,n)&&r.floor.adjacent(n,c)){peerCell=n;break;}}
            check(peerCell>=0,"actual accessible peer inside native Spider radius");
            CoopFirstShopSmoke.moveFixture(r,peer,peerCell);
            if(consent.equals("friendly")||consent.equals("revoke")){
                peer.HP=peer.HT=1000;CoopWandAreaSmoke.allowFriendlyFire(r);}
            Rat target=new Rat();target.HP=target.HT=1200;target.pos=c;r.floor.mobs.add(target);Actor.addDelayed(target,1000f);
            check(Actor.findChar(c)==target&&Actor.findChar(peerCell)==peer,"actual enemy and peer native blast targets");
            long a=r.party.combatStats().run(seat).dealt,b=r.party.combatStats().run(1-seat).dealt;
            int pp=peer.HP,initial=target.HP;
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb physical=ground(r,c,type);
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse f=fuse(physical,h);
            int max=type==SMALL?15:3;
            for(int i=0;i<max;i++){
                check(f.ticks()==i,"exact original fresh fuse tick index "+i);ChasmElectricSmoke.tickDue(r,f);
                if(i==0&&consent.equals("revoke"))CoopWandAreaSmoke.disableFriendlyFire(r,peer);
            }
            check(ground(r,c,type)==null&&target.HP<initial&&(consent.equals("friendly")?peer.HP<pp:peer.HP==pp)
                    &&r.party.combatStats().run(seat).dealt>a
                    &&r.party.combatStats().run(1-seat).dealt==b,"actual original blast attributed exclusively to casting seat, default FF unchanged");
            if(type==BIG){
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb child=ground(r,c,SMALL);
                check(fuse(child,h).ticks()==0,"actual original FIREWORK child owned by same caster after landing");
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse f2=fuse(child,h);
                Buff.detach(target,Burning.class);int hp=target.HP;
                for(int i=0;i<15;i++){check(f2.ticks()==i,"actual child counter "+i);ChasmElectricSmoke.tickDue(r,f2);}
                check(ground(r,c,SMALL)==null&&target.HP<hp&&(consent.equals("friendly")?peer.HP<pp:peer.HP==pp),
                        "actual original child blast after natural arrival under current consent");
            }
            check(!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(r.floor)&&Dungeon.droppedItems.get(NEXT)==null,
                    "no duplicated active/queued Spider after real native effects");
        }
        static void saveArrival(CoopGeneratedRun r,int seat,int c,Class<?> type,String path)throws Exception{
            try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle saved=r.checkpoint();saved.put("arrival_spider_cell",c);
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse f=fuse(ground(r,c,type),r.party.heroes()[seat]);
                saved.put("arrival_spider_id",f.id());saved.put("arrival_spider_deadline",Actor.absoluteTime()+f.cooldown());room.write(saved);
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String method=args[1],mode=args[2];Class<?> type=method.equals("child")?SMALL:BIG;
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chasm-spider-"),"0.3.2fix1",1006);
            if(mode.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);
                    int c;
                    if(mode.equals("read-arrival")){
                        c=inspect(r,seat,type,null);com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse f=fuse(ground(r,c,type),r.party.heroes()[seat]);
                        check(c==saved.getInt("arrival_spider_cell")&&f.id()==saved.getInt("arrival_spider_id")
                                &&Math.abs(Actor.absoluteTime()+f.cooldown()-saved.getFloat("arrival_spider_deadline"))<.001f,"actual fresh JVM exact native destination fuse id and deadline");
                    }else c=arrival(r,seat,type,false);
                    finish(r,seat,c,type);
                }
            }else {
                HeroClass ninja=HeroClass.NINJA;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopRogueSmoke.CoopNinjaSmoke.seed(),seat==0?ninja:HeroClass.WARRIOR,seat==1?ninja:HeroClass.WARRIOR)){
                    int[] cells=prepare(r,seat,method);cast(r,seat,cells[0],method);
                    if(mode.equals("write-queue"))ReclaimDartSmoke.save(r,args[3]);
                    else {
                        int c=arrival(r,seat,type,method.equals("unsafe"));
                        if(mode.equals("write-arrival"))saveArrival(r,seat,c,type,args[3]);else if(c>=0)finish(r,seat,c,type,mode);
                    }
                }
            }
            System.out.println("PASS native actual Chasm Spider seat="+seat+" method="+method+" mode="+mode);
        }
    }

    /** Actual queued Aqua Brew: native random/fallback destination, full
     * original geyser pressure or untouched whole physical deferred bottle. */
    public static final class ChasmAquaSmoke {
        static final String FAMILY="brews.AquaBrew";
        static final int MARK=29;
        static Potion queued(){
            java.util.ArrayList<Item> q=Dungeon.droppedItems.get(2);if(q==null)return null;
            for(Item i:q)if(i.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew.class)return (Potion)i;
            return null;
        }
        static void clear(Level level){
            level.heaps.clear();level.plants.clear();level.traps.clear();
            for(int i=0;i<level.length();i++)if(level.insideMap(i)&&level.getTransition(i)==null){
                int tile=level.map[i];
                if(level.pit[i]||tile==Terrain.WELL||tile==Terrain.TRAP||tile==Terrain.SECRET_TRAP||tile==Terrain.INACTIVE_TRAP
                        ||tile==Terrain.HIGH_GRASS||tile==Terrain.FURROWED_GRASS)Level.set(i,Terrain.EMPTY);
            }
        }
        static void marker(Level level){
            Fire f=(Fire)level.blobs.get(Fire.class);if(f!=null)f.fullyClear();
            CursedFlame cf=(CursedFlame)level.blobs.get(CursedFlame.class);if(cf!=null)cf.fullyClear();
            for(int i=0;i<level.length();i++)if(level.insideMap(i)&&!level.solid[i]){
                f=Blob.seed(i,MARK,Fire.class);cf=Blob.seed(i,MARK,CursedFlame.class);
            }
            check(f!=null&&cf!=null,"actual native paired fire marker");ChasmTypedBottleSmoke.delay(f);ChasmTypedBottleSmoke.delay(cf);
        }
        public static int prepare(CoopGeneratedRun r,int seat,String mode)throws Exception{
            CoopTransitionSmoke.clearThreats(r);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            CoopTransitionSmoke.clearThreats(r);clear(r.floor);
            int c=r.floor.entrance();
            if(!mode.equals("random")){
                // Controlled retained D2 confines the original respawn search
                // to visible entrance terrain, giving its real fallback.
                for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.getTransition(i)==null)
                    Level.set(i,r.floor.distance(c,i)<=3?Terrain.EMPTY:Terrain.WALL);
                check(r.floor.distance(c,r.floor.exit())>3,"actual distinct original exit");
            }
            if(mode.equals("unsafe")){
                // Every available ray from the original entrance has an
                // unaudited distal pressure, with a free adjacent arrival.
                int n=0;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int mine=c+2*off;
                    if(!r.floor.insideMap(mine)||r.floor.distance(c,mine)!=2||!r.floor.passable[mine])continue;
                    Level.set(mine,Terrain.SECRET_TRAP);
                    r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap(),mine).hide();n++;
                }
                check(n>0,"controlled possible original center push cells");
            }
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(r,t);CoopTransitionSmoke.untilHero(r);marker(r.floor);
            CoopTransitionSmoke.vote(r,t);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==1,"actual retained native destination");
            Potion b=ChasmDeliverySmoke.bottle(FAMILY);b.quantity(3);r.floor.drop(b,ChasmDeliverySmoke.emptyChasm(r));
            check(queued()==b&&b.quantity()==3,"exact physical three-unit Aqua queue");
            LevelTransition next=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,next);CoopTransitionSmoke.untilHero(r);return next.cell();
        }
        static void arrival(CoopGeneratedRun r){ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);}
        public static int verify(CoopGeneratedRun r,int seat,String mode){
            check(Dungeon.depth==2,"actual original destination");
            int c=r.floor.entrance();Fire f=(Fire)r.floor.blobs.get(Fire.class);CursedFlame cf=(CursedFlame)r.floor.blobs.get(CursedFlame.class);
            check(f!=null&&cf!=null,"actual retained native fire fields");
            java.util.BitSet cleared=new java.util.BitSet();
            for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&!r.floor.solid[i]){
                int a=f.cur[i],b=cf.cur[i];check(a==b&&(a==0||a==MARK),"exact original synchronous paired fire clear");
                if(a==0)cleared.set(i);
            }
            if(mode.equals("unsafe")){
                check(queued()!=null&&queued().quantity()==3&&cleared.isEmpty(),"unsafe native trajectory retained exact whole physical bottle, no partial flood");
                int n=0;
                for(Trap hidden:r.floor.traps.valueList())if(hidden instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap){
                    check(!hidden.visible&&hidden.active&&r.floor.map[hidden.pos]==Terrain.SECRET_TRAP,
                            "unaudited hidden trap retained, no secret pressure or probe");n++;
                }
                check(n>0,"actual unaudited physical trap remained");return c;
            }
            check(queued()==null&&!cleared.isEmpty(),"actual environment consumed whole Aqua stack exactly once");
            int center=-1;
            for(int candidate=0;candidate<r.floor.length();candidate++){
                if(!r.floor.insideMap(candidate)||r.floor.solid[candidate]||!cleared.get(candidate))continue;
                if(mode.equals("fallback")&&candidate!=c)continue;
                com.watabou.utils.PathFinder.buildDistanceMap(candidate,com.watabou.utils.BArray.not(r.floor.solid,null),2);
                boolean valid=true;
                for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&!r.floor.solid[i]){
                    int dist=com.watabou.utils.PathFinder.distance[i];
                    if(dist<=1&&!cleared.get(i)||dist>2&&cleared.get(i)){valid=false;break;}
                }
                if(valid){center=candidate;break;}
            }
            check(center>=0,"actual exact full inner radius and native random outer radius-two subset");
            int water=0;
            for(int i=cleared.nextSetBit(0);i>=0;i=cleared.nextSetBit(i+1))if(r.floor.water[i])water++;
            check(water>0,"actual original terrain converted to water");
            if(mode.equals("fallback")){
                Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
                check(a.pos!=c||r.floor.distance(b.pos,c)>1,"actual native fallback displaced at least one original nearby actor");
                check(!r.party.friendlyFire(),"natural environment unaffected by default-off consent");
            }
            return center;
        }
        static void direct(CoopGeneratedRun r,int seat,boolean downed)throws Exception{
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            for(int y=-3;y<=3;y++)for(int x=-3;x<=3;x++){
                int i=c+y*w+x;if(r.floor.insideMap(i)&&r.floor.getTransition(i)==null){
                    r.floor.traps.remove(i);r.floor.plants.remove(i);Level.set(i,Terrain.EMPTY);}
            }
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,c+1);CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            h.HP=h.HT;peer.HP=peer.HT;
            if(downed){h.HP=1;h.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual native downed fixture");}
            else Buff.affect(h,Burning.class).reignite(h);
            Buff.affect(peer,Burning.class).reignite(peer);
            Mob fiery=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
            fiery.HP=fiery.HT;fiery.pos=c-1;r.floor.mobs.add(fiery);Actor.add(fiery);
            int hp=fiery.HP,hpos=h.pos,ppos=peer.pos;
            long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            int converted=c+w;Level.set(converted,Terrain.SECRET_TRAP);r.floor.setTrap(new AlarmTrap(),converted).hide();
            ChasmTypedBottleSmoke.delay(Blob.seed(c,MARK,Fire.class));ChasmTypedBottleSmoke.delay(Blob.seed(c,MARK,CursedFlame.class));
            Potion bottle=ChasmDeliverySmoke.bottle(FAMILY);
            check(bottle.coopChasmShatterAllowed(c),"actual native complete possible push geometry");
            CoopDM300Smoke.event(r,()->bottle.shatterForCoopChasmArrival(c));
            check(fiery.HP<hp&&fiery.pos==c-3&&peer.pos==ppos-2*w&&peer.buff(Burning.class)==null,
                    "actual original fiery damage, native mob and player knockback, beneficial extinguish: "+fiery.HP+"/"+fiery.pos+"/"+peer.pos);
            if(downed)check(h.pos==hpos&&r.party.life(seat)==CoopParty.Life.DOWNED,"actual downed body does not move or get hostile status");
            else check(h.pos==hpos+2&&h.buff(Burning.class)==null,"actual second active seat moves and extinguishes");
            check(r.floor.water[converted]&&r.floor.traps.get(converted)==null&&Blob.volumeAt(c,Fire.class)==0
                    &&Blob.volumeAt(c,CursedFlame.class)==0,"actual native empty inner hidden trap dissolved and both flames cleared");
            check(r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b&&!r.party.friendlyFire(),
                    "actual ownerless native water damage not attributed to either private hero");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chasm-aqua-"),"0.3.2fix1",1006);
            if(phase.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);
                    if(phase.equals("read-queue")){check(queued()!=null&&queued().quantity()==3,"exact physical restored Aqua queue");arrival(r);}
                    int c=verify(r,seat,mode);
                    if(phase.equals("read-arrival"))check(c==saved.getInt("native_aqua_center")
                            &&java.util.Arrays.equals(r.floor.map,saved.getIntArray("native_aqua_map"))
                            &&r.party.heroes()[0].pos==saved.getInt("native_aqua_pos0")&&r.party.heroes()[1].pos==saved.getInt("native_aqua_pos1"),
                            "actual native terrain and displacement checkpoint restored without replay");
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("direct")||mode.equals("downed"))direct(r,seat,mode.equals("downed"));
                else {
                    prepare(r,seat,mode);
                    if(phase.equals("write-queue"))ReclaimDartSmoke.save(r,args[3]);
                    else {
                        arrival(r);int c=verify(r,seat,mode);
                        if(phase.equals("write-arrival"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                            com.watabou.utils.Bundle saved=r.checkpoint();saved.put("native_aqua_center",c);
                            saved.put("native_aqua_map",r.floor.map.clone());saved.put("native_aqua_pos0",r.party.heroes()[0].pos);
                            saved.put("native_aqua_pos1",r.party.heroes()[1].pos);room.write(saved);}
                    }
                }
            }
            System.out.println("PASS native actual Aqua Brew chasm seat="+seat+" mode="+mode+" phase="+phase);
        }
    }

    /** Exact synchronous original SnapFreeze after a physical chasm fall.
     * All possible initial native item candidates must be audited; native
     * random item choice and original cold/roots remain unchanged. */
    public static final class ChasmSnapSmoke {
        static final String FAMILY="exotic.PotionOfSnapFreeze";
        static Potion queued(){
            java.util.ArrayList<Item> q=Dungeon.droppedItems.get(2);if(q==null)return null;
            for(Item i:q)if(i.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze.class)return (Potion)i;
            return null;
        }
        static void clearInventory(Hero h){
            for(Item item:h.belongings.backpack.items.toArray(new Item[0]))
                if(item instanceof Potion||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat)
                    item.detachAll(h.belongings.backpack);
        }
        static int count(Hero h,Class<?> type){
            int n=0;for(Item item:h.belongings)if(item.getClass()==type)n+=item.quantity();return n;
        }
        static int count(Heap heap,Class<?> type){
            int n=0;if(heap!=null)for(Item item:heap.items)if(item.getClass()==type)n+=item.quantity();return n;
        }
        static final Class<?> MEAT=com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat.class;
        static final Class<?> FROZEN=com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio.class;
        static final Class<?> HEAL=com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class;
        static final Class<?> UNSTABLE=com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew.class;
        static Item meat(int n){
            Item i=new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat();i.quantity(n);return i;
        }
        static Potion heal(int n){
            Potion i=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();i.quantity(n);return i;
        }
        public static int prepare(CoopGeneratedRun r,int seat,String mode)throws Exception{
            CoopTransitionSmoke.clearThreats(r);ChasmDeliverySmoke.leave(r,LevelTransition.Type.REGULAR_EXIT,2);
            CoopTransitionSmoke.clearThreats(r);ChasmAquaSmoke.clear(r.floor);
            for(Hero h:r.party.heroes())clearInventory(h);
            // Every legitimate native random arrival has exact physical
            // ground candidates, including a whole unaudited sample in the
            // negative fixture; no assertion relies on a chosen RNG cell.
            for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&!r.floor.solid[i]){
                r.floor.drop(meat(2),i);r.floor.drop(heal(2),i);
                if(mode.equals("unsafe"))r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew(),i);
            }
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(r,t);CoopTransitionSmoke.untilHero(r);ChasmAquaSmoke.marker(r.floor);
            CoopTransitionSmoke.vote(r,t);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==1,"actual retained native SnapFreeze destination");
            Potion b=ChasmDeliverySmoke.bottle(FAMILY);b.quantity(3);r.floor.drop(b,ChasmDeliverySmoke.emptyChasm(r));
            check(queued()==b&&b.quantity()==3,"exact physical three-unit SnapFreeze queue");
            LevelTransition next=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,next);CoopTransitionSmoke.untilHero(r);return next.cell();
        }
        public static int verify(CoopGeneratedRun r,int seat,String mode){
            check(Dungeon.depth==2,"actual original destination");
            Fire fire=(Fire)r.floor.blobs.get(Fire.class);CursedFlame cursed=(CursedFlame)r.floor.blobs.get(CursedFlame.class);
            check(fire!=null&&cursed!=null,"actual original competing fire fields");
            java.util.BitSet cleared=new java.util.BitSet();
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&!r.floor.solid[c]){
                int a=fire.cur[c],b=cursed.cur[c];
                check(a==b&&(a==0||a==ChasmAquaSmoke.MARK),"only exact native immediate cells clear both flame types");
                if(a==0)cleared.set(c);
                Heap heap=r.floor.heaps.get(c);
                check(count(heap,MEAT)==(a==0?0:2)&&count(heap,FROZEN)==(a==0?2:0)&&count(heap,HEAL)==(a==0?0:2),
                        "actual exact physical ground potion shatter and two meats frozen only in original affected footprint cell="+c);
                if(mode.equals("unsafe"))check(count(heap,UNSTABLE)==1,"actual unreviewed ground sample neither drawn nor destroyed");
            }
            if(mode.equals("unsafe")){
                check(queued()!=null&&queued().quantity()==3&&cleared.isEmpty(),
                        "whole unsafe physical stack deferred, no partial status or item callback");return -1;
            }
            check(queued()==null&&!cleared.isEmpty(),"actual complete original SnapFreeze field consumed entire queue stack");
            int center=-1;
            for(int c=cleared.nextSetBit(0);c>=0;c=cleared.nextSetBit(c+1)){
                java.util.BitSet nativeCells=new java.util.BitSet();
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS9){
                    int i=c+off;if(r.floor.insideMap(i)&&!r.floor.solid[i])nativeCells.set(i);}
                if(nativeCells.equals(cleared)){center=c;break;}
            }
            check(center>=0,"exact original 3x3 synchronous non-solid native geometry, no extra blast");
            return center;
        }
        static void direct(CoopGeneratedRun r,int seat,String mode,String path)throws Exception{
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
                int i=c+y*w+x;r.floor.traps.remove(i);r.floor.plants.remove(i);
                if(r.floor.getTransition(i)==null)Level.set(i,Terrain.EMPTY);
            }
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,c+1);CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            clearInventory(h);clearInventory(peer);h.HP=h.HT;peer.HP=peer.HT;
            check(heal(2).collect(h.belongings.backpack)&&meat(2).collect(peer.belongings.backpack),
                    "actual physical root-backpack native draw candidates");
            if(mode.equals("multiple"))check(meat(2).collect(h.belongings.backpack),"actual full original random two-type candidate pool");
            if(mode.equals("blocked"))check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew().collect(h.belongings.backpack),
                    "actual direct unreviewed original candidate");
            Level.set(peer.pos,Terrain.WATER);
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb physical=null;Actor fuse=null;
            if(mode.equals("bomb")){
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb carried=new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();
                check(carried.collect(h.belongings.backpack),"actual native physical ordinary bomb");
                r.floor.heaps.remove(c);r.party.refreshVision();
                act(r,h,Kind.THROW_BOMB,handle(r,h,carried),c,true);
                physical=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)r.floor.heaps.get(c).peek();
                check(physical.fuse instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse,"actual native independent owner fuse before cold");
                fuse=physical.fuse;
            }
            if(mode.equals("downed")){
                h.HP=1;h.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.life(seat)==CoopParty.Life.DOWNED,"actual native downed owner");
            }
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief thief=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief();
            thief.pos=c-1;thief.item=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste();
            r.floor.mobs.add(thief);Actor.add(thief);
            int ground=c+w;
            r.floor.heaps.remove(ground);r.floor.drop(heal(3),ground);r.floor.drop(meat(2),ground);
            ChasmTypedBottleSmoke.delay(Blob.seed(c,25,Fire.class));ChasmTypedBottleSmoke.delay(Blob.seed(c,25,CursedFlame.class));
            Potion bottle=ChasmDeliverySmoke.bottle(FAMILY);
            if(mode.equals("blocked")){
                check(!bottle.coopChasmShatterAllowed(c)&&h.buff(Frost.class)==null&&peer.buff(Frost.class)==null
                        &&thief.item!=null&&count(r.floor.heaps.get(ground),HEAL)==3&&Blob.volumeAt(c,Fire.class)==25,
                        "complete candidate preflight rejects before any physical or state effect");return;
            }
            check(bottle.coopChasmShatterAllowed(c),"all genuine original instant candidates audited without filtering");
            long a=r.party.combatStats().run(0).dealt,b=r.party.combatStats().run(1).dealt;
            int p0=h.pos,p1=peer.pos,hp=h.HP,other=peer.HP;
            CoopDM300Smoke.event(r,()->bottle.shatterForCoopChasmArrival(c));
            Frost cold=peer.buff(Frost.class);Roots roots=peer.buff(Roots.class);
            check(cold!=null&&roots!=null&&Math.abs(cold.cooldown()-3*Frost.DURATION*peer.resist(Frost.class))<.01f
                    &&Math.abs(roots.cooldown()-2*Roots.DURATION*peer.resist(Roots.class))<.01f,
                    "actual native water triple Frost duration and twofold Roots: "+(cold==null?0:cold.cooldown())+"/"+(roots==null?0:roots.cooldown()));
            check(count(peer,MEAT)==1&&count(peer,FROZEN)==1,"actual one native original meat selection cooked from water occupant");
            if(mode.equals("downed"))check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.buff(Frost.class)==null&&h.buff(Roots.class)==null&&count(h,HEAL)==2,
                    "actual downed body untouched including private carried potion");
            else {
                check(h.buff(Frost.class)!=null&&h.buff(Roots.class)!=null,"actual dry occupant receives native Frost and Roots");
                if(mode.equals("multiple"))check(count(h,HEAL)+count(h,MEAT)==3
                        &&count(h,FROZEN)==(count(h,MEAT)==1?1:0),"all genuine eligible random candidates retained; exactly one physical unit chosen");
                else check(count(h,HEAL)==1,"actual exact native carried potion one-unit shatter");
            }
            check(thief.item==null&&thief.buff(Frost.class)!=null&&thief.buff(Roots.class)!=null,
                    "actual original Thief held potion cleared once and status applied");
            check(count(r.floor.heaps.get(ground),HEAL)==0&&count(r.floor.heaps.get(ground),FROZEN)==2
                    &&Blob.volumeAt(c,Fire.class)==0&&Blob.volumeAt(c,CursedFlame.class)==0,
                    "actual ground whole stack shatter and exact two meats frozen, both fires clear");
            check(h.pos==p0&&peer.pos==p1&&h.HP==hp&&peer.HP==other&&!r.party.friendlyFire()
                    &&r.party.combatStats().run(0).dealt==a&&r.party.combatStats().run(1).dealt==b,
                    "natural original control both seats, no guessed owner or damage");
            if(mode.equals("bomb"))check(physical.fuse==null&&Actor.findById(fuse.id())==null
                    &&r.floor.heaps.get(c).items.contains(physical),"actual native cold extinguishes exact proved live ordinary fuse, preserves physical bomb");
            if(path!=null)try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle saved=r.checkpoint();saved.put("native_snap_ground",ground);
                saved.put("native_snap_thief",thief.id());saved.put("native_snap_cold",cold.id());saved.put("native_snap_roots",roots.id());
                saved.put("native_snap_cold_deadline",Actor.absoluteTime()+cold.cooldown());saved.put("native_snap_roots_deadline",Actor.absoluteTime()+roots.cooldown());room.write(saved);
            }
        }
        static void readStatus(CoopGeneratedRun r,int seat,com.watabou.utils.Bundle saved){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Frost cold=peer.buff(Frost.class);Roots roots=peer.buff(Roots.class);
            Actor t=Actor.findById(saved.getInt("native_snap_thief"));int cell=saved.getInt("native_snap_ground");
            check(cold!=null&&roots!=null&&cold.id()==saved.getInt("native_snap_cold")&&roots.id()==saved.getInt("native_snap_roots")
                    &&Math.abs(Actor.absoluteTime()+cold.cooldown()-saved.getFloat("native_snap_cold_deadline"))<.001f
                    &&Math.abs(Actor.absoluteTime()+roots.cooldown()-saved.getFloat("native_snap_roots_deadline"))<.001f,
                    "actual native Frost/Roots actor identity and exact clock restored");
            check(t instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)t).item==null
                    &&count(h,HEAL)==1&&count(peer,MEAT)==1&&count(peer,FROZEN)==1
                    &&count(r.floor.heaps.get(cell),HEAL)==0&&count(r.floor.heaps.get(cell),FROZEN)==2,
                    "exact physical owner/ground/Thief outcomes restored without replay");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chasm-snap-"),"0.3.2fix1",1006);
            if(phase.startsWith("read-"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                    CoopChainsSmoke.CoopHoneySmoke.connect(r);
                    if(phase.equals("read-status"))readStatus(r,seat,saved);
                    else{
                        if(phase.equals("read-queue")){check(queued()!=null&&queued().quantity()==3,"actual restored physical queue");ChasmAquaSmoke.arrival(r);}
                        int center=verify(r,seat,mode);
                        if(phase.equals("read-arrival"))check(center==saved.getInt("native_snap_center"),"exact native ground outcome without replay");
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("direct")||mode.equals("downed")||mode.equals("multiple")||mode.equals("blocked")||mode.equals("bomb"))
                    direct(r,seat,mode,phase.equals("write-status")?args[3]:null);
                else {
                    prepare(r,seat,mode);
                    if(phase.equals("write-queue"))ReclaimDartSmoke.save(r,args[3]);
                    else {
                        ChasmAquaSmoke.arrival(r);int center=verify(r,seat,mode);
                        if(phase.equals("write-arrival"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                            com.watabou.utils.Bundle saved=r.checkpoint();saved.put("native_snap_center",center);room.write(saved);}
                    }
                }
            }
            System.out.println("PASS native actual SnapFreeze chasm seat="+seat+" mode="+mode+" phase="+phase);
        }
    }

    /** Exercise actual original BlizzardBrew and synchronous native frozen
     * physical bottles during its scheduled cloud tick. Never open the
     * delayed chasm admission merely because this scoped path is proven. */
    public static final class NativeBlizzardBufferSmoke {
        static int fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r);
            int far0=-1,far1=-1;
            for(int i=0;i<r.floor.length();i++)if(ChasmElectricSmoke.free(r,i)&&r.floor.distance(c,i)>5){
                if(far0<0)far0=i;else{far1=i;break;}
            }
            check(far0>=0&&far1>=0,"actual two unaffected original actor cells");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,far0);CoopFirstShopSmoke.moveFixture(r,p,far1);
            ChasmSnapSmoke.clearInventory(h);ChasmSnapSmoke.clearInventory(p);
            for(Class<? extends Blob> type:java.util.Arrays.<Class<? extends Blob>>asList(Blizzard.class,Inferno.class,Fire.class,
                    CursedFlame.class,Freezing.class,ToxicGas.class)){
                Blob b=r.floor.blobs.get(type);if(b!=null)b.fullyClear();
            }
            r.party.refreshVision();return c;
        }
        static Blizzard cloud(CoopGeneratedRun r){return (Blizzard)r.floor.blobs.get(Blizzard.class);}
        static void consistent(Blizzard b){
            int sum=0;if(b.cur!=null)for(int v:b.cur)sum+=v;
            check(sum==b.volume,"actual native Blizzard next-grid mass exact: actual="+sum+" volume="+b.volume);
        }
        static void initial(CoopGeneratedRun r,int center,Hero source){
            Potion brew=new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew();
            CoopDM300Smoke.event(r,()->brew.shatterFromEnvironment(source,center));
            Blizzard b=cloud(r);check(b!=null&&Actor.findById(b.id())==b&&b.volume==1080,
                    "actual original 120 per native neighbor, solid redistribution and one physical shatter");
            int expectedCenter=120;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int i=center+off;
                if(r.floor.solid[i])expectedCenter+=120;
                else check(b.cur[i]==120&&b.provenOwnerAt(i)==source,"actual exact neighbor quantity and real native source");
            }
            check(b.cur[center]==expectedCenter&&b.provenOwnerAt(center)==source,"actual original center quantity and source");
            consistent(b);
        }
        static void tick(CoopGeneratedRun r,Blizzard b){
            Actor.rebaseCoopActor(b,0f);ChasmElectricSmoke.tickDue(r,b);consistent(b);
        }
        static void counter(CoopGeneratedRun r,int seat)throws Exception{
            int c=fixture(r,seat);
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)Level.set(c+off,Terrain.WALL);
            initial(r,c,null);Blizzard b=cloud(r);
            Inferno other=Blob.seed(c,60,Inferno.class);ChasmTypedBottleSmoke.delay(other);
            check(b.cur[c]==1080&&Blob.volumeAt(c,Inferno.class)==60,"actual opposing original native cold and flame");
            tick(r,b);
            check(b.volume==0&&b.cur[c]==0&&other.volume==0&&other.cur[c]==0,
                    "actual original opposite cancellation empties both fields");
            r.checkpoint();
        }
        static void purity(CoopGeneratedRun r,int seat)throws Exception{
            int c=fixture(r,seat);initial(r,c,null);Blizzard b=cloud(r);
            Potion unit=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity();unit.quantity(2);
            Heap heap=r.floor.drop(unit,c);
            ToxicGas other=Blob.seed(c+1,35,ToxicGas.class);ChasmTypedBottleSmoke.delay(other);
            check(heap.items.contains(unit)&&unit.quantity()==2&&other.cur[c+1]==35,"actual whole native physical Purity stack and gas");
            tick(r,b);
            check(r.floor.heaps.get(c)==null&&b.volume==0&&other.volume==0,
                    "actual original nested frozen Purity removed stack and all local native diffused cold, no resurrection");
            r.checkpoint();
        }
        static void self(CoopGeneratedRun r,int seat,boolean mixed,String path)throws Exception{
            int c=fixture(r,seat);Hero owner=r.party.heroes()[seat];
            initial(r,c,owner);Blizzard b=cloud(r);
            if(mixed)Blob.seed(c,3,Blizzard.class);
            tick(r,b);int[] base=b.cur.clone();
            boolean[] signed=new boolean[base.length];
            for(int i=0;i<base.length;i++)signed[i]=b.provenOwnerAt(i)==owner;
            b.fullyClear();initial(r,c,owner);check(cloud(r)==b,"actual same existing native scheduled cloud actor");
            if(mixed)Blob.seed(c,3,Blizzard.class);
            Potion unit=new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew();unit.quantity(2);
            Heap heap=r.floor.drop(unit,c);
            check(heap.items.contains(unit)&&unit.quantity()==2,"actual physical whole original nested Blizzard stack");
            tick(r,b);
            java.util.BitSet ring=new java.util.BitSet();
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS9)ring.set(c+off);
            for(int i=0;i<base.length;i++){
                check(b.cur[i]==base[i]+(ring.get(i)?120:0),
                        "actual native frozen Blizzard physical stack seeds exact one 1080 next-grid contribution at cell "+i
                                +" expected="+(base[i]+(ring.get(i)?120:0))+" actual="+b.cur[i]);
                boolean expected=ring.get(i)?!mixed:signed[i];
                check((b.provenOwnerAt(i)==owner)==expected,"actual mixed or proven native source in next grid cell "+i);
            }
            check(r.floor.heaps.get(c)==null,"actual original whole nested two-unit stack consumed once");
            if(path!=null)try(CoopRoomStore room=new CoopRoomStore(Paths.get(path))){
                com.watabou.utils.Bundle saved=r.checkpoint();saved.put("native_blz_center",c);saved.put("native_blz_id",b.id());saved.put("native_blz_grid",b.cur.clone());
                saved.put("native_blz_due",Actor.absoluteTime()+b.cooldown());
                boolean[] owners=new boolean[b.cur.length];for(int i=0;i<owners.length;i++)owners[i]=b.provenOwnerAt(i)==owner;
                saved.put("native_blz_owner",owners);room.write(saved);
            }
        }
        static void read(CoopGeneratedRun r,int seat,com.watabou.utils.Bundle saved)throws Exception{
            Blizzard b=cloud(r);Hero owner=r.party.heroes()[seat];int c=saved.getInt("native_blz_center");
            check(b!=null&&b.id()==saved.getInt("native_blz_id")&&java.util.Arrays.equals(b.cur,saved.getIntArray("native_blz_grid"))
                    &&Math.abs(Actor.absoluteTime()+b.cooldown()-saved.getFloat("native_blz_due"))<.001f
                    &&r.floor.heaps.get(c)==null,"actual nested native next-grid actor/clock/physical custody restored");
            boolean[] owners=saved.getBooleanArray("native_blz_owner");
            for(int i=0;i<b.cur.length;i++)check((b.provenOwnerAt(i)==owner)==owners[i],"actual exact native mixed source restored");
            consistent(b);tick(r,b);
            check(r.floor.heaps.get(c)==null,"actual next native tick resumes without replay or second physical brew");
        }
        static void control(CoopGeneratedRun r,int seat,String mode)throws Exception{
            int c=fixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Hero caster=mode.equals("world")||mode.equals("downed")?null:h;
            if(caster==null)CoopFirstShopSmoke.moveFixture(r,h,c+1);
            CoopFirstShopSmoke.moveFixture(r,p,c);
            if(mode.equals("downed")){p.HP=1;p.damage(1000,new RockfallTrap(),DamageTag.UNAVOIDABLE);
                check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual downed original actor");}
            if(mode.equals("friendly"))CoopWandAreaSmoke.allowFriendlyFire(r);
            int hp=p.HP,other=h.HP;
            initial(r,c,caster);tick(r,cloud(r));
            if(mode.equals("owned")||mode.equals("downed"))
                check(p.buff(Frost.class)==null&&p.buff(Chill.class)==null&&p.HP==hp,
                        "actual original default-off friendly or downed actor unaffected by delayed cold");
            else {
                check(p.buff(Frost.class)!=null||p.buff(Chill.class)!=null&&p.buff(Chill.class).cooldown()>=5.99f,
                        "actual native two cold applications reach valid peer");
                if(mode.equals("world"))check(h.buff(Frost.class)!=null||h.buff(Chill.class)!=null&&h.buff(Chill.class).cooldown()>=5.99f,
                        "actual environmental delayed cold affects both active seats with no owner");
            }
            check(p.HP==hp&&h.HP==other,"actual no invented native cold damage");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-blizzard-buffer-"),"0.3.2fix1",1006);
            if(phase.equals("read"))try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[3]))){
                com.watabou.utils.Bundle saved=room.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){CoopChainsSmoke.CoopHoneySmoke.connect(r);read(r,seat,saved);}
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("counter"))counter(r,seat);
                else if(mode.equals("purity"))purity(r,seat);
                else if(mode.equals("self")||mode.equals("mixed"))self(r,seat,mode.equals("mixed"),phase.equals("write")?args[3]:null);
                else control(r,seat,mode);
            }
            System.out.println("PASS actual native Blizzard buffer seat="+seat+" mode="+mode+" phase="+phase);
        }
    }
}
