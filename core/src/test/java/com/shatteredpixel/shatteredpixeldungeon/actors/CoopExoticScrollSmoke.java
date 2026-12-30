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
import java.util.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.*;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.watabou.utils.Reflection;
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
    private static Talent oldTalent(int seat){return seat==0?Talent.HEARTY_MEAL:Talent.EMPOWERING_MEAL;}
    private static Bundle beginMetamorph(CoopGeneratedRun r,int seat,String mode){
        CoopTransitionSmoke.clearThreats(r);
        Hero h=r.party.heroes()[seat],mate=r.party.heroes()[1-seat];
        Talent old=oldTalent(seat);
        h.talents.get(0).put(old,1);
        if(mode.equals("preserve")) h.talents.get(1).put(Talent.MORE_CHANCE,2);
        ScrollOfMetamorphosis scroll=new ScrollOfMetamorphosis(),other=new ScrollOfMetamorphosis();
        check(scroll.quantity(2).collect(h.belongings.backpack)&&other.collect(mate.belongings.backpack),"physical owned metamorph scrolls");
        int id=handle(r,h,scroll);
        check(scroll.isKnown()&&item(r,seat,id).targetScrollAllowed,"known native metamorph source");
        int code=CoopMetamorph.encode(1,old.ordinal()+1,Talent.TalentType.ATTACK.ordinal());
        act(r,h,Kind.READ_TARGET_SCROLL,id,CoopMetamorph.encode(1,old.ordinal()+1,Talent.TalentType.BOSS.ordinal()),false);
        check(scroll.quantity()==2&&r.party.pendingRead(h)==null,"invalid preference cannot consume");
        CoopConsumableSmoke.waitDue(r,h);
        float time=Actor.absoluteTime()+h.cooldown(),mateTime=Actor.absoluteTime()+mate.cooldown();
        long seed=1;
        // Find a seed with the original MORE_CHANCE roll below 2; no change to production RNG.
        for(;;seed++){
            com.watabou.utils.Random.pushGenerator(seed);
            int roll=com.watabou.utils.Random.Int(10);
            com.watabou.utils.Random.popGenerator();
            if(roll<2)break;
        }
        com.watabou.utils.Random.pushGenerator(seed);
        try{act(r,h,Kind.READ_TARGET_SCROLL,id,code,true);}finally{com.watabou.utils.Random.popGenerator();}
        CoopMetamorph.Selection s=r.party.pendingMetamorph(h);
        check(s!=null&&s.old==old.ordinal()+1&&s.rank==1&&s.choices.length>0&&scroll.quantity()==1,"one reserved unit, original rank and choices");
        check(s.preserve==mode.equals("preserve"),"native MORE_CHANCE roll");
        CoopWorldJournal.Frame f=r.driver.journal().snapshot(seat),peer=r.driver.journal().snapshot(1-seat);
        check(f.pendingScrollToken>0&&f.metamorphOld==s.old&&Arrays.equals(s.choices,f.metamorphChoices())
                &&peer.pendingScrollToken==0&&peer.metamorphChoices().length==0&&other.quantity()==1,"private selector metadata");
        check(Math.abs(f.player(seat).nextTime-time)<.001f&&Math.abs(Actor.absoluteTime()+mate.cooldown()-mateTime)<.001f,"zero-time chooser reader="+f.player(seat).nextTime+" vs "+time+" mate="+(Actor.absoluteTime()+mate.cooldown())+" vs "+mateTime);
        check(!CoopConsumables.canUse(r.party,mate,Kind.RESOLVE_PENDING_SCROLL,s.choices[0],f.pendingScrollToken),"foreign token cannot resolve");
        CoopUnknownScrollSmoke.validate(r);
        Bundle b=new Bundle();b.put("old",s.old);b.put("choice",s.choices[0]);b.put("choices",s.choices);b.put("token",f.pendingScrollToken);return b;
    }
    private static void finishMetamorph(CoopGeneratedRun r,int seat,Bundle verify,String mode){
        Hero h=r.party.heroes()[seat],mate=r.party.heroes()[1-seat];
        int token=verify.getInt("token"),id=verify.getInt("choice");
        CoopMetamorph.Selection s=r.party.pendingMetamorph(h);
        check(s!=null&&Arrays.equals(s.choices,verify.getIntArray("choices"))&&r.party.pendingReadToken(h)==token,"exact stable pending candidates");
        act(r,h,Kind.RESOLVE_PENDING_SCROLL,id,token+1,false);
        act(r,h,Kind.RESOLVE_PENDING_SCROLL,oldTalent(seat).ordinal()+1,token,false);
        CoopConsumableSmoke.waitDue(r,h);float before=Actor.absoluteTime()+h.cooldown();
        boolean cancel=mode.equals("cancel");
        act(r,h,cancel?Kind.CANCEL_PENDING_SCROLL:Kind.RESOLVE_PENDING_SCROLL,cancel?-1:id,token,true);
        Talent old=oldTalent(seat),replacement=Talent.values()[id-1];
        check(r.party.pendingReadToken(h)==0&&r.party.pendingMetamorph(h)==null,"pending selector cleared");
        check(h.talents.get(0).containsKey(old)==cancel&&h.pointsInTalent(cancel?old:replacement)==1,"correct actual talent and rank");
        check(cancel?!h.metamorphedTalents.containsKey(old):h.metamorphedTalents.get(old)==replacement,"native simplified metamorph mapping");
        check(mate.pointsInTalent(oldTalent(1-seat))==0&&count(mate,ScrollOfMetamorphosis.class)==1,"peer state unchanged");
        check(count(h,ScrollOfMetamorphosis.class)==(mode.equals("preserve")?2:1),"exact native scroll remainder");
        check(Math.abs(r.driver.journal().snapshot(seat).player(seat).recoveryEnd-before-1)<.001f,"exact native read time");
        CoopUnknownScrollSmoke.validate(r);
        check(Dungeon.hero==r.party.heroes()[0],"no global actor swap");
    }
    private static void metamorph(int seat,String mode,String[] args)throws Exception{
        if(mode.equals("read")||mode.equals("final")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle root=store.read(),verify=root.getBundle("morph_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    if(mode.equals("read")){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        finishMetamorph(r,seat,verify,"select");
                        Bundle next=r.checkpoint();next.put("morph_verify",verify);store.write(next);
                    }else{
                        Hero h=r.party.heroes()[seat];Talent replacement=Talent.values()[verify.getInt("choice")-1];
                        check(h.pointsInTalent(replacement)==1&&h.metamorphedTalents.get(oldTalent(seat))==replacement
                                &&r.party.pendingRead(h)==null&&count(h,ScrollOfMetamorphosis.class)==1,"completed native talent and exact count survive reboot");
                        CoopUnknownScrollSmoke.validate(r);
                    }
                }
            }
        }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Bundle verify=beginMetamorph(r,seat,mode);
            if(mode.equals("write")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=r.checkpoint();root.put("morph_verify",verify);store.write(root);
                }
            }else finishMetamorph(r,seat,verify,mode);
        }
        System.out.println("PASS native metamorph "+mode+" seat="+seat);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);String family=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-exotic-scroll-"),"0.3.2fix1",1006);
        if(family.startsWith("Metamorph-")){metamorph(slot,family.substring(10),args);return;}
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
                check(r.party.personalMapped(slot)[near]&&r.party.personalTerrain(slot)[near]==Terrain.DOOR
                        &&!r.party.personalMapped(1-slot)[near]&&!r.party.personalMapped(slot)[far]
                        &&!r.party.personalMapped(1-slot)[far],"native Foresight personal mapping refreshes exact scanned secret, not preexisting team map");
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

