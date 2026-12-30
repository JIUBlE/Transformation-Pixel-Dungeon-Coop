package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MagicFeather;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.check;

/** Original elemental and tagged magical damage must use the struck hero's trinket. */
public final class CoopMagicFeatherSmoke {
    private static void multiplier(Hero h,float expected){
        check(Math.abs(RingOfElements.resist(h,Poison.class)-expected)<.0001f,
                "actual owner's elemental modifier, expected "+expected+", got "+RingOfElements.resist(h,Poison.class));
        check(Math.abs(RingOfElements.resist(h,WandOfMagicMissile.class,true)-expected)<.0001f,
                "actual owner's tagged magic modifier");
        check(RingOfElements.resist(h,Object.class)==1f,"ordinary physical multiplier unchanged");
    }
    private static void damage(Hero h,Object src,DamageTag tag,int expected){
        h.HP=h.HT;
        int before=h.HP;
        h.damage(10,src,tag,DamageTag.NO_ARMOR);
        check(before-h.HP==expected,"native damage result expected "+expected+", got "+(before-h.HP));
        h.HP=h.HT;
    }
    private static void verify(CoopGeneratedRun r,int seat,boolean withRing){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        MagicFeather feather=h.belongings.getItem(MagicFeather.class);
        check(feather!=null&&feather.buffedLvl()==3&&r.party.ownerOf(feather)==h
                &&peer.belongings.getItem(MagicFeather.class)==null,"exclusive physical trinket owner");
        // +3 feather: 30% extra damage. A +1 Ring of Elements supplies two native ring bonus levels.
        float expected=1.3f*(withRing?(float)Math.pow(.825f,2):1f);
        multiplier(h,expected);multiplier(peer,1f);
        damage(h,new Poison(),DamageTag.PHYSICAL,Math.round(expected*10));
        damage(peer,new Poison(),DamageTag.PHYSICAL,10);
        damage(h,new WandOfMagicMissile(),DamageTag.MAGICAL,Math.round(expected*10));
        damage(peer,new WandOfMagicMissile(),DamageTag.MAGICAL,10);
        damage(h,new Object(),DamageTag.PHYSICAL,10);
        damage(peer,new Object(),DamageTag.PHYSICAL,10);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-feather-"),"0.3.2fix1",1006);
        if("read".equals(mode)){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                verify(r,seat,true);
            }
        }else{
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat];
                MagicFeather feather=new MagicFeather();feather.level(3);feather.identify();
                check(feather.collect(h.belongings.backpack),"real feather in owner's backpack");
                verify(r,seat,false);
                RingOfElements ring=new RingOfElements();ring.level(1);ring.identify();
                check(ring.collect(h.belongings.backpack),"real elemental ring");
                CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.RING);
                verify(r,seat,true);
                if("write".equals(mode))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            }
        }
        System.out.println("PASS native Magic Feather elemental/magic/physical owner-specific damage seat="+seat+" "+mode);
    }
}
