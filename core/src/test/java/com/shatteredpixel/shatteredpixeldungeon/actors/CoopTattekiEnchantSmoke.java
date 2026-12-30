package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke.gun;

/** Native Tatteki inscription, exact owned physical stone and reviewed procs.
 * Ninja production admission remains deliberately closed. */
public final class CoopTattekiEnchantSmoke {
    public static int fixture(CoopGeneratedRun r,int seat){
        int cell=CoopRogueSmoke.CoopNinjaSmoke.prepareTatteki(r,seat,false);
        for(int n=0;n<2;n++){
            Hero h=r.party.heroes()[n];h.HP=h.HT;
            StoneOfEnchantment stone=new StoneOfEnchantment();stone.quantity(2);
            r.floor.drop(stone,h.pos);r.party.refreshVision();
            int ground=-1;
            for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(n).visibleHeaps)
                if(v.cell==h.pos)ground=v.itemHandle;
            check(ground>0,"physical native enchantment stone fixture");
            act(r,h,Kind.PICKUP_ITEM,ground,0,true);
            check(h.belongings.getItem(StoneOfEnchantment.class).quantity()==2,"real pickup consumes heap");
        }
        Hero h=r.party.heroes()[seat];
        // Real native ring and native bonus formula guarantee procs rather
        // than retry shots. Deliberately wounded owner exercises Vampiric.
        RingOfArcana ring=new RingOfArcana();ring.level(20);ring.identify();
        check(ring.collect(h.belongings.backpack),"physical ring");
        CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.RING);
        CoopConsumableSmoke.waitDue(r,h);
        h.HP=Math.max(2,h.HT/3); // Equip recomputes native maximum HP; wound after that.
        check(h.HP<h.HT,"native wound for Vampiric");
        check(RingOfArcana.enchantPowerMultiplier(h)>10f,"native deterministic positive enchantment multiplier");
        return cell;
    }
    static void assertEffect(Hero h,Char enemy,Weapon.Enchantment effect,int hp,int before){
        if(effect instanceof Blazing)check(enemy.buff(Burning.class)!=null,"native Burning");
        else if(effect instanceof Chilling)check(enemy.buff(Chill.class)!=null,"native Chill");
        else if(effect instanceof Venomous)check(enemy.buff(Poison.class)!=null&&enemy.buff(Poison.class).responsibleChar(enemy)==h,"native Poison caster");
        else if(effect instanceof Blocking)check(h.buff(Blocking.BlockBuff.class)!=null,"native personal shield");
        else if(effect instanceof CorrosionEnchanted)check(enemy.buff(Corrosion.class)!=null,"native Corrosion");
        else if(effect instanceof Vampiric)check(h.HP>before,"native personal heal before="+before+" after="+h.HP+" max="+h.HT+" lost="+(hp-enemy.HP)+" align="+h.alignment+"/"+enemy.alignment+" blocked="+h.isHealingBlocked()+" arcana="+RingOfArcana.enchantPowerMultiplier(h));
        else if(effect instanceof Vorpal)check(enemy.buff(Bleeding.class)!=null&&enemy.buff(Bleeding.class).responsibleChar(enemy)==h,"native Vorpal caster");
        else throw new AssertionError("unreviewed effect");
        if(!(effect instanceof Vorpal))check(enemy.HP<hp,"native original projectile damage");
    }
    static void legalRune(CoopGeneratedRun r,int seat,int cell){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Tatteki gun=gun(h),peer=gun(p);
        StoneOfEnchantment stone=h.belongings.getItem(StoneOfEnchantment.class),other=p.belongings.getItem(StoneOfEnchantment.class);
        int item=handle(r,h,gun),source=handle(r,h,stone);
        check(r.party.stoneEnchantTarget(h,gun)&&!r.party.stoneEnchantTarget(h,peer)
                &&!gun.isUpgradable()&&gun.enchantment==null,"native non-upgradable personal gun is rune target");
        act(r,h,Kind.STONE_ENCHANT,source,handle(r,p,peer),false);
        act(r,h,Kind.STONE_ENCHANT,handle(r,p,other),item,false);
        ScrollOfUpgrade scroll=new ScrollOfUpgrade();scroll.identify();
        check(scroll.collect(h.belongings.backpack),"physical upgrade scroll");
        // Tatteki scales with primary melee; direct enhancement is not a
        // native action. A denied upgrade mustn't spend the scroll.
        check(!CoopEquipment.upgradeTarget(h,gun),"native Tatteki cannot be upgraded directly");
        act(r,h,Kind.READ_TARGET_SCROLL,handle(r,h,scroll),item,false);
        check(h.belongings.getItem(ScrollOfUpgrade.class)==scroll,"denied upgrade leaves physical scroll");
        check(stone.quantity()==2&&other.quantity()==2&&gun.enchantment==null,"rejected source/target no consumption");
        act(r,h,Kind.STONE_ENCHANT,source,item,true);
        Weapon.Enchantment first=gun.enchantment;
        check(first!=null&&Tatteki.coopEnchantTypeAllowed(first.getClass())&&stone.quantity()==1&&other.quantity()==2
                &&peer.enchantment==null&&gun.coopAimAllowed(h),"paid real approved native effect, peer untouched");
        item=handle(r,h,gun);
        act(r,h,Kind.STONE_ENCHANT,handle(r,h,stone),item,true);
        item=handle(r,h,gun);
        Weapon.Enchantment second=gun.enchantment;
        check(second!=null&&Tatteki.coopEnchantTypeAllowed(second.getClass())&&first.getClass()!=second.getClass()
                &&h.belongings.getItem(StoneOfEnchantment.class)==null,"native replacement excludes old effect, consumes exact stones");
        gun.enchant(new Crystal());
        check(!gun.coopAimAllowed(h),"unreviewed Crystal still blocked");
        act(r,h,Kind.SHOOT_TATTEKI,item,cell,false);
        gun.enchant(new Wayward());
        check(!gun.coopAimAllowed(h),"unreviewed cursed enchant still blocked");
        gun.enchant(second);
        gun.cursedKnown=false;
        check(!gun.coopAimAllowed(h)&&!r.party.stoneEnchantTarget(h,gun),"unknown actual enchantment uniformly blocked");
        gun.cursedKnown=true;
        check(gun.coopAimAllowed(h),"restored known reviewed effect");
        for(int n=0;n<2;n++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(n),true,-1)),n);
        Char enemy=Actor.findChar(cell);int hp=enemy.HP,before=h.HP,peerHP=p.HP;
        act(r,h,Kind.SHOOT_TATTEKI,item,cell,true);
        assertEffect(h,enemy,second,hp,before);
        check(p.HP==peerHP&&peer.enchantment==null&&p.buff(Blocking.BlockBuff.class)==null
                &&gun.enchantment==second&&!gun.coopAimAllowed(h),"physical exact gun and personal cooldown");
        System.out.println("PASS native Tatteki stone actor "+seat+" "+first.getClass().getSimpleName()+" -> "+second.getClass().getSimpleName());
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tatteki-enchant-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopRogueSmoke.CoopNinjaSmoke.seed(),HeroClass.ROGUE,HeroClass.ROGUE)){
            int cell=fixture(r,seat);
            if(args.length==1){legalRune(r,seat,cell);}
            else{
                // Per-effect diagnostic fixture in addition to the real paid
                // rune test. A fixed high native ring bonus is not a retry.
                Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                Weapon.Enchantment effect=(Weapon.Enchantment)com.watabou.utils.Reflection.newInstance(
                        StoneOfEnchantment.coopEffect(true,args[1]));
                check(effect!=null&&Tatteki.coopEnchantTypeAllowed(effect.getClass()),"exact reviewed effect fixture");
                Tatteki gun=gun(h);gun.enchant(effect);
                Char enemy=Actor.findChar(cell);int hp=enemy.HP,before=h.HP,peerHP=peer.HP;
                act(r,h,Kind.SHOOT_TATTEKI,handle(r,h,gun),cell,true);
                assertEffect(h,enemy,effect,hp,before);
                check(peer.HP==peerHP&&peer.buff(Blocking.BlockBuff.class)==null&&gun(peer).enchantment==null,
                        "only actual native owner receives proc");
                System.out.println("PASS native Tatteki per-effect "+seat+" "+args[1]);
            }
        }
    }
}
