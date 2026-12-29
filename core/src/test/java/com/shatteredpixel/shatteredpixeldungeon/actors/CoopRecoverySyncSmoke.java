package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopViewReplica;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.Frame;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.EventType;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public final class CoopRecoverySyncSmoke {
    private static void require(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
    private static boolean hasFood(Frame frame) {
        for (CoopWorldJournal.InventoryItem item : frame.inventory)
            if ("Food".equals(item.knownType)) return true;
        return false;
    }
    private static void sameWorld(Frame a, Frame b) {
        require(a.revision == b.revision && a.time == b.time && a.mode == b.mode, "same event time and revision");
        for (int slot = 0; slot < 2; slot++) {
            CoopWorldJournal.Entity x = a.player(slot), y = b.player(slot);
            require(x.id == y.id && x.hp == y.hp && x.cell == y.cell && x.nextTime == y.nextTime
                    && x.recoveryActionId == y.recoveryActionId && x.recoveryEnd == y.recoveryEnd, "same shared character state");
        }
        require(java.util.Arrays.equals(a.terrain(), b.terrain()), "same explored map");
        require(java.util.Arrays.equals(a.teamFov(), b.teamFov()), "same team visibility");
    }
    public static void main(String[] args) throws Exception {
        int eaterSlot = args.length == 0 ? 0 : Integer.parseInt(args[0]);
        int otherSlot = 1 - eaterSlot;
        boolean haste = args.length > 1 && "haste".equals(args[1]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                Files.createTempDirectory("tpd-coop-sync-"), "0.3.2fix1", 1006);
        try (CoopGeneratedRun run = CoopGeneratedRun.start(123456789L, HeroClass.WARRIOR, HeroClass.MAGE)) {
            Hero eater = run.party.heroes()[eaterSlot], other = run.party.heroes()[otherSlot];
            int firstCell = other.pos, secondCell = -1;
            if (haste) {
                RingOfHaste ring = new RingOfHaste();
                ring.level(12);
                other.belongings.ring = ring;
                ring.activate(other);
                for (int delta : PathFinder.NEIGHBOURS8) {
                    int c = firstCell + delta;
                    if (run.floor.insideMap(c) && run.floor.passable[c] && !run.floor.pit[c]
                            && run.floor.traps.get(c) == null && Actor.findChar(c) == null
                            && run.floor.getTransition(c) == null) {
                        secondCell = c;
                        break;
                    }
                }
                require(secondCell >= 0, "two safe walkable cells for haste test");
            }
            CoopFloorDriver driver = run.driver;
            CoopWorldJournal journal = driver.journal();
            require(run.party.inputs().mode() == Mode.EXPLORATION, "safe generated entrance");
            eater.buff(Hunger.class).affectHunger(-120f);
            other.buff(Hunger.class).affectHunger(-120f);
            int priorFoodEaten = Statistics.foodEaten;
            CoopViewReplica[] clients = {new CoopViewReplica(0), new CoopViewReplica(1)};
            for (int i = 0; i < 2; i++) clients[i].reset(journal.snapshot(i));
            sameWorld(clients[0].frame(), clients[1].frame());

            long[] sequences = {0,0};
            // If the companion is eating, resolve the primary's earlier equal-time opportunity first.
            int otherEvents = 0;
            while (driver.due() != eater) {
                require(++otherEvents < 12, "bounded prelude");
                if (driver.due() == other) require(run.party.inputs().submit(otherSlot, ++sequences[otherSlot],
                        run.party.inputs().epoch(), Kind.WAIT, -1), "other prelude wait");
                require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "prelude");
            }
            float start = Actor.absoluteTime() + eater.cooldown();
            long before = journal.snapshot(eaterSlot).revision;
            long epoch = run.party.inputs().epoch();
            require(run.party.inputs().submit(eaterSlot, ++sequences[eaterSlot], epoch, Kind.EAT_RATION, -1), "submit ration");
            require(!run.party.inputs().submit(eaterSlot, sequences[eaterSlot], epoch, Kind.EAT_RATION, -1), "duplicate input ignored");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native eating");
            Frame eating = journal.snapshot(eaterSlot), partner = journal.snapshot(otherSlot);
            sameWorld(eating, partner);
            require(eating.revision == before + 1 && eating.event.kind == Kind.EAT_RATION, "native ration event exactly once");
            long actionId = eating.event.actionId;
            require(eating.player(eaterSlot).recoveryActionId == actionId
                    && Math.abs(eating.player(eaterSlot).recoveryEnd - start - Food.TIME_TO_EAT) < .001, "real three-unit recovery");
            require(eater.belongings.getItem(Food.class) == null && other.belongings.getItem(Food.class) != null
                    && !hasFood(eating) && hasFood(partner), "only eater inventory consumed and projected");
            require(eater.buff(Hunger.class).hunger() < 120 && other.buff(Hunger.class).hunger() >= 120,
                    "only eating player's hunger satisfied");
            require(Statistics.foodEaten == priorFoodEaten + 1, "one native consumption effect");
            // Freeze transport while recovery is active. No game time or food changes.
            run.party.inputs().setConnected(otherSlot, false);
            require(driver.advanceOne() == CoopFloorDriver.Result.PAUSED && journal.snapshot(eaterSlot).paused
                    && Actor.absoluteTime() == start, "network pause does not advance virtual time");
            run.party.inputs().setConnected(otherSlot, true);
            clients[otherSlot].reset(journal.snapshot(otherSlot));
            require(clients[otherSlot].frame().player(eaterSlot).recoveryActionId == actionId, "reconnect retains unfinished recovery");
            require(!run.party.inputs().submit(otherSlot, ++sequences[otherSlot], epoch, Kind.WAIT, -1), "stale epoch rejected");

            int intervening = 0, nativeWorld = 0;
            boolean complete = false;
            for (int i = 0; i < 200 && !complete; i++) {
                Actor due = driver.due();
                require(due != null, "active scheduler");
                if (due == other) {
                    require(driver.advanceOne() == CoopFloorDriver.Result.NEED_INPUT, "other player's manual consent required");
                    require(run.party.inputs().submit(otherSlot, ++sequences[otherSlot],
                            run.party.inputs().epoch(), haste ? Kind.CELL : Kind.WAIT,
                            haste ? (other.pos == firstCell ? secondCell : firstCell) : -1), "partner independent action");
                    intervening++;
                } else if (due != eater) nativeWorld++;
                require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native event during recovery");
                Frame last = journal.snapshot(eaterSlot);
                if (due == eater) {
                    require(last.event.type == EventType.RECOVERY_COMPLETE && last.event.actionId == actionId,
                            "finish reports same action without spending/consuming again");
                    complete = true;
                } else require(last.player(eaterSlot).recoveryActionId == actionId, "recovery stays live");
            }
            require(complete && intervening >= (haste ? 15 : eaterSlot == 0 ? 3 : 2) && nativeWorld > 0,
                    "partner and original NPC/buff actors progress during recovery");
            require(Statistics.foodEaten == priorFoodEaten + 1 && eater.belongings.getItem(Food.class) == null,
                    "no repeated eating when recovery completes");
            if (!haste) require(Math.abs(eater.cooldown()) < .001f,
                    "same-time teammate tie order does not add an extra post-meal wait");
            List<Frame> delayed = journal.after(eaterSlot, clients[eaterSlot].frame().revision);
            if (delayed == null) {
                require(haste, "only long haste burst exceeds retained window");
                clients[eaterSlot].reset(journal.snapshot(eaterSlot));
            } else {
                require(delayed.size() > 2, "retained ordered history");
                require(clients[eaterSlot].accept(delayed.get(1)) == CoopViewReplica.Apply.GAP, "out of order detected");
                for (Frame f : delayed) require(clients[eaterSlot].accept(f) == CoopViewReplica.Apply.ACCEPTED, "ordered catchup");
                require(clients[eaterSlot].accept(delayed.get(0)) == CoopViewReplica.Apply.DUPLICATE, "stale duplicate ignored");
            }
            List<Frame> partnerFrames = journal.after(otherSlot, clients[otherSlot].frame().revision);
            if (partnerFrames == null) clients[otherSlot].reset(journal.snapshot(otherSlot));
            else for (Frame f : partnerFrames)
                require(clients[otherSlot].accept(f) == CoopViewReplica.Apply.ACCEPTED, "partner catchup");
            if (haste) require(journal.after(eaterSlot, 0) == null, "bounded history requires full resync");
            sameWorld(clients[0].frame(), clients[1].frame());
            require(clients[eaterSlot].frame().player(eaterSlot).recoveryActionId == 0, "finished recovery in both replicas");
            int[] terrain = clients[eaterSlot].frame().terrain();
            terrain[0] = 999999;
            require(clients[eaterSlot].frame().terrain()[0] != 999999, "immutable published map");
            System.out.printf("PASS native eater=%d virtual=%.2f->%.2f independent partner actions=%d native world events=%d revision=%d%n",
                    eaterSlot, start, Actor.absoluteTime(), intervening, nativeWorld, clients[eaterSlot].frame().revision);
        }
    }

    /**
     * Original physical equipment and buff scaling through actual player input.
     * Test-only safe positions and generous target HP isolate the clock, not
     * combat balance. Never set an actor's cooldown or replace its spend method.
     */
    public static final class FractionalClock {
        static final float EPS=.0002f;
        static boolean walking(String mode){return "haste".equals(mode)||"armor".equals(mode);}
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife missile(Hero owner){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife item=
                    owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife.class);
            require(item!=null&&item.quantity()>0,"actual private physical missile stack");return item;
        }
        static float next(Actor a){return Actor.absoluteTime()+a.cooldown();}
        static void close(float a,float b,String what){require(Math.abs(a-b)<EPS,what+" expected="+b+" actual="+a);}
        static void exactly(float a,float b,String what){require(Float.floatToIntBits(a)==Float.floatToIntBits(b),what+" expected="+b+" actual="+a);}
        static boolean open(CoopGeneratedRun r,int c){
            return r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&r.floor.heaps.get(c)==null&&r.floor.plants.get(c)==null
                    &&r.floor.getTransition(c)==null&&Actor.findChar(c)==null;
        }
        static int setup(CoopGeneratedRun r,int seat,String mode){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);
            for(Hero owner:r.party.heroes()){owner.HP=owner.HT=1000;owner.buff(Hunger.class).level=0;}
            if("haste".equals(mode)){
                RingOfHaste ring=new RingOfHaste();ring.level(12);ring.identify();
                require(ring.collect(h.belongings.backpack),"physical high haste ring");
                CoopEquipmentSmoke.equip(r,h,ring,4);
            }else if("armor".equals(mode)){
                com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor armor=
                        new com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor();
                armor.identify(false);h.STR=armor.STRReq()-2;
                require(armor.collect(h.belongings.backpack),"physical overweight original plate armor");
                CoopEquipmentSmoke.equip(r,h,armor,CoopEquipment.ARMOR);
                require(h.belongings.armor==armor&&armor.STRReq()-h.STR()==2,"actual two-point armor strength deficit");
            }else if("missile".equals(mode)){
                com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror ring=
                        new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror();
                ring.level(0);ring.cursed=true;ring.identify(false);
                require(ring.collect(h.belongings.backpack),"physical cursed original Furor ring");
                CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.MISC);
                require(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.attackSpeedMultiplier(h)<1f
                        &&com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.attackSpeedMultiplier(p)==1f,"real cursed attack speed penalty applies only to wearer");
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife knife=
                        new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife();
                knife.identify(false);knife.quantity(40);
                require(knife.collect(h.belongings.backpack),"physical missile fixture for real ranged timings");
            }else{
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon weapon=
                        "overweight".equals(mode)?new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword():
                        new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves();
                weapon.identify();
                h.STR="overweight".equals(mode)?weapon.STRReq()-2:weapon.STRReq();
                require(weapon.collect(h.belongings.backpack),"physical original weapon");
                CoopEquipmentSmoke.equip(r,h,weapon,1);
                require(h.belongings.weapon==weapon&&weapon.effectiveEncumbrance(h)==("overweight".equals(mode)?2:0),"actual equipped weapon weight");
            }
            for(int i=0;r.driver.recovery(0)!=null||r.driver.recovery(1)!=null;i++){
                require(i<100,"original physical equip recovery");CoopWandAreaSmoke.next(r);
            }
            int a=-1,w=r.floor.width();
            for(int c=0;c<r.floor.length();c++)if(c%w>1&&c%w<w-3&&open(r,c)&&open(r,c+1)&&open(r,c-1)&&open(r,c+w)){
                a=c;break;
            }
            require(a>=0,"real safe generated room geometry");
            CoopFirstShopSmoke.moveFixture(r,h,a);CoopFirstShopSmoke.moveFixture(r,p,a-1);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=CoopWandAreaSmoke.rat(r,a+w,1000,1000);
            rat.defenseSkill=0; // only a controlled stationary target, enemy native actor still takes opportunities
            if("quarter".equals(mode))com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(h,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed.class,40f);
            r.party.refreshVision();
            require(r.party.inputs().mode()==Mode.COMBAT,"visible actual native hostile puts both in combat");
            require(Dungeon.hero==r.party.heroes()[0],"fixed global hero");
            return rat.id();
        }
        static float cost(Hero h,String mode){
            if("haste".equals(mode)){
                float c=1f/h.speed();
                require(c>0&&c<.15f&&Math.abs(c*4-Math.round(c*4))>.01f,"real non-quarter RingOfHaste movement cost "+c);
                return c;
            }
            if("armor".equals(mode)){
                float c=1f/h.speed();close(c,1.44f,"original 2-point plate armor movement encumbrance");return c;
            }
            if("missile".equals(mode)){
                float c=missile(h).delayFactor(h)/h.attackSpeedMultiplier(false);
                require(c>1f&&Math.abs(c*4-Math.round(c*4))>.01f,"native cursed Furor non-quarter missile delay "+c);
                return c;
            }
            float nativeDelay=h.peekAttackDelay();
            if("overweight".equals(mode)){close(nativeDelay,1.44f,"actual strength deficit 2 attack factor");return 1.44f;}
            close(nativeDelay,.5f,"native gloves attack factor");
            if("quarter".equals(mode)){
                require(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed.class)!=null,"real personal speed buff");
                return .25f;
            }
            return .5f;
        }
        static void sameWire(CoopGeneratedRun r){
            Frame a=r.driver.journal().snapshot(0),b=r.driver.journal().snapshot(1);sameWorld(a,b);
            com.badlogic.gdx.utils.JsonReader parser=new com.badlogic.gdx.utils.JsonReader();
            for(int view=0;view<2;view++){
                Frame f=view==0?a:b;
                com.badlogic.gdx.utils.JsonValue wire=parser.parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,false,r.party.inputs().lastSequence(view)));
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(wire,view);
                exactly(wire.getFloat("time"),f.time,"native wire float event timestamp");
                exactly(wire.getFloat("decisionTime"),f.decisionTime,"native wire float decision timestamp");
                require(wire.getInt("dueSlot")==f.dueSlot,"same native due seat");
                for(int slot=0;slot<2;slot++){
                    for(com.badlogic.gdx.utils.JsonValue e:wire.get("entities"))if(e.getInt("slot",-1)==slot){
                        exactly(e.getFloat("nextTime"),f.player(slot).nextTime,"native wire exact fractional time for both seats");
                        if(!e.get("recoveryKind").isNull())require(f.dueSlot!=slot,"automatic scheduled recovery must not advertise input");
                    }
                }
            }
        }
        static void step(CoopGeneratedRun r,Kind kind,int target){
            Actor due=r.driver.due();require(due==Actor.earliestScheduledActor(),"actual scheduler earliest actor");
            if(kind!=null){
                require(due instanceof Hero,"original Hero input");
                int slot=r.party.slotOf((Hero)due);
                require(r.driver.recovery(slot)==null,"not input during recovery");
                CoopTransitionSmoke.submit(r,slot,kind,target);
            }else require(!(due instanceof Hero)||r.driver.recovery(r.party.slotOf((Hero)due))!=null,"no unapproved artificial Hero work");
            require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual original scheduler advance");
            sameWire(r);
        }
        static float action(CoopGeneratedRun r,Hero h,int ratId,String mode){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            require(r.driver.due()==h&&r.party.inputs().mode()==Mode.COMBAT,"owner combat decision");
            float start=next(h),peerBefore=next(p),expected=cost(h,mode);
            int cell=h.pos;Kind kind=walking(mode)?Kind.CELL:"missile".equals(mode)?Kind.THROW_MISSILE:Kind.ATTACK;
            // The target stays in the generated room adjacent to both movement cells.
            int target=ratId;
            if(kind==Kind.CELL){
                Actor rat=Actor.findById(ratId);int a=((Char)rat).pos-r.floor.width();
                target=h.pos==a?a+1:a;
            }
            long actions=h.actionSpendCount(),peerActions=p.actionSpendCount();
            if(kind==Kind.THROW_MISSILE){
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife item=missile(h);
                int qty=item.quantity(),aim=((Char)Actor.findById(ratId)).pos,slot=r.party.slotOf(h);
                close(item.castDelay(h,aim),expected,"exact real occupied missile cast delay");
                require(r.party.inputs().submit(slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),kind,
                        CoopItemTransferSmoke.handle(r,h,item),aim),"actual private physical missile input");
                require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual original ranged scheduler action");
                require(missile(h).quantity()==qty-1&&r.driver.recovery(slot)!=null,"one real missile consumed and native fractional recovery");
                sameWire(r);
            }else step(r,kind,target);
            Frame f=r.driver.journal().snapshot(r.party.slotOf(h));
            require(f.event.kind==kind&&f.event.actorId==h.id()&&h.actionSpendCount()>actions
                    &&p.actionSpendCount()==peerActions,"one physical action only, no teammate operation");
            require(kind!=Kind.CELL||h.pos!=cell&&h.pos==target,"real actual movement");
            close(next(h)-start,expected,"native action duration");
            exactly(next(p),peerBefore,"other player's native debt did not advance");
            exactly(f.player(r.party.slotOf(h)).nextTime,next(h),"authoritative action nextTime");
            return expected;
        }
        static boolean decision(CoopGeneratedRun r,Actor actor){return actor instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)actor))==null;}
        static void reach(CoopGeneratedRun r,Hero h){
            for(int i=0;i<500;i++){
                Actor actor=r.driver.due();
                if(actor==h&&decision(r,actor))return;
                step(r,decision(r,actor)?Kind.WAIT:null,-1);
            }
            throw new AssertionError("native owner decision");
        }
        static void window(CoopGeneratedRun r,Hero h,int target,String mode){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            reach(r,p);
            float start=next(p);step(r,Kind.WAIT,-1);
            float until=next(p);close(until-start,1,"real ordinary peer wait is one turn");
            int count=0,world=0;
            for(int i=0;i<600;i++){
                Actor actor=r.driver.due();
                if(actor==p&&decision(r,actor))break;
                require(next(actor)<=until+EPS,"no actor past the next manual peer opportunity");
                if(actor==h&&decision(r,actor)){action(r,h,target,mode);count++;}
                else {step(r,null,-1);world++;}
                require(i<599,"finite native interval");
            }
            require(r.driver.due()==p&&decision(r,p),"scheduled slower peer is never skipped");
            if("quarter".equals(mode))require(count>=3&&count<=5,"roughly four quarter actions in one real peer turn "+count);
            else if("half".equals(mode))require(count>=1&&count<=3,"roughly two half actions in one real peer turn "+count);
            else if("haste".equals(mode))require(count>=6,"several high-haste native steps per peer turn "+count);
            else require(count<=1,"slow native weapon, cursed missile or heavy armor cannot skip the earlier native peer opportunity");
            require(world>0,"actual native Rat/buff world events interleave");
            System.out.println("PASS native combat clock mode="+mode+" owner="+r.party.slotOf(h)+" actions during one peer turn="+count+" original world events="+world);
        }
        static void save(CoopGeneratedRun r,int seat,String mode,int rat,String path)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            reach(r,h);float c=action(r,h,rat,mode);
            System.out.println("ACTUAL native mode="+mode+" seat="+seat+" exact formula="+c+" committed debt="+h.cooldown());
            com.watabou.utils.Bundle b=r.checkpoint(),proof=new com.watabou.utils.Bundle();
            proof.put("time",Actor.absoluteTime());proof.put("owner",next(h));proof.put("peer",next(p));
            proof.put("ownerDebt",h.cooldown());proof.put("peerDebt",p.cooldown());proof.put("cost",c);
            proof.put("rat",rat);proof.put("nextActor",r.driver.due().id());proof.put("cell",h.pos);proof.put("heroId",h.id());
            b.put("fractionalProof",proof);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){store.write(b);}
        }
        static void finishFractionalRecovery(CoopGeneratedRun r,int seat,long actionId){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int mateActions=0;
            for(int i=0;i<600;i++){
                Actor actor=r.driver.due();
                if(actor==h&&r.driver.recovery(seat)!=null){
                    require(r.driver.journal().snapshot(0).dueSlot!=seat&&r.driver.journal().snapshot(1).dueSlot!=seat,
                            "scheduled fractional native recovery cannot advertise a manual turn");
                }
                boolean manual=decision(r,actor);
                require(!manual||actor==p,"owner cannot take another action before recovery");
                step(r,manual?Kind.WAIT:null,-1);
                if(manual)mateActions++;
                if(r.driver.recovery(seat)==null){
                    Frame f=r.driver.journal().snapshot(seat);
                    require(f.event.type==EventType.RECOVERY_COMPLETE&&f.event.actionId==actionId&&mateActions>=1,
                            "actual fractional recovery completes only once while mate acts");
                    return;
                }
            }
            throw new AssertionError("bounded fractional native food recovery");
        }
        static void recoveryWrite(CoopGeneratedRun r,int seat,String path)throws Exception{
            Hero h=r.party.heroes()[seat];
            reach(r,h);float start=next(h);require(h.belongings.getItem(Food.class)!=null,"physical ration");
            step(r,Kind.EAT_RATION,-1);
            Frame f=r.driver.journal().snapshot(seat);
            long actionId=f.event.actionId;
            require(r.driver.recovery(seat)!=null&&f.player(seat).recoveryKind==Kind.EAT_RATION,"actual multi-turn recovery");
            close(next(h)-start,1.5f,"native speed-scaled three-turn food recovery");
            close(f.player(seat).recoveryEnd-start,1.5f,"same actual fractional projected recovery");
            require(h.belongings.getItem(Food.class)==null,"native single physical food consumed");
            com.watabou.utils.Bundle b=r.checkpoint(),proof=new com.watabou.utils.Bundle();
            proof.put("recoveryAction",actionId);proof.put("time",Actor.absoluteTime());proof.put("owner",next(h));
            proof.put("debt",h.cooldown());
            b.put("fractionalProof",proof);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){store.write(b);}
            finishFractionalRecovery(r,seat,actionId);
            System.out.println("PASS real native 1.5 turn Speed food recovery seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],phase=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-fraction-"),"0.3.2fix1",1006);
            if("write".equals(phase)){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int rat=setup(r,seat,mode);save(r,seat,mode,rat,path);
                    window(r,r.party.heroes()[seat],rat,mode);
                    if("quarter".equals(mode))recoveryWrite(r,seat,path+"-recovery");
                }
            }else{
                com.watabou.utils.Bundle b;
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get("recovery-read".equals(phase)?path+"-recovery":path))){b=store.read();}
                com.watabou.utils.Bundle proof=b.getBundle("fractionalProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                    for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    if("recovery-read".equals(phase)){
                        exactly(Actor.absoluteTime(),proof.getFloat("time"),"fresh JVM native recovery timestamp");
                        exactly(next(h),proof.getFloat("owner"),"fresh JVM fractional recovery finish time");
                        exactly(h.cooldown(),proof.getFloat("debt"),"fresh JVM fractional recovery debt");
                        require(r.driver.recovery(seat)!=null&&r.driver.recovery(seat).actionId==proof.getLong("recoveryAction")
                                &&h.belongings.getItem(Food.class)==null,"persist original one-time native recovery and spent ration");
                        sameWire(r);finishFractionalRecovery(r,seat,proof.getLong("recoveryAction"));
                        System.out.println("PASS fresh JVM exact 1.5 turn food recovery and truthful due seat="+seat);return;
                    }
                    exactly(Actor.absoluteTime(),proof.getFloat("time"),"fresh JVM absolute clock");
                    exactly(next(h),proof.getFloat("owner"),"fresh JVM owner absolute fractional next time");
                    exactly(next(p),proof.getFloat("peer"),"fresh JVM teammate next time");
                    exactly(h.cooldown(),proof.getFloat("ownerDebt"),"fresh JVM exact fractional debt");
                    exactly(p.cooldown(),proof.getFloat("peerDebt"),"fresh JVM teammate exact debt");
                    require(h.pos==proof.getInt("cell")&&h.id()==proof.getInt("heroId")&&r.driver.due().id()==proof.getInt("nextActor")
                            &&Actor.findById(proof.getInt("rat"))!=null,"fresh JVM native IDs and earliest scheduled actor");
                    exactly(cost(h,mode),proof.getFloat("cost"),"native equipment and buff restored");
                    sameWire(r);window(r,h,proof.getInt("rat"),mode);
                    System.out.println("PASS fresh JVM exact native fractional debt mode="+mode+" seat="+seat);
                }
            }
        }
    }
    /** A real Speed+Gloves quarter-turn actor with the physical original
     * hourglass. Hold-clock is a sustained personal input, never a shared tick. */
    public static final class MixedFractionalClock {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass> GLASS=
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.timeFreeze> FREEZE=
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.timeFreeze.class;
        private static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass(Hero h){
            return h.belongings.getItem(GLASS);
        }
        private static float remaining(Hero h){return h.buff(FREEZE).remainingTurns();}
        private static void control(CoopGeneratedRun r,Hero h,Kind kind,int cell,int amount){
            FractionalClock.reach(r,h);
            int slot=r.party.slotOf(h);
            require(r.party.inputs().submit(slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),kind,cell,amount),"actual native command "+kind);
            require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native command committed "+kind);
            require(r.driver.journal().snapshot(slot).event.kind==kind,"matching native command receipt "+kind);
            FractionalClock.sameWire(r);
        }
        private static void standby(CoopGeneratedRun r,Hero owner,boolean on){
            int slot=r.party.slotOf(owner);
            require(r.party.inputs().submit(slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),
                    on?Kind.STANDBY_ON:Kind.STANDBY_OFF,-1,0),"independent long-press clock "+on);
            require(r.party.inputs().standby(slot)==on,"only real personal standby command");
        }
        private static void frozenMove(CoopGeneratedRun r,Hero h,int rat){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            FractionalClock.reach(r,h);
            float own=FractionalClock.next(h),other=FractionalClock.next(p),before=remaining(h),now=Actor.absoluteTime();
            long peerCount=p.actionSpendCount(),count=h.actionSpendCount();
            require(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline.class)!=null
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed.class)!=null
                    &&1f/(2f*h.speed())==.25f,"actual original Adrenaline+Speed quarter movement");
            int base=((Char)Actor.findById(rat)).pos-r.floor.width(),target=h.pos==base?base+1:base;
            control(r,h,Kind.CELL,target,0);
            require(h.pos==target,"native actual frozen movement");
            FractionalClock.exactly(FractionalClock.next(h),own,"native freeze consumes no owner scheduler debt");
            FractionalClock.exactly(FractionalClock.next(p),other,"native freeze does not move partner debt");
            FractionalClock.exactly(Actor.absoluteTime(),now,"world clock stays frozen for actual quarter move");
            FractionalClock.close(before-remaining(h),.25f,"original native freeze budget consumes exact quarter");
            require(h.actionSpendCount()==count+1&&p.actionSpendCount()==peerCount,"one real quarter move only");
        }
        private static void frozenFood(CoopGeneratedRun r,Hero h){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];FractionalClock.reach(r,h);
            float own=FractionalClock.next(h),other=FractionalClock.next(p),before=remaining(h);
            require(h.belongings.getItem(Food.class)!=null,"actual physical meal");
            control(r,h,Kind.EAT_RATION,-1,0);
            FractionalClock.close(before-remaining(h),1.5f,"native Speed food uses 1.5 frozen turns");
            FractionalClock.exactly(FractionalClock.next(h),own,"frozen native meal has no invented recovery debt");
            FractionalClock.exactly(FractionalClock.next(p),other,"partner does not spend the frozen meal");
            require(h.belongings.getItem(Food.class)==null&&r.driver.recovery(r.party.slotOf(h))==null,
                    "physical original food consumed once; no fake time-based recovery during freeze");
        }
        private static void frozenStandby(CoopGeneratedRun r,Hero h){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];FractionalClock.reach(r,h);
            float own=FractionalClock.next(h),other=FractionalClock.next(p),before=remaining(h);
            long peerCount=p.actionSpendCount();
            standby(r,h,true);
            require(!r.party.inputs().standby(r.party.slotOf(p)),"other player not pressed clock");
            require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"one actual personal automatic wait while time frozen");
            Frame event=r.driver.journal().snapshot(r.party.slotOf(h));
            require(event.event.kind==Kind.WAIT&&event.event.actorId==h.id(),"original one-seat native wait receipt");
            FractionalClock.close(before-remaining(h),1f,"held clock uses native fixed wait cost, not quarter attack rate");
            FractionalClock.exactly(FractionalClock.next(h),own,"time stop waits do not advance world's owner debt");
            FractionalClock.exactly(FractionalClock.next(p),other,"time stop waits do not advance peer");
            require(p.actionSpendCount()==peerCount,"not an implicit peer hold");
            standby(r,h,false);FractionalClock.sameWire(r);
        }
        private static void thawAndWait(CoopGeneratedRun r,int seat,int rat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            FractionalClock.reach(r,h);
            float own=FractionalClock.next(h),other=FractionalClock.next(p);
            // Native melee dispels timeFreeze before charging the attack;
            // preserving the original behavior means cancelling, not giving
            // extra free strikes while the other client is waiting.
            control(r,h,Kind.ATTACK,rat,0);
            require(h.buff(FREEZE)==null&&p.buff(FREEZE)==null,"native attack cancels the actual owner's time stop");
            FractionalClock.close(FractionalClock.next(h)-own,.25f,"native cancelling attack then pays exact quarter turn");
            FractionalClock.exactly(FractionalClock.next(p),other,"release does not advance partner");
            standby(r,p,true);require(!r.party.inputs().standby(seat),"only partner is holding wait");
            int waits=0,attacks=0;
            for(int i=0;i<500&&waits<2;i++){
                Actor due=r.driver.due();
                if(due==p&&FractionalClock.decision(r,due)){
                    float start=FractionalClock.next(p),currentOwner=FractionalClock.next(h);long count=h.actionSpendCount();
                    require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"synthesized real one-turn partner wait");
                    Frame e=r.driver.journal().snapshot(seat);
                    require(e.event.actorId==p.id()&&e.event.kind==Kind.WAIT&&h.actionSpendCount()==count,"held clock never moves/attacks another hero");
                    FractionalClock.close(FractionalClock.next(p)-start,1f,"original personal wait still exactly one tick");
                    FractionalClock.exactly(FractionalClock.next(h),currentOwner,"automatic wait never shifts fast combat owner deadline");
                    FractionalClock.sameWire(r);waits++;
                }else if(due==h&&FractionalClock.decision(r,due)){
                    FractionalClock.action(r,h,rat,"quarter");attacks++;
                }else FractionalClock.step(r,null,-1);
            }
            require(waits==2&&attacks>=3,"repeated personal standby interleaves multiple original quarter attacks, attacks="+attacks);
            standby(r,p,false);
            for(int i=0;i<300;i++){
                Actor due=r.driver.due();
                if(due==p&&FractionalClock.decision(r,due))break;
                if(due==h&&FractionalClock.decision(r,due))FractionalClock.action(r,h,rat,"quarter");
                else FractionalClock.step(r,null,-1);
            }
            require(r.driver.due()==p&&FractionalClock.decision(r,p),"actual manual peer becomes due");
            float before=Actor.absoluteTime(),debt=FractionalClock.next(p);long count=p.actionSpendCount();
            require(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT,"release must not synthesize another wait");
            require(p.actionSpendCount()==count,"released clock creates no additional action");
            FractionalClock.exactly(Actor.absoluteTime(),before,"no virtual time while awaiting input");
            FractionalClock.exactly(FractionalClock.next(p),debt,"no invisible actor debt while awaiting input");
            control(r,p,Kind.WAIT,-1,0);
            FractionalClock.close(FractionalClock.next(p)-debt,1f,"short press is one real personal wait");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String phase=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mixed-fraction-"),"0.3.2fix1",1006);
            if("write".equals(phase)){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    int rat=FractionalClock.setup(r,seat,"quarter");
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(h,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline.class,40f);
                    com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass item=
                            new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass();
                    item.upgrade(2);item.identify(false);item.fillBattleCharge();
                    require(item.collect(h.belongings.backpack),"physical original hourglass fixture");
                    CoopEquipmentSmoke.equip(r,h,item,CoopEquipment.ARTIFACT);
                    FractionalClock.reach(r,h);
                    float before=FractionalClock.next(h),other=FractionalClock.next(p);
                    control(r,h,Kind.HOURGLASS_FREEZE,CoopItemTransferSmoke.handle(r,h,item),0);
                    FractionalClock.exactly(FractionalClock.next(h),before,"freeze activation is native zero-time");
                    FractionalClock.exactly(FractionalClock.next(p),other,"freeze activation never advances partner");
                    require(h.buff(FREEZE)!=null&&p.buff(FREEZE)==null,"only actual artifact owner time-frozen");
                    frozenMove(r,h,rat);frozenFood(r,h);frozenStandby(r,h);
                    com.watabou.utils.Bundle root=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    proof.put("rat",rat);proof.put("time",Actor.absoluteTime());proof.put("owner",FractionalClock.next(h));
                    proof.put("peer",FractionalClock.next(p));proof.put("remaining",remaining(h));
                    proof.put("charge",item.coopCharge());proof.put("ownerId",h.id());root.put("mixedFraction",proof);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                                new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){store.write(root);}
                    thawAndWait(r,seat,rat);
                }
            }else{
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                            new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){
                    com.watabou.utils.Bundle root=store.read(),proof=root.getBundle("mixedFraction");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        FractionalClock.exactly(Actor.absoluteTime(),proof.getFloat("time"),"fresh JVM exact frozen world clock");
                        FractionalClock.exactly(FractionalClock.next(h),proof.getFloat("owner"),"fresh JVM frozen owner clock");
                        FractionalClock.exactly(FractionalClock.next(p),proof.getFloat("peer"),"fresh JVM partner clock");
                        FractionalClock.exactly(remaining(h),proof.getFloat("remaining"),"fresh JVM exact original freeze budget");
                        require(glass(h).coopCharge()==proof.getInt("charge")&&h.belongings.getItem(Food.class)==null
                                &&p.buff(FREEZE)==null&&!r.party.inputs().standby(0)&&!r.party.inputs().standby(1),
                                "fresh JVM native artifact/resource state, no replay of old automation");
                        frozenMove(r,h,proof.getInt("rat"));thawAndWait(r,seat,proof.getInt("rat"));
                    }
                }
            }
            System.out.println("PASS native quarter move + attack cancels freeze + frozen 1.5 food + independent short/held wait + fresh artifact state seat="+seat+" "+phase);
        }
    }

    /** Actual staggered native deadlines after an item action. Safe exploration
     * may reach a common walk pace only after each seat commits a real ordinary
     * action. It must not require the two pre-action clocks to be equal. */
    public static final class ExplorationPhaseSmoke {
        private static void ordinary(CoopGeneratedRun r,Hero h,int target){
            int slot=r.party.slotOf(h);long count=h.actionSpendCount();
            require(r.driver.due()==h&&r.driver.recovery(slot)==null,"actual exploration hero opportunity");
            FractionalClock.step(r,Kind.CELL,target);
            require(h.pos==target&&h.actionSpendCount()==count+1,"one real original movement");
        }
        private static void settle(CoopGeneratedRun r){
            for(int i=0;i<400;i++){
                Hero[] h=r.party.heroes();
                if(r.driver.recovery(0)==null&&r.driver.recovery(1)==null
                        &&FractionalClock.next(h[0])==FractionalClock.next(h[1]))return;
                Actor due=r.driver.due();
                FractionalClock.step(r,FractionalClock.decision(r,due)?Kind.WAIT:null,-1);
            }
            throw new AssertionError("real setup equipment/wait recovery settles");
        }
        private static int fastTarget(CoopGeneratedRun r,Hero h,int center){
            return h.pos==center?center+1:center;
        }
        private static void aligned(CoopGeneratedRun r,Hero fast,Hero slow,float lowerBound,long fastCount,long slowCount){
            float f=FractionalClock.next(fast),p=FractionalClock.next(slow);
            require(r.party.inputs().mode()==Mode.EXPLORATION,"both actual ordinary moves safely exploring");
            FractionalClock.exactly(f,p,"different native starting phases must converge after two real ordinary actions");
            require(f>=lowerBound&&fast.actionSpendCount()==fastCount&&slow.actionSpendCount()==slowCount,
                    "alignment only postpones, no fictitious native action or refunded debt");
            FractionalClock.sameWire(r);
        }
        private static void combatAgain(CoopGeneratedRun r,Hero fast,int center){
            int pos=center+r.floor.width();
            require(Actor.findChar(pos)==null,"actual combat fixture empty monster cell");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=CoopWandAreaSmoke.rat(r,pos,1000,1000);
            r.party.refreshVision();
            require(r.party.inputs().mode()==Mode.COMBAT,"new actual visible threat changes mode");
            // Both initial deadlines are aligned. If the fast hero has the
            // earlier ID at this tie, actually make its native fast move
            // before the peer's next WAIT; FractionalClock.reach would instead
            // spend a standard 1-tick WAIT and conceal the native haste.
            Hero slow=r.party.heroes()[1-r.party.slotOf(fast)];
            for(int i=0;i<200&&!(r.driver.due()==slow&&FractionalClock.decision(r,slow));i++){
                Actor due=r.driver.due();
                if(due==fast&&FractionalClock.decision(r,due))FractionalClock.action(r,fast,rat.id(),"haste");
                else FractionalClock.step(r,null,-1);
            }
            require(r.driver.due()==slow&&FractionalClock.decision(r,slow),"real combat slow peer opportunity");
            FractionalClock.window(r,fast,rat.id(),"haste");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String stage=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-exploration-phase-"),"0.3.2fix1",1006);
            if("write".equals(stage)){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    Hero fast=r.party.heroes()[seat],slow=r.party.heroes()[1-seat];
                    CoopTransitionSmoke.clearThreats(r);
                    RingOfHaste ring=new RingOfHaste();ring.level(12);ring.identify(false);
                    require(ring.collect(fast.belongings.backpack),"physical original high haste ring");
                    CoopEquipmentSmoke.equip(r,fast,ring,CoopEquipment.MISC);settle(r);
                    int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                    CoopFirstShopSmoke.moveFixture(r,fast,center);CoopFirstShopSmoke.moveFixture(r,slow,center+w);
                    r.party.refreshVision();
                    require(r.party.inputs().mode()==Mode.EXPLORATION&&fast.speed()>8f&&slow.speed()==1f,"actual safe room and native different move rates");
                    // If the fast seat has the earlier deterministic ID, it
                    // takes its ordinary movement before the slower item action.
                    for(int i=0;i<100&&r.driver.due()!=slow;i++){
                        Actor due=r.driver.due();
                        if(due==fast&&FractionalClock.decision(r,due))ordinary(r,fast,fastTarget(r,fast,center));
                        else FractionalClock.step(r,null,-1);
                    }
                    require(r.driver.due()==slow,"native slow inventory opportunity");
                    Food food=slow.belongings.getItem(Food.class);require(food!=null,"real physical drop item");
                    float dropStart=FractionalClock.next(slow);
                    require(r.party.inputs().submit(1-seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),
                            Kind.DROP_ITEM,CoopItemTransferSmoke.handle(r,slow,food),1),"original drop command");
                    require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native slow drop");
                    FractionalClock.close(FractionalClock.next(slow)-dropStart,1f,"original drop spends one turn");
                    require(slow.belongings.getItem(Food.class)==null,"physical item actually dropped");
                    int moves=0;
                    for(int i=0;i<200&&r.driver.due()!=slow;i++){
                        Actor due=r.driver.due();
                        if(due==fast&&FractionalClock.decision(r,due)){
                            ordinary(r,fast,fastTarget(r,fast,center));moves++;
                        }else FractionalClock.step(r,null,-1);
                    }
                    require(r.driver.due()==slow&&moves>=2&&FractionalClock.next(fast)>FractionalClock.next(slow),
                            "actual native drop separated the two scheduled phases, moves="+moves);
                    float f=FractionalClock.next(fast),p=FractionalClock.next(slow);
                    com.watabou.utils.Bundle root=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                    proof.put("fast",f);proof.put("slow",p);proof.put("time",Actor.absoluteTime());proof.put("center",center);
                    proof.put("fastId",fast.id());proof.put("slowId",slow.id());root.put("phaseProof",proof);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                                new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){store.write(root);}
                    long fc=fast.actionSpendCount(),sc=slow.actionSpendCount();
                    ordinary(r,slow,center+w+1);
                    aligned(r,fast,slow,Math.max(f,p+1),fc,sc+1);
                    combatAgain(r,fast,center);
                }
            }else{
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                            new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){
                    com.watabou.utils.Bundle root=store.read(),proof=root.getBundle("phaseProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero fast=r.party.heroes()[seat],slow=r.party.heroes()[1-seat];int center=proof.getInt("center"),w=r.floor.width();
                        FractionalClock.exactly(FractionalClock.next(fast),proof.getFloat("fast"),"fresh JVM original staggered fast debt");
                        FractionalClock.exactly(FractionalClock.next(slow),proof.getFloat("slow"),"fresh JVM original staggered slow debt");
                        FractionalClock.exactly(Actor.absoluteTime(),proof.getFloat("time"),"fresh JVM original virtual time");
                        require(r.driver.due()==slow&&fast.id()==proof.getInt("fastId")&&slow.id()==proof.getInt("slowId"),
                                "actual restored scheduling, not reset walk phase");
                        float p=FractionalClock.next(slow),f=FractionalClock.next(fast);
                        ordinary(r,slow,center+w+1);
                        FractionalClock.close(FractionalClock.next(slow)-p,1f,"first restored ordinary slow move pays native cost");
                        FractionalClock.exactly(FractionalClock.next(fast),f,"old pre-save pair must not align before new actual fast move");
                        FractionalClock.reach(r,fast);
                        long sc=slow.actionSpendCount();
                        Food food=fast.belongings.getItem(Food.class);require(food!=null,"physical private quickslot item");
                        float t=FractionalClock.next(fast),pt=FractionalClock.next(slow);
                        require(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),
                                Kind.SET_QUICK_SLOT,CoopItemTransferSmoke.handle(r,fast,food),5),"actual instant quickslot");
                        require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"instant quickslot action");
                        FractionalClock.exactly(FractionalClock.next(fast),t,"instant quickslot no fake movement time");
                        FractionalClock.exactly(FractionalClock.next(slow),pt,"instant quickslot cannot falsely pair");
                        require(r.driver.due()==fast&&r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,
                                r.party.inputs().epoch(),Kind.FOLLOW,-1,0),"actual personal safe follow");
                        long fc=fast.actionSpendCount();
                        require(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"native actual follow step or adjacent wait");
                        require(r.driver.journal().snapshot(seat).event.kind==Kind.FOLLOW&&r.party.inputs().follow(seat)
                                &&!r.party.inputs().follow(1-seat),"personal valid follow not forced on peer");
                        aligned(r,fast,slow,Math.max(t,pt),fc+1,sc);
                        require(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.CANCEL,-1,0),"cancel follow");
                        combatAgain(r,fast,center);
                    }
                }
            }
            System.out.println("PASS real staggered exploration phase convergence and restored safe follow/instant separation, then combat haste seat="+seat+" "+stage);
        }
    }

}
