package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman.SalesContract;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

/** Native actual Freeman starts, fixture-assisted original boss progression,
 * real shared mask/crown, original conversion, economy and persistent owner. */
public final class CoopFreemanContractSmoke {
    static int groundFor(CoopGeneratedRun r,Hero h,int cell){
        r.party.refreshVision();

        for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(r.party.slotOf(h)).visibleHeaps)if(v.cell==cell&&v.itemHandle>0)return v.itemHandle;
        throw new AssertionError("missing physical item at "+cell);
    }
    public static void mastery(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        // Choose the physical original Holy Tome while still in the real starter class.
        CoopTransitionSmoke.clearThreats(r);
        Item pack=h.belongings.getItem(SpecialPackage.class);
        check(pack!=null,"actual Freeman starter package");
        CoopEquipmentSmoke.act(r,h,Kind.PACKAGE_CHOOSE,handle(r,h,pack),6,true);
        Item tome=r.floor.heaps.get(h.pos).peek();
        check(tome instanceof HolyTome,"physical native starter tome");
        CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,groundFor(r,h,h.pos),0,true);
        CoopEquipmentSmoke.equip(r,h,tome,CoopEquipment.ARTIFACT);
        CoopConsumableSmoke.waitDue(r,h); // settle actual equipment recovery before stair fixture
        CoopTenguSmoke.MasterySmoke.prepareUnlocked(r);
        CoopEquipmentSmoke.act(r,p,Kind.CHOOSE_SUBCLASS,HeroSubClass.FREEMAN.ordinal()+1,0,false);
        long before=h.actionSpendCount();
        CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.FREEMAN.ordinal()+1,0,true);
        check(h.subClass==HeroSubClass.FREEMAN&&p.subClass==HeroSubClass.NONE&&h.actionSpendCount()>before,"personal native mask choice");
        Heap reward=r.floor.heaps.get(h.pos);
        check(reward!=null&&reward.items.stream().anyMatch(i->i instanceof ScrollOfMetamorphosis),"native one physical mastery scroll");
        check(((HolyTome)tome).coopCastAllowed(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight.INSTANCE),"package tome retains native spells after Freeman mastery");
        CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.FREEMAN.ordinal()+1,0,false);
    }
    public static long crownSeed(){return CoopDwarfKingRecoverySmoke.seed();}
    public static void crown(CoopGeneratedRun r,int seat){
        CoopDwarfKingRecoverySmoke.prepare(r,0);CoopDwarfKingRecoverySmoke.enter(r);
        DwarfKing b=CoopDwarfKingRecoverySmoke.boss(r);
        CoopDwarfKingRecoverySmoke.phase2(r,b,false);CoopDwarfKingRecoverySmoke.clearBoss(r,b);
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        int cell=CoopFirstShopSmoke.findDrop(r,KingsCrown.class);
        CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,false);
        CoopFirstShopSmoke.moveFixture(r,h,cell);
        CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,groundFor(r,h,cell),0,true);
        check(r.party.crownUnlocked(),"actual native D20 crown");
        CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
        check(h.armorAbility instanceof SalesContract&&h.belongings.armor instanceof FreemanArmor&&p.armorAbility==null,"native personal Sales Contract");
        CoopTransitionSmoke.clearThreats(r);
        h.lvl=30;h.HT=1000;h.HP=1000;
        for(int i=0;i<1;i++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.ELITE_RECRUIT.ordinal()+1,i,true);
        for(int i=0;i<2;i++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.PRIM_ACCU.ordinal()+1,i,true);
        for(int i=0;i<4;i++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.SOUL_CONTRACT.ordinal()+1,i,true);
        check(h.rawTalentPoints(Talent.SOUL_CONTRACT)==4&&p.rawTalentPoints(Talent.SOUL_CONTRACT)==0,"real legal personal tier4 rank");
        ((ClassArmor)h.belongings.armor).charge=100;
    }
    public static Rat target(CoopGeneratedRun r,Hero h){
        CoopConsumableSmoke.waitDue(r,h);
        Rat m=new Rat();
        int cell=CoopTransitionSmoke.adjacent(r.floor,h.pos);
        m.pos=cell;m.state=m.SLEEPING;m.HP=m.HT=80;
        r.floor.mobs.add(m);Actor.addDelayed(m,100);
        r.party.refreshVision();
        return m;
    }
    public static void checkOwner(CoopGeneratedRun r,Mob m,int seat){
        check(m.alignment==Char.Alignment.ALLY&&CoopParty.summonOwner(m)==r.party.heroes()[seat],"actual personal contract owner");
        CoopWorldJournal.Frame f=r.driver.journal().snapshot(seat);
        CoopWorldJournal.Entity row=f.entity(m.id());
        check(row!=null&&row.summonOwnerSlot==seat,"visible native summon owner projected");
        CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),seat);
    }
    static void recruit(CoopGeneratedRun r,int seat,Rat rat,boolean elite){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        ClassArmor a=(ClassArmor)h.belongings.armor;a.charge=100;
        Dungeon.gold=elite?1000:199;
        int g=Dungeon.gold;
        CoopConsumableSmoke.waitDue(r,h);
        float before=a.charge, cost=h.armorAbility.chargeUse(h);
        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,p.pos,0,false);
        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rat.pos,0,true);
        checkOwner(r,rat,seat);
        check(Math.abs(a.charge-before+cost)<.001f&&Dungeon.gold==g-(elite?200:0),"native charge and exact owner rank elite recruitment price");
        check(rat.buffs(ChampionEnemy.class).isEmpty()!=elite,"actual native elite condition");
        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rat.pos,0,false);
    }
    static void paidHit(CoopGeneratedRun r,int seat,Rat rat,Rat enemy,long seed,boolean expectLoss){
        int gold=Dungeon.gold,hp=enemy.HP;long collected=Statistics.goldCollected;
        long old=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
        // Use the real native random stream for an isolated damage/DR roll.
        // The normal Rat hit is not guaranteed to penetrate another Rat's armor.
        Random.pushGenerator(seed);
        try{
            Buff.affect(rat,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class);
            check(rat.attack(enemy),"actual contract native successful attack");
        }finally{Random.popGenerator();}
        int lost=hp-enemy.HP;
        check(expectLoss?lost>0:lost==0,"native damage/armor fixture branch");
        check(Dungeon.gold==gold+20&&Statistics.goldCollected==collected+20,"native income per successful hit, even if fully absorbed");
        check(r.party.combatStats().run(seat).dealt==old+lost
                &&r.party.combatStats().run(1-seat).dealt==peer,"actual owner damage only, including zero when absorbed");
    }
    static void exercise(CoopGeneratedRun r,int seat,String path,boolean forceHoly)throws Exception{
        Hero h=r.party.heroes()[seat];
        Rat rat=target(r,h);recruit(r,seat,rat,false);
        Rat enemy=target(r,h);
        CoopDM300Smoke.event(r,()->{
            paidHit(r,seat,rat,enemy,0L,true);
            paidHit(r,seat,rat,enemy,10L,false);
        });
        int hp=rat.HT,gold=Dungeon.gold;
        CoopDM300Smoke.event(r,()->rat.damage(10000,enemy));
        SalesContract.WorkerWraith worker=null;
        for(Mob m:r.floor.mobs)if(m instanceof SalesContract.WorkerWraith)worker=(SalesContract.WorkerWraith)m;
        check(!rat.isAlive()&&worker!=null&&worker.HT==hp&&Dungeon.gold==gold+100
                &&worker.buff(SalesContract.SaleSelf.class)!=null&&!worker.buffs(ChampionEnemy.class).isEmpty(),"native rank4 worker and one gold payout");
        checkOwner(r,worker,seat);
        // Deterministic Holy coverage: the worker was genuinely recruited/spawned by
        // native SalesContract. Add its original champion buff in the isolated
        // fixture if the random original roll did not produce that buff.
        if(forceHoly)Buff.affect(worker,ChampionEnemy.Holy.class);
        // Recruit another original native mob with enough shared gold for the elite.
        enemy.destroyWithoutRewards();
        Rat next=target(r,h);recruit(r,seat,next,true);
        Bundle root=r.checkpoint(),proof=new Bundle();
        proof.put("worker",worker.id());proof.put("contract",next.id());proof.put("gold",Dungeon.gold);proof.put("hp",worker.HT);proof.put("holy",worker.buff(ChampionEnemy.Holy.class)!=null);
        root.put("contractProof",proof);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
    }
    public static void main(String[] args)throws Exception{
        String mode=args[0];int seat=Integer.parseInt(args[1]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-freeman-contract-"),"0.3.2fix1",1006);
        if(mode.equals("read")||mode.equals("holy-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle root=store.read(),proof=root.getBundle("contractProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Mob worker=(Mob)Actor.findById(proof.getInt("worker")),contract=(Mob)Actor.findById(proof.getInt("contract"));
                    check(worker!=null&&worker.HT==proof.getInt("hp")&&contract!=null&&Dungeon.gold==proof.getInt("gold"),"fresh JVM original worker HP, gold and actors");
                    checkOwner(r,worker,seat);checkOwner(r,contract,seat);
                    int g=Dungeon.gold;
                    boolean holy=worker.buff(ChampionEnemy.Holy.class)!=null;
                    check(holy==proof.getBoolean("holy")&&(!mode.equals("holy-read")||holy),"original Holy status restored");
                    long workers=r.floor.mobs.stream().filter(m->m instanceof SalesContract.WorkerWraith).count();
                    CoopDM300Smoke.event(r,()->worker.damage(100000,contract));
                    if(holy){
                        // Native Holy champions restore 25% HP and gain five actual
                        // world turns of Invulnerability. Repeated calls at the same
                        // actor time cannot kill them; advance normal authority.
                        check(worker.isAlive()&&worker.HP==Math.max(1,worker.HT/4)
                                &&worker.buff(ChampionEnemy.Holy.class)==null&&worker.buff(Invulnerability.class)!=null
                                &&Dungeon.gold==g,"native Holy resurrection, not a death payout");
                        int hp=worker.HP;
                        CoopDM300Smoke.event(r,()->worker.damage(100000,contract));
                        check(worker.HP==hp&&Dungeon.gold==g,"native five-turn invulnerability");
                        for(int i=0;worker.buff(Invulnerability.class)!=null&&i<500;i++)CoopWandAreaSmoke.next(r);
                        check(worker.buff(Invulnerability.class)==null&&worker.isAlive(),"original actor-time expiration");
                        check(Dungeon.gold==g,"no payout during protection");
                        CoopDM300Smoke.event(r,()->worker.damage(100000,contract));
                    }
                    check(!worker.isAlive()&&Dungeon.gold==g
                            &&r.floor.mobs.stream().filter(m->m instanceof SalesContract.WorkerWraith).count()==workers-1,
                            "actual worker death cannot recursively spawn/generate death gold");
                }
            }
        }else{
            long seed=mode.equals("mastery")?CoopTenguSmoke.MasterySmoke.tenguSeed():CoopDwarfKingRecoverySmoke.seed();
            try(CoopGeneratedRun r=CoopGeneratedRun.start(seed,seat==0?HeroClass.FREEMAN:HeroClass.WARRIOR,
                    seat==1?HeroClass.FREEMAN:HeroClass.MAGE)){
                if(mode.equals("mastery"))mastery(r,seat);
                else{crown(r,seat);exercise(r,seat,args[2],mode.equals("holy-write"));}
            }
        }
        System.out.println("PASS actual native Freeman "+mode+" seat "+seat);
    }
}