/** Native discovery changes the actual team handlers, not inventory instances,
 * and the durable personal receipt is a bounded, read-only projection. */
final class CoopDivinationSmoke {
    private static Set<Class<?>> known(){
        Set<Class<?>> types=new HashSet<>();
        types.addAll(Potion.getKnown());types.addAll(Scroll.getKnown());
        types.addAll(Ring.getKnown());types.addAll(Wand.getKnown());
        return types;
    }
    private static void talent(Hero hero,int points){
        LinkedHashMap<Talent,Integer> tier=new LinkedHashMap<>();
        tier.put(Talent.PREDICTIVE_LOVER,points);hero.talents.add(tier);
        check(hero.pointsInTalent(Talent.PREDICTIVE_LOVER)==points,"actual reader talent fixture");
    }
    private static void allExceptRings(Set<Class<? extends Ring>> keep){
        for(Class<? extends Potion> type: new HashSet<>(Potion.getUnknown()))Reflection.newInstance(type).identify(false);
        for(Class<? extends Scroll> type: new HashSet<>(Scroll.getUnknown()))Reflection.newInstance(type).identify(false);
        for(Class<? extends Ring> type: new HashSet<>(Ring.getUnknown()))
            if(!keep.contains(type))Reflection.newInstance(type).setKnown();
    }
    private static int itemCount(Hero hero){
        int quantity=0;for(Item item:hero.belongings)quantity+=item.quantity();return quantity;
    }
    private static void checkProjection(CoopGeneratedRun r,int slot,int serial,int size){
        CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot),other=r.driver.journal().snapshot(1-slot);
        check(frame.divinationSerial==serial&&frame.divinationNames.size()==size&&frame.divinationImages().length==size,
                "private durable discovery receipt");
        check(other.divinationSerial==0&&other.divinationNames.isEmpty()&&other.divinationImages().length==0,
                "mate's receipt is not reader's result");
        CoopUnknownScrollSmoke.validate(r);
        JsonValue invalid=new JsonReader().parse(CoopNativeProtocol.frame(frame,true,r.party.inputs().lastSequence(slot)));
        invalid.remove("divinationSerial");invalid.addChild("divinationSerial",new JsonValue(-1L));
        try{CoopNativeClient.validateFrame(invalid,slot);}
        catch(IllegalArgumentException expected){return;}
        throw new AssertionError("invalid receipt serial accepted");
    }
    private static Bundle read(CoopGeneratedRun r,int slot,String mode){
        CoopTransitionSmoke.clearThreats(r);
        Hero reader=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
        Potion.initColors();Scroll.initLabels();Ring.initGems();Wand.initKnownTypes();
        ScrollOfDivination source=new ScrollOfDivination();
        check(source.quantity(2).collect(reader.belongings.backpack),"physical scrolls");
        source=reader.belongings.getItem(ScrollOfDivination.class);
        int id=handle(r,reader,source);
        check(!source.isKnown()&&!CoopExoticScrollSmoke.item(r,slot,id).unknownScrollAllowed
                &&!CoopExoticScrollSmoke.item(r,slot,id).directScrollAllowed,"uniform unavailable unknown exotic");
        act(r,reader,Kind.READ_SCROLL,id,0,false);
        check(source.quantity()==2&&!source.isKnown(),"unsupported unknown attempt cannot consume or reveal");
        new ScrollOfIdentify().identify(false);
        check(source.isKnown(),"native linked rune");
        RingOfMight owned=null,partnerRing=null;
        int expected;
        if(mode.equals("talent")){
            talent(reader,2);talent(mate,0);
            Set<Class<? extends Ring>> keep=new HashSet<>();keep.add(RingOfMight.class);
            for(Class<? extends Ring> k:Ring.getUnknown())if(keep.size()<6)keep.add(k);
            check(keep.size()==6,"six actual unidentified ring classes");
            allExceptRings(keep);
            owned=new RingOfMight();owned.level(3);owned.cursed=true;
            partnerRing=new RingOfMight();partnerRing.level(1);
            check(owned.collect(reader.belongings.backpack)&&partnerRing.collect(mate.belongings.backpack),"two separate physical rings");
            check(!owned.isKnown()&&!partnerRing.isKnown()&&!owned.levelKnown&&!owned.cursedKnown
                    &&!partnerRing.levelKnown&&!partnerRing.cursedKnown,"unidentified physical rings");
            expected=6;
        }else if(mode.equals("random")||mode.equals("empty")){
            allExceptRings(Collections.emptySet());
            reader.randomMode=mode.equals("random");mate.randomMode=!reader.randomMode;
            check(!Wand.getUnknown().isEmpty(),"unknown native random mode wands");
            expected=reader.randomMode?4:0;
        }else{
            // A higher talent on the partner must not raise this reader's count.
            talent(reader,0);talent(mate,2);
            expected=4;
        }
        Set<Class<?>> before=known();int readerItems=itemCount(reader),mateItems=itemCount(mate);
        int wandBefore=Wand.getKnown().size();
        id=handle(r,reader,source);
        act(r,mate,Kind.READ_SCROLL,id,0,false);
        CoopConsumableSmoke.waitDue(r,reader);
        float start=Actor.absoluteTime()+reader.cooldown();
        act(r,reader,Kind.READ_SCROLL,id,0,true);
        CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
        Set<Class<?>> after=known(),newTypes=new HashSet<>(after);newTypes.removeAll(before);
        check(after.containsAll(before)&&newTypes.size()==expected,"exact native count from actual reader");
        check(frame.player(slot).recoveryEnd-start==1f&&source.quantity()==1
                &&itemCount(reader)==readerItems-1&&itemCount(mate)==mateItems,"one physical read, no spawned display items");
        if(mode.equals("talent")){
            check(owned.isKnown()&&partnerRing.isKnown()&&!owned.isIdentified()&&!partnerRing.isIdentified()
                    &&!owned.levelKnown&&!owned.cursedKnown&&!partnerRing.levelKnown&&!partnerRing.cursedKnown
                    &&owned.level()==3&&owned.cursed&&partnerRing.level()==1&&!partnerRing.cursed,
                    "shared type knowledge, private unexposed level and curse");
            for(Class<?> type:newTypes)check(Ring.class.isAssignableFrom(type),"only original unknown ring pool");
            for(Hero h:new Hero[]{reader,mate}){
                Ring ring=h.belongings.getItem(RingOfMight.class);
                CoopWorldJournal.InventoryItem wire=CoopExoticScrollSmoke.item(r,r.party.slotOf(h),handle(r,h,ring));
                check(wire.displayName.equals(ring.name())&&!wire.levelKnown&&!wire.curseKnown,"actual item type label, no hidden level or curse");
            }
        }
        check(Wand.getKnown().size()-wandBefore==(mode.equals("random")?expected:0),"only actual reader's random-mode wand eligibility");
        checkProjection(r,slot,1,expected);
        act(r,reader,Kind.READ_SCROLL,id,0,false);
        checkProjection(r,slot,1,expected);
        check(Dungeon.hero==r.party.heroes()[0],"never substitute primary Hero");
        Bundle verify=new Bundle();verify.put("known",after.stream().map(Class::getName).sorted().toArray(String[]::new));
        verify.put("names",frame.divinationNames.toArray(new String[0]));verify.put("images",frame.divinationImages());
        System.out.println("PASS native divination "+mode+" actual seat "+slot+" learned "+expected+" types");
        return verify;
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-divination-"),"0.3.2fix1",1006);
        if(mode.equals("restore")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle root=store.read(),verify=root.getBundle("divination_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
                    check(Arrays.equals(verify.getStringArray("known"),known().stream().map(Class::getName).sorted().toArray(String[]::new))
                            &&Arrays.equals(verify.getStringArray("names"),frame.divinationNames.toArray(new String[0]))
                            &&Arrays.equals(verify.getIntArray("images"),frame.divinationImages()),"exact team knowledge and private receipt after restart");
                    check(r.party.heroes()[slot].belongings.getItem(ScrollOfDivination.class).quantity()==1,"no source replay");
                    checkProjection(r,slot,1,frame.divinationNames.size());
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero reader=r.party.heroes()[slot];
                    ScrollOfDivination source=reader.belongings.getItem(ScrollOfDivination.class);
                    act(r,reader,Kind.READ_SCROLL,handle(r,reader,source),0,true);
                    check(r.party.heroes()[slot].belongings.getItem(ScrollOfDivination.class)==null,"second physical source spent once");
                    checkProjection(r,slot,2,4);
                    System.out.println("PASS restored type knowledge and independent receipt, next read increments exact sequence seat="+slot);
                }
            }
        }else{
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                Bundle verify=read(r,slot,mode.equals("save")?"base":mode);
                if(mode.equals("save"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=r.checkpoint();root.put("divination_verify",verify);store.write(root);
                }
            }
        }
    }
}

