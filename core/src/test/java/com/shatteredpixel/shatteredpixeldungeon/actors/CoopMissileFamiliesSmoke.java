package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopMissileFamiliesSmoke {
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-missile-families-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.ROGUE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-w);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,2000,2000);
            MissileWeapon[] ranged={new ThrowingSpike(),new Shuriken(),new Kunai(),new ThrowingSpear(),
                    new Javelin(),new ThrowingClub(),new ThrowingHammer(),new Trident(),new FishingSpear()};
            for(MissileWeapon m:ranged){
                m.identify();m.quantity(3);check(m.collect(h.belongings.backpack),"collect real "+m.getClass().getSimpleName());
                long set=m.setID;
                CoopMissileSmoke.fire(r,h,m,c+w,true);
                check(CoopMissileSmoke.inventory(h,set)==2&&CoopMissileSmoke.onFloor(r,set)==1,"one landed unit");
                CoopMissileSmoke.fire(r,h,m,rat.pos,true);
                check(CoopMissileSmoke.inventory(h,set)==1&&CoopMissileSmoke.onFloor(r,set)==2,"one actual target projectile");
            }
            // Actual custom physical projectiles; guaranteed native hits via
            // this controlled rat's evasion stat, not a synthetic damage event.
            rat.defenseSkill=0;
            LuckyCoin coin=new LuckyCoin();coin.identify();coin.quantity(2);
            check(coin.collect(h.belongings.backpack),"physical lucky coin stack");
            long coinSet=coin.setID;
            CoopEquipmentSmoke.act(r,other,Kind.THROW_MISSILE,handle(r,h,coin),rat.pos,false);
            CoopMissileSmoke.fire(r,h,coin,other.pos,false);
            CoopMissileSmoke.fire(r,h,coin,rat.pos,true);
            check(h.buff(LuckyCoin.LuckyStrikeTracker.class)!=null
                    &&other.buff(LuckyCoin.LuckyStrikeTracker.class)==null,
                    "native lucky hit grants only shooter the guaranteed next hit");
            check(CoopMissileSmoke.inventory(h,coinSet)==1&&CoopMissileSmoke.onFloor(r,coinSet)==1,
                    "nonsticky coin conserves physical set");
            // A subsequent actual attack spends that owner's lucky hit.
            SlimeBall slime=new SlimeBall();slime.identify();slime.quantity(2);
            check(slime.collect(h.belongings.backpack),"physical slime balls");
            long slimeSet=slime.setID;
            float normal=rat.speed();
            CoopMissileSmoke.fire(r,h,slime,rat.pos,true);
            check(h.buff(LuckyCoin.LuckyStrikeTracker.class)==null
                    &&rat.buff(SlimeBall.SlimeOoze.class)!=null&&Math.abs(rat.speed()-normal*.5f)<.0001f,
                    "native lucky charge consumed; target gains native half-speed ooze");
            check(h.buff(SlimeBall.SlimeOoze.class)==null&&other.buff(SlimeBall.SlimeOoze.class)==null,
                    "ooze not applied to either hero");
            check(CoopMissileSmoke.inventory(h,slimeSet)==1&&CoopMissileSmoke.onFloor(r,slimeSet)==1,
                    "physical slime ammo conserved");
            DamageGear gear=new DamageGear();gear.identify();gear.quantity(2);
            check(gear.collect(h.belongings.backpack),"physical gear");
            long gearSet=gear.setID;
            int hp=rat.HP;
            CoopMissileSmoke.fire(r,h,gear,rat.pos,true);
            check(rat.HP<hp&&CoopMissileSmoke.inventory(h,gearSet)==1&&CoopMissileSmoke.onFloor(r,gearSet)==1,
                    "native damaging gear hit and physical nonsticky recovery");
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero==r.party.heroes()[0],"no hero pointer swap");
            System.out.println("PASS native lucky coin, slime ooze and gear projectile owner effects slot="+slot);

            // A genuine scheduled move precedes the Shuriken. In combat it is instant:
            // no virtual turn advances and a second ordinary action is still due to that player.
            Shuriken stars=new Shuriken();stars.quantity(3);stars.identify();check(stars.collect(h.belongings.backpack),"instant fixture");
            CoopEquipmentSmoke.act(r,h,Kind.CELL,c-1,0,true);
            CoopFirstShopSmoke.untilDue(r,h);
            check(h.justMoved,"native previous movement");
            float due=Actor.absoluteTime()+h.cooldown();
            CoopMissileSmoke.fire(r,h,stars,rat.pos,true);
            check(r.driver.recovery(slot)==null&&Math.abs(Actor.absoluteTime()+h.cooldown()-due)<.0001f,"native zero action debt");
            // Exact partial transfer is not a throw: no linked parent, no quantity inflation.
            CoopTransitionSmoke.clearThreats(r);
            CoopEquipmentSmoke.act(r,h,Kind.DROP_ITEM,handle(r,h,stars),1,true);
            int cell=h.pos;
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.heaps.get(cell);
            check(heap!=null&&heap.peek() instanceof Shuriken&&((Shuriken)heap.peek()).parent==null,"partial transfer is detached custody");
            CoopMissileSmoke.pick(r,other,cell);
            check(CoopMissileSmoke.inventory(other,stars.setID)==1&&CoopMissileSmoke.inventory(h,stars.setID)==1,"remaining and transferred shuriken units");
            System.out.println("PASS twelve native missile families slot="+slot+" plus zero-time shuriken and partial transfer");
        }
    }
}
