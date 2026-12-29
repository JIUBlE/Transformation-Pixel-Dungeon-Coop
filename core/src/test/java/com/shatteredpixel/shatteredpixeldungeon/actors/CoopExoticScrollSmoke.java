package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;

/** Known exotic scrolls run native actor effects, not solo GUI callbacks.
 * Unknown exotic scrolls remain uniformly unavailable until fully supported. */
public final class CoopExoticScrollSmoke {
    static CoopWorldJournal.InventoryItem item(CoopGeneratedRun r,int slot,int handle){
        for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(slot).inventory)
            if(i.handle==handle)return i;
        throw new AssertionError("missing owned projected item");
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);String family=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-exotic-scroll-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero reader=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            if(family.equals("PsionicLethal")){
                ScrollOfPsionicBlast blast=new ScrollOfPsionicBlast();blast.identify(false);
                check(blast.quantity(2).collect(reader.belongings.backpack),"lethal blast source");
                blast=reader.belongings.getItem(ScrollOfPsionicBlast.class);
                int h=handle(r,reader,blast),hp=mate.HP;
                CoopConsumableSmoke.waitDue(r,reader);
                reader.HP=1;
                act(r,reader,Kind.READ_SCROLL,h,0,true);
                check(r.party.incapacitated(reader)&&!r.party.incapacitated(mate)&&mate.HP==hp&&!r.party.failed()
                        &&blast.quantity()==1,"lethal native blast consumes itself, only reader downed, no team wipe");
                CoopUnknownScrollSmoke.validate(r);
                System.out.println("PASS native exotic lethal self-damage enters co-op rescue state seat="+slot);
                return;
            }
            Scroll.initLabels();
            ExoticScroll source=family.equals("AntiMagic")?new ScrollOfAntiMagic():
                    family.equals("MysticalEnergy")?new ScrollOfMysticalEnergy():new ScrollOfForesight();
            check(source.quantity(2).collect(reader.belongings.backpack),"owned exact exotic fixture");
            source=reader.belongings.getItem(source.getClass());
            int id=handle(r,reader,source);
            CoopWorldJournal.InventoryItem hidden=item(r,slot,id);
            check(!source.isKnown()&&hidden.knownType==null&&!hidden.unknownScrollAllowed&&!hidden.directScrollAllowed&&!hidden.targetScrollAllowed,
                    "no hidden exotic family discriminator");
            act(r,reader,Kind.READ_SCROLL,id,0,false);
            check(source.quantity()==2&&!source.isKnown(),"unknown unsupported exotic cannot consume");
            // Native exotic knowledge comes from the corresponding regular rune.
            Scroll regular=family.equals("AntiMagic")?new ScrollOfRemoveCurse():
                    family.equals("MysticalEnergy")?new ScrollOfRecharging():new ScrollOfMagicMapping();
            regular.identify(false);
            check(source.isKnown(),"ordinary and exotic rune knowledge connected");
            id=handle(r,reader,source);
            check(item(r,slot,id).directScrollAllowed&&!item(r,slot,id).targetScrollAllowed,"known exotic native action");
            act(r,mate,Kind.READ_SCROLL,id,0,false);
            check(source.quantity()==2,"foreign inventory can't read");
            int near=-1,far=-1;
            if(family.equals("Foresight")){
                int w=r.floor.width();
                for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&!r.floor.heroFOV[c]
                        &&r.floor.map[c]==Terrain.WALL){
                    int dx=Math.abs(c%w-reader.pos%w),dy=Math.abs(c/w-reader.pos/w);
                    if(dx*dx+dy*dy<=36&&near<0)near=c;
                    if(Math.max(dx,dy)>10&&far<0)far=c;
                }
                check(near>=0&&far>=0,"controlled near and distant hidden native cells");
                Level.set(near,Terrain.SECRET_DOOR,r.floor);
                Level.set(far,Terrain.SECRET_DOOR,r.floor);
                r.floor.mapped[near]=r.floor.mapped[far]=true;
                // Initial journal knows only walls, not the hidden doors.
                check(r.driver.journal().snapshot(slot).terrain()[near]==Terrain.WALL
                        &&r.driver.journal().snapshot(1-slot).terrain()[far]==Terrain.WALL,"concealed geometry before scan");
            }
            CoopConsumableSmoke.waitDue(r,reader);
            float start=Actor.absoluteTime()+reader.cooldown();
            act(r,reader,Kind.READ_SCROLL,id,0,true);
            check(source.quantity()==1&&reader.belongings.backpack.contains(source),"exact one native exotic unit");
            CoopWorldJournal.Frame a=r.driver.journal().snapshot(slot),b=r.driver.journal().snapshot(1-slot);
            check(a.event.kind==Kind.READ_SCROLL&&a.event.targetId==-1&&b.event.targetId==-1
                    &&Math.abs(a.player(slot).recoveryEnd-start-1)<.001f,"one read turn and anonymous shared event");
            if(family.equals("AntiMagic")){
                check(reader.buff(MagicImmune.class)!=null&&mate.buff(MagicImmune.class)==null,"only reader native magic immunity");
                check(!item(r,slot,handle(r,reader,source)).directScrollAllowed,"immune reader cannot reread magic");
            }else if(family.equals("MysticalEnergy")){
                ArtifactRecharge recharge=reader.buff(ArtifactRecharge.class);
                check(recharge!=null&&recharge.left()==30&&!recharge.ignoreHornOfPlenty&&mate.buff(ArtifactRecharge.class)==null,
                        "only reader actual 30-turn native artifact recharge");
            }else{
                check(reader.buff(Foresight.class)!=null&&mate.buff(Foresight.class)==null,"personal foresight buff");
                check(r.floor.map[near]==Terrain.DOOR&&r.floor.map[far]==Terrain.SECRET_DOOR,"native search only in reader radius");
                check(a.terrain()[near]==Terrain.DOOR&&b.terrain()[near]==Terrain.DOOR
                        &&a.terrain()[far]==Terrain.WALL&&b.terrain()[far]==Terrain.WALL,"share precisely scanned terrain, not distant geometry");
                check(!reader.fieldOfView[far]&&!mate.fieldOfView[far],"no personal vision leak");
            }
            act(r,reader,Kind.READ_SCROLL,id,0,false);
            check(source.quantity()==1,"stale consumed source handle cannot read again");
            CoopUnknownScrollSmoke.validate(r);
            check(Dungeon.hero==r.party.heroes()[0],"never switch global primary hero to reader");
            System.out.println("PASS known native exotic "+family+" private effect and exact cost seat="+slot);
        }
    }
}