/** Isolated original guardian actor fixtures, not a natural journey. */
final class CoopPrismaticSmoke {
    static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage image(CoopGeneratedRun r,Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage found=null;
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs)
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage
                    &&((CoopParty.OwnedSummon)mob).summonOwner()==owner){
                check(found==null,"at most one original guardian per owner");
                found=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage)mob;
            }
        return found;
    }
    static void tick(CoopGeneratedRun r){
        Actor due=r.driver.due();
        if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
            CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
        CoopTransitionSmoke.advance(r);
    }
    static ScrollOfPrismaticImage source(CoopGeneratedRun r,Hero owner,boolean unknown){
        ScrollOfPrismaticImage source=new ScrollOfPrismaticImage();
        check(source.quantity(3).collect(owner.belongings.backpack),"owned physical prismatic stack");
        source=owner.belongings.getItem(ScrollOfPrismaticImage.class);
        if(unknown){
            CoopWorldJournal.InventoryItem item=CoopExoticScrollSmoke.item(r,r.party.slotOf(owner),handle(r,owner,source));
            check(!source.isKnown()&&!item.directScrollAllowed&&!item.unknownScrollAllowed&&item.knownType==null,
                    "unknown exotic stays uniformly unavailable");
            act(r,owner,Kind.READ_SCROLL,handle(r,owner,source),0,false);
            new ScrollOfMirrorImage().identify(false);
        }
        check(source.isKnown(),"native exotic rune knowledge");
        return source;
    }
    static void read(CoopGeneratedRun r,Hero owner,ScrollOfPrismaticImage source){
        int previous=source.quantity();
        act(r,owner,Kind.READ_SCROLL,handle(r,owner,source),0,true);
        check(source.quantity()==previous-1,"exactly one native scroll consumed");
    }
    static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat enemy(CoopGeneratedRun r,Hero owner){
        int best=-1;
        for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
            int c=owner.pos+offset;
            if(r.floor.insideMap(c)&&r.floor.adjacent(c,owner.pos)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&Actor.findChar(c)==null){
                best=c;break;
            }
        }
        check(best>=0,"generated legal near-enemy fixture");
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
        rat.pos=best;rat.state=rat.HUNTING;rat.HP=rat.HT=250;
        r.floor.mobs.add(rat);Actor.addDelayed(rat,100);
        r.party.refreshVision();
        return rat;
    }
    static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage awaitImage(CoopGeneratedRun r,Hero owner){
        for(int i=0;i<500&&image(r,owner)==null;i++)tick(r);
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage p=image(r,owner);
        check(p!=null&&p.HP==PrismaticGuard.maxHP(owner)&&p.HT==PrismaticGuard.maxHP(owner)
                &&owner.buff(PrismaticGuard.class)==null&&Actor.findById(p.id())==p,"native buff became exactly one registered personal guardian");
        check(r.driver.journal().snapshot(r.party.slotOf(owner)).entity(p.id()).summonOwnerSlot==r.party.slotOf(owner),
                "native owner projection");
        return p;
    }
    static void damageFixture(CoopGeneratedRun r,Char victim,Char source,int amount){
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){victim.damage(amount,source,DamageTag.UNAVOIDABLE);Actor.remove(this);return true;}
        },0);
        CoopTransitionSmoke.advance(r);
    }
    static void attack(CoopGeneratedRun r,Hero owner,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat){
        int slot=r.party.slotOf(owner),hp=rat.HP;
        long before=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
        for(int i=0;i<600&&r.party.combatStats().run(slot).dealt==before;i++)tick(r);
        check(rat.HP<hp&&r.party.combatStats().run(slot).dealt>before&&r.party.combatStats().run(1-slot).dealt==other,
                "original scheduled guardian attack credited only actual owner");
    }
    static void validateFade(CoopGeneratedRun r,int owner,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage p){
        CoopWorldJournal.Entity wire=r.driver.journal().snapshot(owner).entity(p.id());
        check(wire!=null&&wire.summonOwnerSlot==owner&&wire.hp==0&&wire.summonFadeTicks>0&&wire.summonFadeTicks<=5,
                "native still-active zero-HP guardian fade projected");
        CoopUnknownScrollSmoke.validate(r);
        JsonValue malformed=new JsonReader().parse(CoopNativeProtocol.frame(
                r.driver.journal().snapshot(owner),true,r.party.inputs().lastSequence(owner)));
        for(JsonValue e:malformed.get("entities"))if(e.getInt("id")==p.id()){
            e.remove("summonFadeTicks");e.addChild("summonFadeTicks",new JsonValue(4294967301L));break;
        }
        boolean rejected=false;
        try{CoopNativeClient.validateFrame(malformed,owner);}
        catch(IllegalArgumentException expected){rejected=true;}
        check(rejected,"out-of-range fade wire value rejected");
    }
    static void restored(int slot,String mode,Path dir)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(dir)){
            Bundle bundle=store.read();
            try(CoopGeneratedRun r=CoopGeneratedRun.restore(bundle)){
                Hero owner=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
                for(int s=0;s<2;s++)r.party.inputs().setConnected(s,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Bundle stamp=bundle.getBundle("prism_verify");
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage p=image(r,owner);
                check(p!=null&&p.id()==stamp.getInt("id")&&owner.id()==stamp.getInt("owner")&&p.HP==stamp.getInt("hp")
                        &&p.fadeTicksForCoop()==stamp.getInt("fade")&&image(r,mate)==null,"exact native prism identity, HP, fade and owner after restart");
                ScrollOfPrismaticImage src=owner.belongings.getItem(ScrollOfPrismaticImage.class);
                check(src!=null&&src.quantity()==2,"saved physical source quantity");
                if(mode.equals("fade-read")){
                    validateFade(r,slot,p);read(r,owner,src);
                    check(p.isAlive()&&p.HP==p.HT&&image(r,owner)==p,"restored fading native guardian revived by own new read");
                }else{
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=null;
                    for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                        if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat)rat=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat)m;
                    check(rat!=null,"saved native enemy");
                    attack(r,owner,rat);
                }
                CoopUnknownScrollSmoke.validate(r);
                System.out.println("PASS restored original prismatic "+mode+" slot "+slot);
            }
        }
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-prismatic-"),"0.3.2fix1",1006);
        if(mode.endsWith("-read")){restored(slot,mode,Paths.get(args[2]));return;}
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            ScrollOfPrismaticImage src=source(r,owner,true);
            act(r,mate,Kind.READ_SCROLL,handle(r,owner,src),0,false);
            read(r,owner,src);
            check(owner.buff(PrismaticGuard.class)!=null&&mate.buff(PrismaticGuard.class)==null
                    &&image(r,owner)==null,"read only owner native waiting guard");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=enemy(r,owner);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage first=awaitImage(r,owner);
            if(mode.endsWith("-write")){
                if(mode.equals("fade-write")){
                    damageFixture(r,first,rat,10000);
                    check(!first.isAlive()&&first.isActive(),"native lethal fade remains registered");
                    validateFade(r,slot,first);
                }
                Bundle bundle=r.checkpoint(),stamp=new Bundle();
                stamp.put("id",first.id());stamp.put("owner",owner.id());stamp.put("hp",first.HP);stamp.put("fade",first.fadeTicksForCoop());
                bundle.put("prism_verify",stamp);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(bundle);}
                System.out.println("PASS saved original prismatic "+mode+" slot "+slot);return;
            }
            if(mode.equals("lost")){
                damageFixture(r,owner,rat,10000);
                check(r.party.life(slot)==CoopParty.Life.DOWNED,"owner downed");
                for(int i=0;i<500&&(r.party.life(slot)!=CoopParty.Life.LOST||image(r,owner)!=null);i++)tick(r);
                check(r.party.life(slot)==CoopParty.Life.LOST&&image(r,owner)==null
                        &&owner.buff(PrismaticGuard.class)==null&&mate.buff(PrismaticGuard.class)==null,
                        "lost owner native guardian removed without transferring or replacing it");
                System.out.println("PASS native prism lifecycle after actual owner loss seat "+slot);
                return;
            }
            if(mode.equals("stairs")){
                // Keep an alive native guardian out of its usual Wandering
                // fold during the two-turn combat linger with native paralysis.
                Buff.affect(first,Paralysis.class,20);
                rat.destroyWithoutRewards();
                CoopTransitionSmoke.clearThreats(r);
                check(image(r,owner)==first&&first.isAlive(),"alive guardian still exists at safe stair");
                int hp=first.HP;
                CoopFirstShopSmoke.descend(r);
                check(Dungeon.depth==2&&image(r,owner)==null&&owner.buff(PrismaticGuard.class)!=null
                        &&mate.buff(PrismaticGuard.class)==null
                        &&Integer.parseInt(owner.buff(PrismaticGuard.class).iconTextDisplay())==hp,
                        "actual transition folds alive guardian once and preserves native health on owner");
                CoopTransitionSmoke.clearThreats(r);
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition entrance=CoopTransitionSmoke.stair(r.floor,
                        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
                CoopTransitionSmoke.place(r,entrance);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,entrance);
                check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==1
                        &&image(r,owner)==null&&owner.buff(PrismaticGuard.class)!=null,"returning cannot respawn stale previous-floor guardian");
                System.out.println("PASS native prism shared stair and return without duplicates seat "+slot);
                return;
            }
            attack(r,owner,rat);
            ScrollOfPrismaticImage mateSrc=source(r,mate,false);
            read(r,mate,mateSrc);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage second=awaitImage(r,mate);
            check(first!=second&&first.summonOwner()==owner&&second.summonOwner()==mate,"two distinct native guardians");
            damageFixture(r,second,rat,3);
            int otherHP=second.HP;
            damageFixture(r,first,rat,10000);
            check(!first.isAlive()&&first.isActive(),"native lethal fade");
            validateFade(r,slot,first);
            read(r,owner,src);
            check(first.HP==first.HT&&image(r,owner)==first&&second.HP==otherHP,"own read revives exact guardian, never heals teammate's");
            damageFixture(r,first,rat,10000);
            for(int i=0;i<500&&image(r,owner)!=null;i++)tick(r);
            check(image(r,owner)==null&&Actor.findById(first.id())==null&&owner.buff(PrismaticGuard.class)==null,
                    "native five-turn fade expires with no replenishment or duplicate");
            // With no hostile target, the other guardian returns as its own
            // buff, then follows the actual shared native stair as a buff.
            rat.destroyWithoutRewards();
            for(int i=0;i<500&&image(r,mate)!=null;i++)tick(r);
            check(image(r,mate)==null&&mate.buff(PrismaticGuard.class)!=null,"native wandering folds only actual partner guardian");
            CoopTransitionSmoke.clearThreats(r);
            CoopFirstShopSmoke.descend(r);
            check(Dungeon.depth==2&&mate.buff(PrismaticGuard.class)!=null&&owner.buff(PrismaticGuard.class)==null,
                    "original guard ownership survives shared floor transition");
            CoopUnknownScrollSmoke.validate(r);
            System.out.println("PASS two original guardians, attacks, distinct heal, five-tick demise, fold and real stairs seat "+slot);
        }
    }
}
