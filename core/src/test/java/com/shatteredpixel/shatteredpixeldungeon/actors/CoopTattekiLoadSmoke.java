package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.badlogic.gdx.utils.JsonReader;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;

import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.check;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.handle;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke.gun;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke.rank;

/** Exact original physical Tatteki payload diagnostic, both seats, no production Ninja admission. */
public final class CoopTattekiLoadSmoke {
    public static int fixture(CoopGeneratedRun r,int seat){
        int center=CoopRogueSmoke.CoopNinjaSmoke.prepareTatteki(r,seat,false);
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        // Fixture levels for legal native subclass point spend; no fixture payload creation on equipped gun.
        h.lvl=peer.lvl=30;
        rank(r,h,Talent.KUNIKUCHI,2);
        rank(r,peer,Talent.KUNIKUCHI,1);
        r.floor.drop(new Bomb.DoubleBomb(),h.pos);
        int ground=CoopItemTransferSmoke.ground(r,h.pos);
        act(r,h,Kind.PICKUP_ITEM,ground,0,true);
        check(h.belongings.getItem(Bomb.class).quantity()==2,"native double pickup converts to two normal bombs");
        check(new Bomb().collect(peer.belongings.backpack),"physical peer bomb");
        check(gun(h).coopLoadAllowed(h)&&gun(peer).coopLoadAllowed(peer),"both legal native ranks");
        return center;
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tatteki-load-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopRogueSmoke.CoopNinjaSmoke.seed(),HeroClass.ROGUE,HeroClass.ROGUE)){
            int c=fixture(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Bomb source=h.belongings.getItem(Bomb.class),other=peer.belongings.getItem(Bomb.class);
            Tatteki gun=gun(h),peerGun=gun(peer);
            act(r,peer,Kind.LOAD_TATTEKI,handle(r,h,gun),handle(r,peer,other),false);
            act(r,h,Kind.LOAD_TATTEKI,handle(r,h,gun),handle(r,peer,other),false);
            CoopConsumableSmoke.waitDue(r,h);
            float start=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.LOAD_TATTEKI,handle(r,h,gun),handle(r,h,source),true);
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-start-1f)<.001f,"native exact one-turn load");
            check(gun.bombnumber==3&&gun.bomb!=source&&gun.bomb.quantity()==1&&source.quantity()==1
                    &&other.quantity()==1&&peerGun.bombnumber==0,"one detached physical payload, private rank shots");
            Bundle state=new Bundle();gun.storeInBundle(state);
            Tatteki copy=new Tatteki();copy.restoreFromBundle(state);
            check(copy.bombnumber==3&&copy.bomb.getClass()==Bomb.class&&copy.bomb.quantity()==1,"native item bundle retains exact load");
            for(int n=0;n<2;n++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(n);
                check(f.event.kind==Kind.LOAD_TATTEKI&&f.event.targetId==-1&&f.event.targetCell==-1,"no private payload handle transported");
                CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),n);
            }
            act(r,peer,Kind.LOAD_TATTEKI,handle(r,peer,peerGun),handle(r,peer,other),true);
            check(peerGun.bombnumber==1&&gun.bombnumber==3,"peer rank one unchanged other payload");
            // Target and both seats are within radius; default consent protects only teammate, not caster.
            h.HT=h.HP=1000;peer.HT=peer.HP=1000;
            Rat target=(Rat)Actor.findChar(c),bystander=(Rat)Actor.findChar(c+r.floor.width());
            int peerHp=peer.HP,hostileHp=bystander.HP,old=target.HP;
            act(r,h,Kind.SHOOT_TATTEKI,handle(r,h,gun),c,true);
            check(gun.bombnumber==2&&peerGun.bombnumber==1,"one projectile consumed exactly one loaded charge");
            check(target.HP<old&&bystander.HP<hostileHp&&peer.HP==peerHp&&h.HP<1000,"actual native blast and projectile, self harm, peer default protect");
            check(r.party.combatStats().run(seat).dealt>=old-target.HP+hostileHp-bystander.HP,"actual owner damage attribution");
            act(r,h,Kind.SHOOT_TATTEKI,handle(r,h,gun),c,false);
            check(gun.bombnumber==2,"cooldown rejects forged repeat without payload loss");
            act(r,peer,Kind.SHOOT_TATTEKI,handle(r,peer,peerGun),c,true);
            check(peerGun.bomb==null&&peerGun.bombnumber==0&&gun.bombnumber==2,"peer last load becomes empty, no cross-owner consumption");
            System.out.println("PASS native Tatteki physical load, double pickup, per-owner charges, damage and local wire seat "+seat);
        }
    }
}
