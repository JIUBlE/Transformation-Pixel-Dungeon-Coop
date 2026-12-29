package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

/** Separate fresh JVM writer/reader; never load a second room into an initialized registry. */
public final class CoopRoomPersistenceSmoke {
    public static void main(String[] args)throws Exception{
        Path file=Paths.get(args[1]).toAbsolutePath();
        String scenario=args.length>2?args[2]:"ordinary";
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-persist-"),"0.3.2fix1",1006);
        if("write".equals(args[0])){
            try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                Hero[] h=run.party.heroes();
                Dungeon.gold=733;h[0].HP=15;h[1].HP=13;
                h[1].quickSlots().setSlot(4,h[1].belongings.getItem(Food.class));
                require(run.party.ledger().registerBoss(5,0,98765),"boss receipt");
                run.party.ledger().collect(2);
                // A real native wait/movement tick, not synthetic clock assignment.
                for(int i=0;i<20;i++){
                    Actor due=run.driver.due();
                    if(due instanceof Hero){
                        int s=run.party.slotOf((Hero)due);
                        require(run.party.inputs().submit(s,run.party.inputs().lastSequence(s)+1,run.party.inputs().epoch(),Kind.WAIT,-1),"wait");
                    }
                    require(run.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"advance");
                    if(Actor.absoluteTime()>0&&run.party.inputs().lastSequence(0)>=0&&run.party.inputs().lastSequence(1)>=0)break;
                }
                Rat wandTarget=null;
                if("corrosion".equals(scenario)){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    CoopTransitionSmoke.clearThreats(run);
                    Wand wand=CoopWandAreaSmoke.collect(h[1],new WandOfCorrosion(),2);
                    int dst=CoopWandSmoke.target(run,h[1],wand);
                    wandTarget=CoopWandAreaSmoke.rat(run,dst,500,500);
                    CoopWandAreaSmoke.zap(run,h[1],wand,dst,true);
                    require(Blob.volumeAt(dst,CorrosiveGas.class)>0&&wandTarget.HP==500,"persist before any delayed damage");
                }
                if("fireblast".equals(scenario)){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    CoopTransitionSmoke.clearThreats(run);
                    wandTarget=CoopWandAreaSmoke.fireblast(run,h[1],h[0],true);
                }
                if("cursedfire".equals(scenario)){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    CoopTransitionSmoke.clearThreats(run);
                    wandTarget=CoopWandAreaSmoke.cursedfire(run,h[1],h[0],true);
                }
                if("blastwave".equals(scenario)){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    CoopTransitionSmoke.clearThreats(run);
                    wandTarget=CoopWandAreaSmoke.blastwave(run,h[1],h[0],true);
                }
                WandOfRegrowth.Lotus lotus=null;
                if("regrowth".equals(scenario)){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    CoopTransitionSmoke.clearThreats(run);
                    lotus=CoopWandAreaSmoke.regrowth(run,h[1],h[0]);
                    // Store a pending pressure on a real native plant at a separate safe cell.
                    int c=CoopWandAreaSmoke.blastCenter(run);
                    CoopFirstShopSmoke.moveFixture(run,h[0],c-1);
                    run.floor.plant(new Swiftthistle.Seed(),c);
                    CoopFirstShopSmoke.act(run,h[0],Kind.CELL,c);
                    require(h[0].buff(Swiftthistle.TimeBubble.class)!=null,"native time bubble before checkpoint");
                    run.floor.plant(new Earthroot.Seed(),c+1);
                    CoopFirstShopSmoke.act(run,h[0],Kind.CELL,c+1);
                    require(run.floor.plants.get(c+1) instanceof Earthroot,"delayed native plant before save");
                }
                boolean summons="warding".equals(scenario)||"earth".equals(scenario);
                if(summons){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    CoopTransitionSmoke.clearThreats(run);
                    if("warding".equals(scenario))CoopWandAreaSmoke.warding(run,h[0],h[1]);
                    else CoopWandAreaSmoke.livingEarth(run,h[0],h[1]);
                }
                if("wand".equals(scenario)){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    CoopTransitionSmoke.clearThreats(run);
                    MagesStaff staff=(MagesStaff)h[1].belongings.weapon;
                    Wand wand=staff.wand();
                    int target=CoopWandSmoke.target(run,h[1],wand);
                    wandTarget=new Rat();wandTarget.pos=target;wandTarget.HT=wandTarget.HP=500;wandTarget.state=wandTarget.PASSIVE;
                    run.floor.mobs.add(wandTarget);Actor.add(wandTarget);run.party.refreshVision();
                    int handle=CoopItemTransferSmoke.handle(run,h[1],staff);
                    CoopEquipmentSmoke.act(run,h[1],Kind.ZAP_WAND,handle,target,true);
                    require(wandTarget.HP<500&&run.driver.recovery(1)!=null,"real cast and recovery before checkpoint");
                }
                if("ring".equals(scenario)){
                    RingOfHaste ring=new RingOfHaste();ring.level(12);require(ring.collect(h[1].belongings.backpack),"ring fixture");
                    CoopEquipmentSmoke.equip(run,h[1],ring,CoopEquipment.RING);
                    require(run.driver.recovery(1)!=null,"in-progress equipment recovery");
                }
                if("rescue".equals(scenario)){
                    PotionOfHealing potion=new PotionOfHealing();require(potion.collect(h[1].belongings.backpack),"rescue potion fixture");
                    run.party.defeat(h[0]);run.party.refreshVision();
                    for(int i=0;run.driver.due()!=h[1]&&i<100;i++)require(run.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"until rescuer due");
                    require(run.driver.due()==h[1],"rescuer due");
                    require(run.party.inputs().submit(1,run.party.inputs().lastSequence(1)+1,run.party.inputs().epoch(),Kind.RESCUE,h[0].id()),"rescue submit");
                    require(run.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&run.party.rescue()!=null,"rescue started");
                }
                if("shop".equals(scenario)){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    // Real seeded 1..6 transfer; placement and boss damage are fixtures.
                    for(int depth=1;depth<5;depth++){CoopTransitionSmoke.clearThreats(run);CoopFirstShopSmoke.descend(run);}
                    Mob boss=null;for(Mob m:run.floor.mobs)if(m instanceof Goo||m instanceof WarriorBoss)boss=m;
                    require(boss!=null,"native boss");
                    CoopFirstShopSmoke.moveFixture(run,h[0],CoopTransitionSmoke.adjacent(run.floor,boss.pos));
                    CoopFirstShopSmoke.damageBoss(run,boss,h[0],1);CoopFirstShopSmoke.damageBoss(run,boss,h[0],10000);
                    CoopFirstShopSmoke.moveFixture(run,h[0],CoopFirstShopSmoke.findDrop(run,SoulEmberSeal.class));
                    CoopFirstShopSmoke.act(run,h[0],Kind.PICKUP_ASH,-1);
                    CoopFirstShopSmoke.moveFixture(run,h[0],CoopFirstShopSmoke.findDrop(run,WornKey.class));
                    CoopFirstShopSmoke.act(run,h[0],Kind.PICKUP_KEY,-1);
                    int lock=-1;for(int c=0;c<run.floor.length();c++)if(run.floor.map[c]==Terrain.LOCKED_EXIT){lock=c;break;}
                    require(lock>=0,"native locked exit");
                    CoopFirstShopSmoke.moveFixture(run,h[0],CoopTransitionSmoke.adjacent(run.floor,lock));CoopFirstShopSmoke.act(run,h[0],Kind.UNLOCK,lock);
                    CoopTransitionSmoke.clearThreats(run);CoopFirstShopSmoke.descend(run);
                    require(Dungeon.depth==6,"actual merchant floor");
                    CoopTransitionSmoke.clearThreats(run);Shopkeeper shop=null;for(Mob m:run.floor.mobs)if(m instanceof Shopkeeper){shop=(Shopkeeper)m;break;}
                    require(shop!=null,"native merchant");
                    for(Hero hero:h)CoopFirstShopSmoke.moveFixture(run,hero,CoopTransitionSmoke.adjacent(run.floor,shop.pos));
                    Dungeon.gold=3000;
                    List<CoopShopBook.OfferView> personal=CoopFirstShopSmoke.offers(run,0,CoopShopBook.Category.PERSONAL_BAG);
                    require(personal.size()==1,"initial personal offer");
                    CoopFirstShopSmoke.act(run,h[0],Kind.BUY_OFFER,personal.get(0).id);
                    List<CoopShopBook.OfferView> essential=CoopFirstShopSmoke.offers(run,1,CoopShopBook.Category.SHARED_ESSENTIAL);
                    require(essential.size()==4,"initial shared essentials");CoopFirstShopSmoke.act(run,h[1],Kind.BUY_OFFER,essential.get(0).id);
                    Shortsword sale=new Shortsword();require(sale.collect(h[0].belongings.backpack),"sell fixture");
                    CoopShopBook.SaleView quote=CoopFirstShopSmoke.sale(run,0,sale,1);require(quote!=null,"sale quote");
                    CoopFirstShopSmoke.act(run,h[0],Kind.SELL_OFFER,quote.id);
                    require(CoopFirstShopSmoke.offers(run,0,CoopShopBook.Category.SHARED_BUYBACK).size()==1,"native buyback created");
                }
                Bundle root=run.checkpoint(),verify=new Bundle();
                verify.put("ids",new int[]{h[0].id(),h[1].id()});verify.put("cells",new int[]{h[0].pos,h[1].pos});
                verify.put("hp",new int[]{h[0].HP,h[1].HP});verify.put("map",run.floor.map);
                verify.put("gold",Dungeon.gold);verify.put("seals",run.party.ledger().seals());
                if("shop".equals(scenario))for(int i=0;i<2;i++){
                    Set<Integer> ids=new TreeSet<>();for(CoopShopBook.OfferView offer:run.driver.journal().snapshot(i).shopOffers)ids.add(offer.id);
                    verify.put("offers_"+i,ids.stream().mapToInt(Integer::intValue).toArray());
                }
                verify.put("time",Actor.absoluteTime());verify.put("seq",new long[]{run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1)});
                verify.put("due",run.driver.due().id());verify.put("revision",run.driver.journal().nextRevision());
                verify.put("random_next",Random.Long());verify.put("scenario",scenario);
                if(wandTarget!=null){
                    Wand wand="corrosion".equals(scenario)?h[1].belongings.getItem(WandOfCorrosion.class):
                            "fireblast".equals(scenario)?h[1].belongings.getItem(WandOfFireblast.class):
                            "cursedfire".equals(scenario)?h[1].belongings.getItem(WandOfCursedFlame.class):
                            "blastwave".equals(scenario)?h[1].belongings.getItem(WandOfBlastWave.class):((MagesStaff)h[1].belongings.weapon).wand();
                    if("fireblast".equals(scenario)){
                        Fire fire=(Fire)run.floor.blobs.get(Fire.class);
                        require(fire.provenOwnerAt(wandTarget.pos)==h[1]&&wandTarget.buff(Burning.class).responsibleChar(wandTarget)==h[1],"pre-restart fire owners");
                        verify.put("fire_id",fire.id());verify.put("fire_volume",Blob.volumeAt(wandTarget.pos,Fire.class));
                        verify.put("burn_id",wandTarget.buff(Burning.class).id());
                        verify.put("burn_cooldown",wandTarget.buff(Burning.class).cooldown());
                    }
                    if("cursedfire".equals(scenario)){
                        CursedFlame fire=(CursedFlame)run.floor.blobs.get(CursedFlame.class);
                        CursedBurning burn=wandTarget.buff(CursedBurning.class);
                        require(fire.provenOwnerAt(wandTarget.pos)==h[1]&&burn.responsibleChar(wandTarget)==h[1],"pre-restart cursed fire owners");
                        verify.put("fire_id",fire.id());verify.put("fire_volume",Blob.volumeAt(wandTarget.pos,CursedFlame.class));
                        verify.put("burn_id",burn.id());verify.put("burn_cooldown",burn.cooldown());
                        verify.put("burn_remaining",burn.remaining());verify.put("burn_hits",burn.nextTurnDamage().length);
                    }
                    if("blastwave".equals(scenario)){
                        Char side=Actor.findChar(wandTarget.pos-3+2*run.floor.width());
                        require(side!=null&&side.buff(Paralysis.class)!=null&&wandTarget.buff(Paralysis.class)!=null,"settled two native impacts");
                        verify.put("side_id",side.id());verify.put("side_pos",side.pos);verify.put("side_hp",side.HP);
                        verify.put("side_para",side.buff(Paralysis.class).id());
                        verify.put("side_para_time",side.buff(Paralysis.class).cooldown());
                        verify.put("blast_pos",wandTarget.pos);verify.put("blast_para",wandTarget.buff(Paralysis.class).id());
                        verify.put("blast_para_time",wandTarget.buff(Paralysis.class).cooldown());
                    }
                    if("corrosion".equals(scenario)){
                        verify.put("gas_volume",Blob.volumeAt(wandTarget.pos,CorrosiveGas.class));
                        verify.put("gas_id",run.floor.blobs.get(CorrosiveGas.class).id());
                    }
                    verify.put("wand_charges",wand.curCharges);verify.put("wand_target_id",wandTarget.id());
                    verify.put("wand_target_hp",wandTarget.HP);verify.put("wand_dealt",run.party.combatStats().run(1).dealt);
                    verify.put("wand_recovery",run.driver.journal().snapshot(1).player(1).recoveryEnd);
                }
                if(lotus!=null){
                    Wand wand=h[1].belongings.getItem(WandOfRegrowth.class);
                    verify.put("lotus",new int[]{lotus.id(),lotus.pos,lotus.HP,lotus.HT});
                    verify.put("lotus_time",lotus.cooldown());
                    verify.put("regrowth_charge",wand.curCharges);
                    verify.put("regrowth_used",wand.snapshotEffectState().regenerationChargesUsed());
                    verify.put("plants",plantSignature(run));
                    Swiftthistle.TimeBubble bubble=h[0].buff(Swiftthistle.TimeBubble.class);
                    verify.put("bubble_id",bubble.id());
                    verify.put("bubble_time",bubble.remainingTurns());
                    verify.put("bubble_cell",h[0].pos);
                }
                if(summons)for(int i=0;i<2;i++){
                    Char summon="warding".equals(scenario)?CoopWandAreaSmoke.ward(run,h[i]):CoopWandAreaSmoke.guardian(run,h[i]);
                    require(summon!=null&&summon.isAlive(),"summon before checkpoint");
                    verify.put("summon_"+i,new int[]{summon.id(),summon.pos,summon.HP,summon.HT,
                            summon instanceof WandOfWarding.Ward?((WandOfWarding.Ward)summon).tier:0,
                            summon instanceof WandOfWarding.Ward?((WandOfWarding.Ward)summon).totalZaps:0});
                    verify.put("summon_time_"+i,summon.cooldown());
                    verify.put("summon_dealt_"+i,run.party.combatStats().run(i).dealt);
                }
                if(run.party.rescue()!=null){verify.put("rescue_id",run.party.rescue().actionId);verify.put("rescue_finish",run.party.rescue().finish);}
                root.put("verify",verify);
                try(CoopRoomStore store=new CoopRoomStore(file)){
                    store.write(root);
                    boolean locked=false;
                    try(CoopRoomStore other=new CoopRoomStore(file)){}catch(java.io.IOException expected){locked=true;}
                    require(locked,"exclusive room ownership");
                }
                System.out.println("PASS checkpoint write time="+Actor.absoluteTime()+" due="+run.driver.due().id());
            }
        }else{
            Bundle root;
            try(CoopRoomStore store=new CoopRoomStore(file)){root=store.read();}
            Bundle v=root.getBundle("verify");
            try(CoopGeneratedRun run=CoopGeneratedRun.restore(root)){
                Hero[] h=run.party.heroes();
                require(Dungeon.hero==h[0]&&h[0].heroClass==HeroClass.WARRIOR&&h[1].heroClass==HeroClass.MAGE,"same role ownership");
                require(Arrays.equals(v.getIntArray("ids"),new int[]{h[0].id(),h[1].id()}),"hero ids");
                require(Arrays.equals(v.getIntArray("cells"),new int[]{h[0].pos,h[1].pos}),"hero cells");
                require(Arrays.equals(v.getIntArray("hp"),new int[]{h[0].HP,h[1].HP}),"HP");
                require(Arrays.equals(v.getIntArray("map"),run.floor.map),"map");
                require(Dungeon.gold==v.getInt("gold")&&run.party.ledger().seals()==v.getInt("seals")&&!run.party.ledger().registerBoss(5,0,98765),"shared wallet and no duplicate boss reward");
                require(Actor.absoluteTime()==v.getFloat("time")&&run.driver.due().id()==v.getInt("due"),"exact virtual clock and due actor");
                require(run.driver.journal().nextRevision()==v.getLong("revision"),"revision");
                require(h[1].quickSlots().getItem(4)==h[1].belongings.getItem(Food.class)&&h[0].quickSlots()!=h[1].quickSlots(),"private quickslot");
                require(run.party.inputs().paused(),"fresh credentials required after restart");
                require(Random.Long()==v.getLong("random_next"),"exact native base RNG stream");
                if("shop".equals(v.getString("scenario"))){
                    for(int i=0;i<2;i++){
                        Set<Integer> ids=new TreeSet<>();for(CoopShopBook.OfferView offer:run.driver.journal().snapshot(i).shopOffers)ids.add(offer.id);
                        require(Arrays.equals(v.getIntArray("offers_"+i),ids.stream().mapToInt(Integer::intValue).toArray()),"same private and shared shop offers");
                    }
                    require(CoopFirstShopSmoke.offers(run,0,CoopShopBook.Category.PERSONAL_BAG).isEmpty()
                            &&CoopFirstShopSmoke.offers(run,1,CoopShopBook.Category.PERSONAL_BAG).size()==1,"no personal bag restock");
                    require(CoopFirstShopSmoke.offers(run,0,CoopShopBook.Category.SHARED_ESSENTIAL).size()==3
                            &&CoopFirstShopSmoke.offers(run,1,CoopShopBook.Category.SHARED_BUYBACK).size()==1,"no free essentials or lost buyback");
                }
                if("warding".equals(v.getString("scenario"))||"earth".equals(v.getString("scenario")))for(int i=0;i<2;i++){
                    int[] saved=v.getIntArray("summon_"+i);
                    Char summon=Actor.findCharById(saved[0]);
                    require(summon instanceof CoopParty.OwnedSummon
                            &&((CoopParty.OwnedSummon)summon).summonOwner()==h[i]
                            &&summon.pos==saved[1]&&summon.HP==saved[2]&&summon.HT==saved[3]
                            &&summon.cooldown()==v.getFloat("summon_time_"+i),"restored actual independent summon actor identity, HP and clock");
                    require(run.party.combatStats().run(i).dealt==v.getLong("summon_dealt_"+i),"summon damage not duplicated");
                    if(summon instanceof WandOfWarding.Ward){
                        WandOfWarding.Ward ward=(WandOfWarding.Ward)summon;
                        require(ward.tier==saved[4]&&ward.totalZaps==saved[5],"restored ward tier and finite attack lifespan");
                    }
                }
                if("regrowth".equals(v.getString("scenario"))){
                    int[] saved=v.getIntArray("lotus");
                    Char lotus=Actor.findCharById(saved[0]);
                    Wand wand=h[1].belongings.getItem(WandOfRegrowth.class);
                    require(lotus instanceof WandOfRegrowth.Lotus&&((WandOfRegrowth.Lotus)lotus).summonOwner()==h[1]
                            &&lotus.pos==saved[1]&&lotus.HP==saved[2]&&lotus.HT==saved[3]&&lotus.cooldown()==v.getFloat("lotus_time"),"native lotus identity, owner and clock");
                    require(wand!=null&&wand.curCharges==v.getInt("regrowth_charge")
                            &&wand.snapshotEffectState().regenerationChargesUsed()==v.getInt("regrowth_used"),"physical regrowth charge and degradation");
                    require(Arrays.equals(plantSignature(run),v.getStringArray("plants")),"plants survive original level bundle exactly");
                    Swiftthistle.TimeBubble bubble=h[0].buff(Swiftthistle.TimeBubble.class);
                    require(bubble!=null&&bubble.id()==v.getInt("bubble_id")&&bubble.remainingTurns()==v.getFloat("bubble_time"),"same personal bubble and clock");
                }
                if("corrosion".equals(v.getString("scenario"))){
                    Wand wand=h[1].belongings.getItem(WandOfCorrosion.class);
                    Char target=Actor.findCharById(v.getInt("wand_target_id"));
                    Blob gas=run.floor.blobs.get(CorrosiveGas.class);
                    require(wand!=null&&wand.curCharges==v.getInt("wand_charges")&&CoopItemTransferSmoke.charges(h[1],wand),"restored physical corrosion wand and charge");
                    require(target!=null&&target.HP==v.getInt("wand_target_hp")&&gas!=null
                            &&gas.id()==v.getInt("gas_id")&&Blob.volumeAt(target.pos,CorrosiveGas.class)==v.getInt("gas_volume"),"exact gas actor and target before delayed damage");
                    require(run.driver.recovery(1)!=null&&run.driver.recovery(1).kind==Kind.ZAP_WAND,"restored corrosion cast debt");
                }
                if("fireblast".equals(v.getString("scenario"))){
                    Wand wand=h[1].belongings.getItem(WandOfFireblast.class);
                    Char target=Actor.findCharById(v.getInt("wand_target_id"));
                    Fire fire=(Fire)run.floor.blobs.get(Fire.class);
                    require(wand!=null&&wand.curCharges==v.getInt("wand_charges")&&CoopItemTransferSmoke.charges(h[1],wand),"restored physical fire wand");
                    require(target!=null&&target.HP==v.getInt("wand_target_hp")&&fire!=null
                            &&fire.id()==v.getInt("fire_id")&&Blob.volumeAt(target.pos,Fire.class)==v.getInt("fire_volume")
                            &&fire.provenOwnerAt(target.pos)==h[1],"restored exact original fire actor, tile volume and proven owner");
                    Burning burning=target.buff(Burning.class);
                    require(burning!=null&&burning.id()==v.getInt("burn_id")&&burning.cooldown()==v.getFloat("burn_cooldown")
                            &&burning.responsibleChar(target)==h[1],"restored native burning tick and original caster");
                    require(run.driver.recovery(1)!=null&&run.driver.recovery(1).kind==Kind.ZAP_WAND
                            &&run.party.combatStats().run(1).dealt==v.getLong("wand_dealt"),"restored cast debt and credited damage");
                }
                if("cursedfire".equals(v.getString("scenario"))){
                    Wand wand=h[1].belongings.getItem(WandOfCursedFlame.class);
                    Char target=Actor.findCharById(v.getInt("wand_target_id"));
                    CursedFlame fire=(CursedFlame)run.floor.blobs.get(CursedFlame.class);
                    require(wand!=null&&wand.curCharges==v.getInt("wand_charges")&&CoopItemTransferSmoke.charges(h[1],wand),"restored physical cursed wand");
                    require(target!=null&&target.HP==v.getInt("wand_target_hp")&&fire!=null
                            &&fire.id()==v.getInt("fire_id")&&Blob.volumeAt(target.pos,CursedFlame.class)==v.getInt("fire_volume")
                            &&fire.provenOwnerAt(target.pos)==h[1],"exact cursed fire actor, tile volume and owner");
                    CursedBurning burn=target.buff(CursedBurning.class);
                    require(burn!=null&&burn.id()==v.getInt("burn_id")&&burn.cooldown()==v.getFloat("burn_cooldown")
                            &&burn.remaining()==v.getFloat("burn_remaining")&&burn.nextTurnDamage().length==v.getInt("burn_hits")
                            &&burn.responsibleChar(target)==h[1]&&run.party.combatStats().run(1).dealt==v.getLong("wand_dealt"),
                            "exact alternating burn tick, owner and credited damage");
                }
                if("blastwave".equals(v.getString("scenario"))){
                    Wand wand=h[1].belongings.getItem(WandOfBlastWave.class);
                    Char target=Actor.findCharById(v.getInt("wand_target_id")),side=Actor.findCharById(v.getInt("side_id"));
                    require(wand!=null&&wand.curCharges==v.getInt("wand_charges")&&CoopItemTransferSmoke.charges(h[1],wand),"restored physical blast wand");
                    require(target!=null&&target.HP==v.getInt("wand_target_hp")&&target.pos==v.getInt("blast_pos")
                            &&side!=null&&side.HP==v.getInt("side_hp")&&side.pos==v.getInt("side_pos"),"both positions and damage settled once");
                    require(target.buff(Paralysis.class)!=null&&target.buff(Paralysis.class).id()==v.getInt("blast_para")
                            &&target.buff(Paralysis.class).cooldown()==v.getFloat("blast_para_time")
                            &&side.buff(Paralysis.class)!=null&&side.buff(Paralysis.class).id()==v.getInt("side_para")
                            &&side.buff(Paralysis.class).cooldown()==v.getFloat("side_para_time"),"both native paralysis actors and debt");
                    require(run.driver.recovery(1)!=null&&run.driver.recovery(1).kind==Kind.ZAP_WAND
                            &&run.party.combatStats().run(1).dealt==v.getLong("wand_dealt")
                            &&run.driver.journal().snapshot(1).event.displacements().length==0,"cast recovery and no replayed motion receipt");
                }
                if("wand".equals(v.getString("scenario"))){
                    Wand wand=((MagesStaff)h[1].belongings.weapon).wand();
                    Char target=Actor.findCharById(v.getInt("wand_target_id"));
                    require(wand.curCharges==v.getInt("wand_charges")&&CoopItemTransferSmoke.charges(h[1],wand)
                            &&!CoopItemTransferSmoke.charges(h[0],wand),"restored staff charge and original owner's charger");
                    require(target!=null&&target.HP==v.getInt("wand_target_hp")&&run.party.combatStats().run(1).dealt==v.getLong("wand_dealt"),"no replayed damage or duplicate credited stats");
                    require(run.driver.recovery(1)!=null&&run.driver.recovery(1).kind==Kind.ZAP_WAND
                            &&run.driver.journal().snapshot(1).player(1).recoveryEnd==v.getFloat("wand_recovery"),"same spell recovery deadline");
                }
                if("ring".equals(v.getString("scenario"))){
                    require(h[1].belongings.ring instanceof RingOfHaste&&RingOfHaste.speedMultiplier(h[1])>3,
                            "restored native high-level haste");
                    require(run.driver.recovery(1)!=null&&run.driver.recovery(1).kind==Kind.EQUIP_ITEM,"equipment recovery restored");
                }
                if("rescue".equals(v.getString("scenario"))){
                    require(run.party.life(0)==CoopParty.Life.DOWNED&&run.party.rescue()!=null
                            &&run.party.rescue().actionId==v.getLong("rescue_id")
                            &&run.party.rescue().finish==v.getFloat("rescue_finish"),"rescue receipt and deadline");
                }
                for(int slot=0;slot<2;slot++){
                    require(run.party.inputs().lastSequence(slot)==v.getLongArray("seq")[slot],"monotonic sequence");
                    run.party.inputs().setConnected(slot,true);
                }
                if("regrowth".equals(v.getString("scenario"))){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    int cell=v.getInt("bubble_cell");
                    require(run.floor.plants.get(cell) instanceof Earthroot,"pending press remains untriggered");
                    for(int i=0;i<100&&h[0].buff(Swiftthistle.TimeBubble.class)!=null;i++)CoopWandAreaSmoke.next(run);
                    require(run.floor.plants.get(cell)==null&&h[0].buff(Earthroot.Armor.class)!=null
                            &&h[1].buff(Earthroot.Armor.class)==null,"actual deferred press resolves once after restart");
                    System.out.println("PASS restored owned lotus, physical growth charge, plants and personal deferred pressure");return;
                }
                if("corrosion".equals(v.getString("scenario"))){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    Char target=Actor.findCharById(v.getInt("wand_target_id"));
                    int hp=target.HP;long before=run.party.combatStats().run(1).dealt,other=run.party.combatStats().run(0).dealt;
                    for(int i=0;i<1000&&target.HP==hp;i++)CoopWandAreaSmoke.next(run);
                    require(target.HP<hp&&run.party.combatStats().run(1).dealt-before==hp-target.HP
                            &&run.party.combatStats().run(0).dealt==other,"post-restart delayed damage uses original caster provenance");
                    System.out.println("PASS restored native gas and original caster delayed damage");return;
                }
                if("fireblast".equals(v.getString("scenario"))){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    Char target=Actor.findCharById(v.getInt("wand_target_id"));
                    int hp=target.HP;long before=run.party.combatStats().run(1).dealt,other=run.party.combatStats().run(0).dealt;
                    for(int i=0;i<1000&&target.HP==hp;i++)CoopWandAreaSmoke.next(run);
                    require(target.HP<hp&&run.party.combatStats().run(1).dealt-before==hp-target.HP
                            &&run.party.combatStats().run(0).dealt==other,"restored fire damage proceeds once and correct attribution");
                    System.out.println("PASS restored fire, burning and original caster delayed damage");return;
                }
                if("cursedfire".equals(v.getString("scenario"))){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    Char target=Actor.findCharById(v.getInt("wand_target_id"));
                    int hp=target.HP;long before=run.party.combatStats().run(1).dealt,other=run.party.combatStats().run(0).dealt;
                    require(run.party.friendlyFire()&&h[0].buff(CursedBurning.class)!=null
                            &&h[0].buff(CursedBurning.class).responsibleChar(h[0])==h[1],"restore consensual curse and actual player source");
                    CoopWandAreaSmoke.disableFriendlyFire(run,h[0]);
                    int peerHP=h[0].HP;
                    for(int i=0;i<1000&&target.HP==hp;i++)CoopWandAreaSmoke.next(run);
                    require(target.HP<hp&&run.party.combatStats().run(1).dealt-before==hp-target.HP
                            &&run.party.combatStats().run(0).dealt==other,"resumed cursed damage once with correct owner");
                    for(int i=0;i<1000&&h[0].buff(CursedBurning.class)!=null;i++)CoopWandAreaSmoke.next(run);
                    require(h[0].HP==peerHP&&h[0].buff(CursedBurning.class)==null,"restored consent revocable before next personal curse damage");
                    System.out.println("PASS restored native cursed fire, alternating burn and original caster");return;
                }
                if("blastwave".equals(v.getString("scenario"))){
                    CoopTransitionSmoke.seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    Char target=Actor.findCharById(v.getInt("wand_target_id")),side=Actor.findCharById(v.getInt("side_id"));
                    long dealt=run.party.combatStats().run(1).dealt;
                    for(int i=0;i<100&&run.driver.recovery(1)!=null;i++)CoopWandAreaSmoke.next(run);
                    require(run.driver.recovery(1)==null&&target.HP==v.getInt("wand_target_hp")&&side.HP==v.getInt("side_hp")
                            &&run.party.combatStats().run(1).dealt==dealt,"resume native cast debt without duplicate impact");
                    System.out.println("PASS restored two blast positions, paralysis actors, cast debt and exact output");return;
                }
                if("rescue".equals(v.getString("scenario"))){
                    for(int i=0;run.party.rescue()!=null&&i<100;i++){
                        require(run.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"continue rescue timer");
                    }
                    require(run.party.life(0)==CoopParty.Life.ACTIVE&&h[0].HP>0&&h[1].belongings.getItem(PotionOfHealing.class)==null,"one rescue and potion consumed");
                    System.out.println("PASS resumed timed rescue exactly once");return;
                }
                Actor due=run.driver.due();
                if(due instanceof Hero){
                    int s=run.party.slotOf((Hero)due);
                    require(run.party.inputs().submit(s,run.party.inputs().lastSequence(s)+1,run.party.inputs().epoch(),Kind.WAIT,-1),"new post-restart action");
                }
                require(run.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"resume actual scheduler");
                System.out.println("PASS restored two native heroes, map, wallet, ledger, private quickslots, exact scheduler, sequence and continued play");
            }
        }
    }
    private static String[] plantSignature(CoopGeneratedRun run){
        java.util.ArrayList<String> plants=new java.util.ArrayList<>();
        for(Plant p:run.floor.plants.valueList())plants.add(p.pos+":"+p.getClass().getName()+":"+p.image);
        java.util.Collections.sort(plants);return plants.toArray(new String[0]);
    }
    private static void require(boolean ok,String label){if(!ok)throw new AssertionError(label);}
}
