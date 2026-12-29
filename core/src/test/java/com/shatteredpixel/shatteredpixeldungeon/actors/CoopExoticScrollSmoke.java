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
import java.util.Arrays;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.watabou.utils.Bundle;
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
    private static boolean arenaContains(Hero owner,int cell){
        ScrollOfChallenge.ChallengeArena arena=owner.buff(ScrollOfChallenge.ChallengeArena.class);
        return arena!=null&&Arrays.binarySearch(arena.coopArenaCells(),cell)>=0;
    }
    private static void checkArenas(CoopGeneratedRun r,boolean overlap){
        boolean sawOverlap=false;
        for(int seat=0;seat<2;seat++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(seat);
            int[] pairs=frame.challengeArenas();
            boolean[] vis=frame.renderFov();
            int n=0;
            for(int cell=0;cell<vis.length;cell++)if(vis[cell]){
                int expected=0;
                for(int owner=0;owner<2;owner++)if(!r.party.incapacitated(r.party.heroes()[owner])
                        &&arenaContains(r.party.heroes()[owner],cell))expected|=1<<owner;
                if(expected==0)continue;
                check(n+1<pairs.length&&pairs[n++]==cell&&pairs[n++]==expected,"exact visible per-owner arena extent");
                sawOverlap|=expected==3;
            }
            check(n==pairs.length,"no stale or out-of-view arena cells");
        }
        check(!overlap||sawOverlap,"two native overlapping areas retain both ownership bits");
        CoopUnknownScrollSmoke.validate(r);
    }
    private static void rejectArena(CoopGeneratedRun r,int slot,int cell,int mask){
        JsonValue frame=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot)));
        frame.remove("challengeArenas");
        JsonValue pairs=new JsonValue(JsonValue.ValueType.array);
        pairs.addChild(new JsonValue((long)cell));pairs.addChild(new JsonValue((long)mask));
        frame.addChild("challengeArenas",pairs);
        try{CoopNativeClient.validateFrame(frame,slot);}
        catch(IllegalArgumentException expected){return;}
        throw new AssertionError("malformed or invisible challenge arena accepted");
    }
    private static void challengeChecks(CoopGeneratedRun r,Hero reader,Hero mate,int slot){
        check(arenaContains(reader,reader.pos)&&mate.buff(ScrollOfChallenge.ChallengeArena.class)==null,
                "only reader has original challenge area");
        checkArenas(r,false);
        int hp=reader.HP+reader.shielding(),otherHP=mate.HP+mate.shielding();
        reader.damage(6,new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat(),DamageTag.MAGICAL);
        check(hp-reader.HP-reader.shielding()==4&&mate.HP+mate.shielding()==otherHP,"native challenge mitigation applies only to reader");
        rejectArena(r,slot,reader.pos,4);
        for(int cell=0;cell<r.floor.length();cell++)if(!reader.fieldOfView[cell]){
            rejectArena(r,slot,cell,1<<slot);break;
        }
        ScrollOfChallenge second=new ScrollOfChallenge();
        check(second.collect(mate.belongings.backpack),"second physical challenge source");
        act(r,mate,Kind.READ_SCROLL,handle(r,mate,second),0,true);
        check(arenaContains(mate,mate.pos),"independent mate arena");
        checkArenas(r,true);
        int outside=-1;
        for(int cell=0;cell<r.floor.length();cell++)if(r.floor.insideMap(cell)&&r.floor.passable[cell]&&!r.floor.pit[cell]
                &&r.floor.traps.get(cell)==null&&Actor.findChar(cell)==null&&!arenaContains(reader,cell)){
            outside=cell;break;
        }
        check(outside>=0,"generated safe outside cell");
        CoopFirstShopSmoke.moveFixture(r,reader,outside);
        for(int i=0;i<5&&reader.buff(ScrollOfChallenge.ChallengeArena.class)!=null;i++)
            act(r,reader,Kind.WAIT,-1,0,true);
        check(reader.buff(ScrollOfChallenge.ChallengeArena.class)==null&&arenaContains(mate,mate.pos),
                "native scheduled outside-area expiry affects only its owner");
        checkArenas(r,false);
    }
    private static void challengePersistence(int slot,String mode,Path room)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(room)){
            if(mode.equals("Challenge-write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    CoopTransitionSmoke.clearThreats(r);
                    Hero reader=r.party.heroes()[slot];
                    ScrollOfChallenge source=new ScrollOfChallenge();source.identify(false);
                    check(source.quantity(2).collect(reader.belongings.backpack),"persisted source stack");
                    act(r,reader,Kind.READ_SCROLL,handle(r,reader,source),0,true);
                    ScrollOfChallenge.ChallengeArena arena=reader.buff(ScrollOfChallenge.ChallengeArena.class);
                    check(arena!=null&&source.quantity()==1,"physical source and actual buff");
                    Bundle root=r.checkpoint(),verify=new Bundle();
                    verify.put("arena",arena.coopArenaCells());verify.put("buff",arena.id());
                    verify.put("left",arena.iconTextDisplay());
                    verify.put("deadline",r.driver.journal().snapshot(slot).player(slot).recoveryEnd);
                    for(int camera=0;camera<2;camera++)
                        verify.put("view"+camera,r.driver.journal().snapshot(camera).challengeArenas());
                    root.put("challenge_verify",verify);store.write(root);
                }
                System.out.println("PASS saved native challenge area, duration, source and read recovery seat="+slot);
            }else{
                Bundle root=store.read(),verify=root.getBundle("challenge_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero reader=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
                    ScrollOfChallenge.ChallengeArena arena=reader.buff(ScrollOfChallenge.ChallengeArena.class);
                    check(arena!=null&&arena.id()==verify.getInt("buff")&&arena.iconTextDisplay().equals(verify.getString("left"))
                            &&Arrays.equals(arena.coopArenaCells(),verify.getIntArray("arena"))
                            &&mate.buff(ScrollOfChallenge.ChallengeArena.class)==null,"restored exact owner, native territory and remaining duration");
                    check(reader.belongings.getItem(ScrollOfChallenge.class).quantity()==1
                            &&r.driver.journal().snapshot(slot).player(slot).recoveryEnd==verify.getFloat("deadline"),
                            "no replay of read or physical item");
                    for(int camera=0;camera<2;camera++)
                        check(Arrays.equals(verify.getIntArray("view"+camera),r.driver.journal().snapshot(camera).challengeArenas()),"same per-camera area after reboot");
                    checkArenas(r,false);
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    int before=Integer.parseInt(arena.iconTextDisplay());
                    for(int i=0;i<3&&Integer.parseInt(arena.iconTextDisplay())==before;i++)
                        act(r,reader,Kind.WAIT,-1,0,true);
                    check(Integer.parseInt(arena.iconTextDisplay())<before&&arenaContains(reader,reader.pos),"original resumed area ages through scheduled ticks");
                    checkArenas(r,false);
                }
                System.out.println("PASS restored exact native challenge area and resumed scheduler seat="+slot);
            }
        }
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);String family=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-exotic-scroll-"),"0.3.2fix1",1006);
        if(family.startsWith("Challenge-")){challengePersistence(slot,family,Paths.get(args[2]));return;}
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
                    family.equals("MysticalEnergy")?new ScrollOfMysticalEnergy():
                    family.equals("Challenge")?new ScrollOfChallenge():new ScrollOfForesight();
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
                    family.equals("MysticalEnergy")?new ScrollOfRecharging():
                    family.equals("Challenge")?new ScrollOfRage():new ScrollOfMagicMapping();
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
            }else if(family.equals("Challenge")){
                check(arenaContains(reader,reader.pos)&&mate.buff(ScrollOfChallenge.ChallengeArena.class)==null,"personal challenge");
            }else{
                check(reader.buff(Foresight.class)!=null&&mate.buff(Foresight.class)==null,"personal foresight buff");
                check(r.floor.map[near]==Terrain.DOOR&&r.floor.map[far]==Terrain.SECRET_DOOR,"native search only in reader radius");
                check(a.terrain()[near]==Terrain.DOOR&&b.terrain()[near]==Terrain.DOOR
                        &&a.terrain()[far]==Terrain.WALL&&b.terrain()[far]==Terrain.WALL,"share precisely scanned terrain, not distant geometry");
                check(!reader.fieldOfView[far]&&!mate.fieldOfView[far],"no personal vision leak");
            }
            act(r,reader,Kind.READ_SCROLL,id,0,false);
            check(source.quantity()==1,"stale consumed source handle cannot read again");
            if(family.equals("Challenge"))challengeChecks(r,reader,mate,slot);
            CoopUnknownScrollSmoke.validate(r);
            check(Dungeon.hero==r.party.heroes()[0],"never switch global primary hero to reader");
            System.out.println("PASS known native exotic "+family+" private effect and exact cost seat="+slot);
        }
    }
}
