package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Four audited original spells. Never a client-selected class, cost, charge or caster. */
final class CoopClericSpells {
    private CoopClericSpells(){}
    private static final Kind[] KINDS={Kind.GUIDING_LIGHT,Kind.HOLY_WEAPON,Kind.HOLY_WARD,Kind.BLESS_SPELL};
    private static ClericSpell spell(Kind kind){
        switch(kind){
            case GUIDING_LIGHT:return GuidingLight.INSTANCE;
            case HOLY_WEAPON:return HolyWeapon.INSTANCE;
            case HOLY_WARD:return HolyWard.INSTANCE;
            case BLESS_SPELL:return BlessSpell.INSTANCE;
            default:return null;
        }
    }
    static int mask(Hero h,HolyTome tome){
        int mask=0;
        for(int i=0;i<KINDS.length;i++)if(tome.coopCastAllowed(h,spell(KINDS[i])))mask|=1<<i;
        return mask;
    }
    private static HolyTome find(CoopParty party,Hero hero,int handle){
        for(Item i:hero.belongings)if(i.getClass()==HolyTome.class
                &&party.itemAccess().inventoryHandle(i,hero,party.slotOf(hero))==handle&&handle>0)return (HolyTome)i;
        return null;
    }
    static boolean canCast(CoopParty party,Hero hero,Kind kind,int handle,int cell){
        HolyTome tome=find(party,hero,handle);
        if(tome==null||!tome.coopCastAllowed(hero,spell(kind))||!Dungeon.level.insideMap(cell)
                ||hero.fieldOfView==null||!hero.fieldOfView[cell])return false;
        if(kind==Kind.HOLY_WEAPON||kind==Kind.HOLY_WARD)return cell==hero.pos;
        Char target=Actor.findChar(cell);
        if(target==null||!target.isAlive()||party.incapacitated(target)||WarCommander.protects(target))return false;
        if(kind==Kind.BLESS_SPELL)return target instanceof Hero&&party.contains(target);
        return kind==Kind.GUIDING_LIGHT&&target instanceof Mob&&Actor.isHostile(hero,target)
                &&target.invisible==0&&!hero.isCharmedBy(target)&&!target.rejectsAttackDelivery(hero)
                &&target.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class)==null
                &&clearRay(hero,cell);
    }
    private static boolean clearRay(Hero hero,int cell){
        Ballistica ray=new Ballistica(hero.pos,cell,GuidingLight.INSTANCE.targetingFlags());
        return ray.collisionPos==cell&&ray.dist>0&&ray.dist<=256;
    }
    static boolean cast(CoopParty party,Hero hero,Kind kind,int handle,int cell){
        if(!Actor.isCurrentActor(hero)||hero.sprite!=null||!canCast(party,hero,kind,handle,cell))return false;
        HolyTome tome=find(party,hero,handle);
        long before=hero.actionSpendCount();
        if(kind==Kind.GUIDING_LIGHT||kind==Kind.BLESS_SPELL){
            Char target=Actor.findChar(cell);
            if(kind==Kind.GUIDING_LIGHT){
                Ballistica ray=new Ballistica(hero.pos,cell,GuidingLight.INSTANCE.targetingFlags());
                int[] edges=new int[2*ray.dist];
                for(int i=0;i<ray.dist;i++){edges[2*i]=ray.path.get(i);edges[2*i+1]=ray.path.get(i+1);}
                party.recordWandTrace(hero,edges,0xFFFFE89A);
                GuidingLight.INSTANCE.castForCoop(tome,hero,target);
            }else{
                if(hero.pos!=cell)party.recordWandTrace(hero,new int[]{hero.pos,cell},0xFFFFE89A);
                BlessSpell.INSTANCE.castForCoop(tome,hero,(Hero)target);
            }
        }else spell(kind).onCast(tome,hero);
        return hero.actionSpendCount()!=before;
    }
}
