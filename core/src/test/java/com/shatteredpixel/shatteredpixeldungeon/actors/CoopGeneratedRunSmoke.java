package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.watabou.utils.Random;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.watabou.utils.PathFinder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class CoopGeneratedRunSmoke {
    private static void require(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    public static void main(String[] args) throws Exception {
        Path assets = Paths.get(args.length > 0 ? args[0] : "core/src/main/assets");
        Path room = Files.createTempDirectory("tpd-coop-room-");
        CoopHeadlessRuntime.initialize(assets, room, "0.3.2fix1", 1006);
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 123456789L;
        HeroClass first = args.length > 2 ? HeroClass.valueOf(args[2]) : HeroClass.WARRIOR;
        HeroClass second = args.length > 3 ? HeroClass.valueOf(args[3]) : HeroClass.MAGE;
        try (CoopGeneratedRun run = CoopGeneratedRun.start(seed, first, second)) {
            Hero a = run.party.heroes()[0], b = run.party.heroes()[1];
            require(a.heroClass == first && b.heroClass == second, "selected original classes");
            require(a.belongings.weapon != null && b.belongings.weapon != null
                    && a.belongings.weapon != b.belongings.weapon, "independent weapons");
            require(a.belongings.getItem(VelvetPouch.class) != null && b.belongings.getItem(VelvetPouch.class) != null
                    && a.belongings.getItem(VelvetPouch.class) != b.belongings.getItem(VelvetPouch.class), "independent starting bags");
            require(Dungeon.LimitedDrops.VELVET_POUCH.count == 1, "one shared world drop quota");
            require(a.belongings.getItem(Food.class) != null && b.belongings.getItem(Food.class) != null
                    && a.belongings.getItem(Food.class) != b.belongings.getItem(Food.class), "independent food");
            require(a.quickSlots() != b.quickSlots() && a.quickSlots().getItem(0) != null
                    && b.quickSlots().getItem(0) != null && a.quickSlots().getItem(0) != b.quickSlots().getItem(0), "independent class quickslots");
            Item original = a.quickSlots().getItem(0);
            Item supply = b.belongings.getItem(Food.class);
            b.quickSlots().setSlot(0, supply);
            supply.detachAll(b.belongings.backpack);
            require(b.quickSlots().getItem(0) == null && a.quickSlots().getItem(0) == original, "detach clears only owning quickslot");
            require(a.belongings.getItem(Food.class) != null && b.belongings.getItem(Food.class) == null, "detach only owning backpack");
            require(run.floor.mobs.size() > 0 && run.floor.heaps.valueList().size() > 0, "generated original entities");
            require(Actor.findChar(a.pos) == a && Actor.findChar(b.pos) == b
                    && run.floor.adjacent(a.pos, b.pos), "one map, two real registered heroes");
            require(a.fieldOfView != b.fieldOfView && a.fieldOfView != run.floor.heroFOV, "personal visibility");

            int originalB = b.pos, dest = -1;
            for (int delta : PathFinder.NEIGHBOURS8) {
                int cell = b.pos + delta;
                if (run.floor.insideMap(cell) && run.floor.passable[cell] && !run.floor.pit[cell]
                        && run.floor.traps.get(cell) == null && run.floor.getTransition(cell) == null
                        && Actor.findChar(cell) == null && run.floor.heaps.get(cell) == null) { dest = cell; break; }
            }
            require(dest >= 0, "walkable companion destination");
            long[] seq = {0, 0};
            int events = 0, npcEvents = 0;
            boolean moved = false, primaryWait = false;
            for (int i = 0; i < 150; i++) {
                Actor due = run.driver.due();
                if (due == a || due == b) {
                    int slot = due == a ? 0 : 1;
                    Kind kind = due == b && !moved ? Kind.CELL : Kind.WAIT;
                    require(run.party.inputs().submit(slot, ++seq[slot], run.party.inputs().epoch(), kind,
                            kind == Kind.CELL ? dest : -1), "submit actual actor intent");
                    CoopFloorDriver.Result result = run.driver.advanceOne();
                    require(result == CoopFloorDriver.Result.ADVANCED, "native hero event: " + result);
                    if (due == a) primaryWait = true;
                    if (due == b) moved |= b.pos == dest;
                } else {
                    CoopFloorDriver.Result result = run.driver.advanceOne();
                    require(result == CoopFloorDriver.Result.ADVANCED, "native npc/buff event: " + result);
                    npcEvents++;
                }
                events++;
                if (primaryWait && moved && npcEvents > 2) break;
            }
            require(moved && primaryWait && npcEvents > 2 && originalB != b.pos, "native scheduled player and world events");
            require(Dungeon.hero == a, "no global hero swapping");
            // Exercise the exact headless grass-loot bug even for seeds without
            // high grass by the entrance. The loop is seeded, not probabilistic.
            Random.pushGenerator(90210L);
            try {
                for (int i = 0; i < 100 && run.floor.heaps.get(b.pos) == null; i++) {
                    Level.set(b.pos, Terrain.HIGH_GRASS);
                    HighGrass.trample(run.floor, b.pos);
                    require(run.floor.map[b.pos] == Terrain.GRASS, "real grass terrain mutation");
                }
                require(run.floor.heaps.get(b.pos) != null && run.floor.heaps.get(b.pos).autoExplored,
                        "native runtime grass loot without sprite, original exploration accounting");
            } finally {
                Random.popGenerator();
            }
            System.out.printf("PASS generated seed=%d %s/%s map=%dx%d mobs=%d heaps=%d events=%d npc/buff=%d%n",
                    seed, first, second, run.floor.width(), run.floor.height(),
                    run.floor.mobs.size(), run.floor.heaps.valueList().size(), events, npcEvents);
        }
        require(Dungeon.hero == null && CoopParty.active() == null, "room teardown");
    }
    /**
     * Real native base-class startup, with all unported class and KING
     * specialization entry points remaining closed in this candidate.
     */
    public static final class RatkingStarterSmoke {
        private static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent GROUP=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ROYAL_PRIVILEGE;
        private static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] MAPPED={
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEARTY_MEAL,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EMPOWERING_MEAL,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.CACHED_RATIONS,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NATURES_BOUNTY,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.STRENGTHENING_MEAL};
        public static HeroClass selected(int slot,int seat,boolean dual){return dual||slot==seat?HeroClass.RATKING:HeroClass.ROGUE;}
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff(Hero h){
            return (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)h.belongings.weapon;
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow bow(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.class);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows cloak(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows.class);
        }
        static int handle(CoopGeneratedRun r,Hero h,Item item){return CoopItemTransferSmoke.handle(r,h,item);}
        static void act(CoopGeneratedRun r,Hero h,Kind k,int id,int value,boolean ok){CoopEquipmentSmoke.act(r,h,k,id,value,ok);}
        static int cache(Hero h){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.CachedRationsDropped b=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.CachedRationsDropped.class);
            return b==null?0:(int)b.count();
        }
        static int berries(Hero h){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NatureBerriesDropped b=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NatureBerriesDropped.class);
            return b==null?0:(int)b.count();
        }
        static int items(Level f,Class<?> cls){
            int n=0;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:f.heaps.valueList())
                for(Item i:heap.items)if(i.getClass()==cls)n+=i.quantity();
            return n;
        }
        static int rationChests(Level f){
            int n=0;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:f.heaps.valueList())
                if(heap.type==com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.CHEST)
                    for(Item i:heap.items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.SupplyRation)n+=i.quantity();
            return n;
        }
        public static void verifyStarter(CoopGeneratedRun r,int seat,boolean dual){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            require(Dungeon.hero==r.party.heroes()[0]&&h.heroClass==HeroClass.RATKING
                    &&h.subClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.NONE,
                    "true native starter class and closed KING specialization");
            require(!CoopParty.portedSubclass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.KING)
                    &&!r.party.canChooseSubclass(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.KING),"native KING remains gated");
            for(Hero a:dual?r.party.heroes():new Hero[]{h}){
                require(a.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff
                        &&staff(a).wand() instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile
                        &&bow(a)!=null&&cloak(a)!=null&&a.belongings.artifact==cloak(a)
                        &&a.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor
                        &&a.belongings.armor.checkSeal()!=null,"native seal/staff/cloak/bow original physical starter");
                require(a.quickSlots().getItem(0)==bow(a)&&a.quickSlots().getItem(1)==cloak(a)&&a.quickSlots().getItem(2)==staff(a),
                        "exact native Rat King personal quickslot ordering");
                require(r.party.ownerOf(staff(a))==a&&r.party.ownerOf(cloak(a))==a&&r.party.ownerOf(bow(a))==a,"actual physical personal custody");
                require(a.buffs(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows.cloakRecharge.class).size()==1
                        &&a.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows.cloakRecharge.class).target==a
                        &&a.buff(com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.WarriorShield.class)!=null,
                        "native independent artifact and seal actors");
                int chargers=0;
                for(com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.Charger ch:a.buffs(com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.Charger.class))
                    if(ch.wand()==staff(a).wand()&&ch.target==a)chargers++;
                require(chargers==1,"native independently scheduled embedded staff charger");
            }
            require(cloak(h)!=cloak(p)&&h.quickSlots()!=p.quickSlots()&&h.belongings.armor!=p.belongings.armor,
                    "two actual independent gear instances, including duplicated original starter artifact");
            if(dual)require(staff(h)!=staff(p)&&bow(h)!=bow(p)&&h.belongings.armor.checkSeal()!=p.belongings.armor.checkSeal(),
                    "two complete independent original Rat King packages");
            require(Dungeon.LimitedDrops.VELVET_POUCH.count==1
                    &&!com.shatteredpixel.shatteredpixeldungeon.items.Generator.claimArtifact(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows.class),
                    "single shared original bag/artifact generation quota");
        }
        public static void prepare(CoopGeneratedRun r,int seat,boolean dual){
            verifyStarter(r,seat,dual);CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            while(h.lvl<4)h.earnExp(h.maxExp(),null);
            if(dual)while(p.lvl<4)p.earnExp(p.maxExp(),null);
            h.HP=Math.max(1,h.HT/4);p.HP=Math.max(1,p.HT/4);
            r.party.refreshVision();
        }
        static void train(CoopGeneratedRun r,Hero h,int ranks){
            int id=GROUP.ordinal()+1,budget=h.talentPointsAvailable(1);
            require(budget>=ranks,"real earned base talent budget");
            for(int n=0;n<ranks;n++)act(r,h,Kind.UPGRADE_TALENT,id,n,true);
            require(h.rawTalentPoints(GROUP)==ranks&&h.talentPointsAvailable(1)==budget-ranks,"native grouped lawful rank and point spending");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t:MAPPED)
                require(h.pointsInTalent(t)==ranks&&h.rawTalentPoints(t)==0,"native grouped derivation, not fabricated individually invested ranks "+t);
            act(r,h,Kind.UPGRADE_TALENT,id,0,false);
            act(r,h,Kind.UPGRADE_TALENT,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEARTY_MEAL.ordinal()+1,0,false);
        }
        static void meal(CoopGeneratedRun r,Hero h,Hero p,int rank){
            int before=h.HP,other=p.HP;
            Food ration=h.belongings.getItem(Food.class);
            require(ration!=null,"actual own starting ration");
            act(r,h,Kind.EAT_RATION,handle(r,h,ration),0,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower w=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower m=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower.class);
            require(h.HP==before+2+2*rank&&p.HP==other&&w!=null&&w.dmgBoost==1+rank&&w.left==3
                    &&m!=null&&m.dmgBoost==3&&m.left==1+rank,"three original personal native meal effects from one actual food consumption");
        }
        static void traverse(CoopGeneratedRun r,LevelTransition.Type type,int depth){
            CoopTransitionSmoke.clearThreats(r);
            LevelTransition t=CoopTransitionSmoke.stair(r.floor,type);
            CoopTransitionSmoke.place(r,t);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,t);
            require(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==depth,"actual shared native floor transition");
        }
        static void berry(CoopGeneratedRun r,Hero h,Hero p){
            int before=berries(h),other=berries(p),count=items(r.floor,com.shatteredpixel.shatteredpixeldungeon.items.food.Berry.class);
            Random.pushGenerator(91723L);
            try{
                for(int n=0;berries(h)==before&&n<600;n++){
                    Level.set(h.pos,Terrain.HIGH_GRASS);
                    HighGrass.trample(r.floor,h.pos);
                }
            }finally{Random.popGenerator();}
            require(berries(h)==before+1&&berries(p)==other
                    &&items(r.floor,com.shatteredpixel.shatteredpixeldungeon.items.food.Berry.class)==count+1,
                    "native personal Nature's Bounty RNG/physical berry and own counter");
        }
        static com.watabou.utils.Bundle exercise(CoopGeneratedRun r,int seat,boolean dual){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];prepare(r,seat,dual);
            if(!dual)act(r,p,Kind.UPGRADE_TALENT,GROUP.ordinal()+1,0,false);
            train(r,h,2);require(p.rawTalentPoints(GROUP)==0,"private group cannot affect other seat");
            meal(r,h,p,2);
            require(p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower.class)==null,"peer gets no free meal buffs");
            if(dual){train(r,p,1);meal(r,p,h,1);}
            // The original staff, bow and cloak independently use real authority actions.
            int ownC=cloak(h).coopCharge(),peerC=cloak(p).coopCharge();
            act(r,h,Kind.TOGGLE_CLOAK,handle(r,p,cloak(p)),0,false);
            act(r,h,Kind.TOGGLE_CLOAK,handle(r,h,cloak(h)),0,true);
            require(h.invisible>0&&p.invisible==0&&cloak(h).coopCloaked()&&!cloak(p).coopCloaked()&&cloak(p).coopCharge()==peerC,
                    "actual personal native cloak activation and foreign denial");
            act(r,h,Kind.TOGGLE_CLOAK,handle(r,h,cloak(h)),0,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=CoopFreemanContractSmoke.target(r,h);rat.HP=rat.HT=120;rat.defenseSkill=0;
            int charge=staff(h).wand().curCharges;
            act(r,h,Kind.ZAP_WAND,handle(r,h,staff(h)),rat.pos,true);
            require(staff(h).wand().curCharges==charge-1&&rat.HP<120
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower.class).left==1,
                    "real original embedded staff uses personal native two-roll empowered zap charge "+charge+"→"+staff(h).wand().curCharges+" hp="+rat.HP+" empower="+
                            h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower.class).left);
            int old=rat.HP;CoopHuntressSmoke.shoot(r,h,bow(h),rat.pos,true);
            require(rat.HP<old,"actual original Rat King personal Spirit Bow");
            traverse(r,LevelTransition.Type.REGULAR_EXIT,2);
            int expected=dual?2:1;
            require(cache(h)==2&&cache(p)==(dual?2:0)&&rationChests(r.floor)==expected,
                    "native original depth-two personal supply ration cadence and independent shared chests "+rationChests(r.floor));
            berry(r,h,p);if(dual)berry(r,p,h);
            int cb=cache(h),cp=cache(p),bh=berries(h),bp=berries(p);
            Level original=r.floor;traverse(r,LevelTransition.Type.REGULAR_ENTRANCE,1);traverse(r,LevelTransition.Type.REGULAR_EXIT,2);
            require(r.floor==original&&rationChests(r.floor)==expected&&cache(h)==cb&&cache(p)==cp&&berries(h)==bh&&berries(p)==bp,
                    "actual retained floor revisit never repeats generation");
            verifyStarter(r,seat,dual);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("rank",h.rawTalentPoints(GROUP));b.put("peerRank",p.rawTalentPoints(GROUP));b.put("cache",cb);b.put("peerCache",cp);
            b.put("berry",bh);b.put("peerBerry",bp);b.put("chests",expected);b.put("ownCharge",staff(h).wand().curCharges);b.put("cloakCharge",cloak(h).coopCharge());b.put("ownerId",h.id());
            return b;
        }
        static void read(CoopGeneratedRun r,int seat,boolean dual,com.watabou.utils.Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            verifyStarter(r,seat,dual);
            require(h.id()==b.getInt("ownerId")&&h.rawTalentPoints(GROUP)==b.getInt("rank")&&p.rawTalentPoints(GROUP)==b.getInt("peerRank")
                    &&cache(h)==b.getInt("cache")&&cache(p)==b.getInt("peerCache")
                    &&berries(h)==b.getInt("berry")&&berries(p)==b.getInt("peerBerry")
                    &&rationChests(r.floor)==b.getInt("chests")&&staff(h).wand().curCharges==b.getInt("ownCharge")&&cloak(h).coopCharge()==b.getInt("cloakCharge"),
                    "fresh JVM exact original starter custody, personal rank/counters/charge and chest persistence");
            for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            traverse(r,LevelTransition.Type.REGULAR_EXIT,3);
            require(cache(h)==2&&cache(p)==(dual?2:0),"native cache cadence no extra early drop");
            traverse(r,LevelTransition.Type.REGULAR_EXIT,4);
            require(cache(h)==4&&cache(p)==(dual?4:0)&&rationChests(r.floor)==(dual?2:1),"native next exact depth-four ration cadence after independent restart");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean dual=Boolean.parseBoolean(args[1]);String mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-native-"),"0.3.2fix1",1006);
            if(mode.equals("gate")){
                for(HeroClass admitted:new HeroClass[]{HeroClass.SLIMEGIRL,HeroClass.NINJA}){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?admitted:HeroClass.RATKING,seat==1?admitted:HeroClass.RATKING)){
                        require(r.party.heroes()[seat].heroClass==admitted&&r.party.heroes()[1-seat].heroClass==HeroClass.RATKING,"actual new class compatible with Rat King without substitution");
                    }
                }
                require(!CoopParty.portedSubclass(HeroSubClass.KING),"native mixed KING specialization remains closed");
            }else if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    read(r,seat,dual,st.read().getBundle("ratking"));
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,selected(0,seat,dual),selected(1,seat,dual))){
                    com.watabou.utils.Bundle b=exercise(r,seat,dual);com.watabou.utils.Bundle root=r.checkpoint();root.put("ratking",b);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(root);}
                }
            }
            System.out.println("PASS native Rat King starter and Royal Privilege "+mode+" seat "+seat+" dual "+dual);
        }
    }


    /** All five naturally mapped identification talents. The group itself
     * does not invoke an artificial retroactive onTalentUpgraded individual
     * effect: only the original physical collect/equip/use hooks trigger. */
    public static final class RatkingIntuitionSmoke {
        static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent INTUITION=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ROYAL_INTUITION;
        static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] MAPPED={
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.VETERANS_INTUITION,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SCHOLARS_INTUITION,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.THIEFS_INTUITION,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SURVIVALISTS_INTUITION,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ADVENTURERS_INTUITION};
        static float uses(Item item,String key){
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();item.storeInBundle(b);return b.getFloat(key);
        }
        static void equip(CoopGeneratedRun r,Hero h,Item item,int slot){CoopEquipmentSmoke.equip(r,h,item,slot);}
        static void own(Hero h,Item item){
            require(!item.isIdentified()&&item.collect(h.belongings.backpack),"actual unknown physical equipment "+item.getClass());
        }
        static void near(float a,float b,String label){require(Math.abs(a-b)<.001,label+" "+a+" expected "+b);}
        static void revealSafeCurse(CoopGeneratedRun r,Hero h,Item wand){
            // Existing authority wand gate requires native cursedKnown. Use
            // the true original Remove Curse action without level/charge ID.
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse();
            scroll.identify(false);require(scroll.collect(h.belongings.backpack),"actual remove curse scroll");
            scroll=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse.class);
            RatkingStarterSmoke.act(r,h,Kind.READ_TARGET_SCROLL,RatkingStarterSmoke.handle(r,h,scroll),RatkingStarterSmoke.handle(r,h,wand),true);
            require(wand.cursedKnown&&!wand.cursed&&!wand.isIdentified(),"known curse, still original unidentified wand");
        }
        public static void prepare(CoopGeneratedRun r,int seat){
            RatkingStarterSmoke.prepare(r,seat,true);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            require(h.rawTalentPoints(INTUITION)==0&&p.rawTalentPoints(INTUITION)==0,"actual rank zero");
        }
        static void train(CoopGeneratedRun r,Hero h,int rank){
            for(int n=0;n<rank;n++)RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,INTUITION.ordinal()+1,n,true);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t:MAPPED)
                require(h.pointsInTalent(t)==rank&&h.rawTalentPoints(t)==0,"native grouped derivation "+t);
        }
        static int ground(CoopGeneratedRun r,Hero h,Item item){
            require(r.floor.heaps.get(h.pos)==null,"clear physical item fixture cell");
            r.floor.drop(item,h.pos);r.party.refreshVision();
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(r.party.slotOf(h)).visibleHeaps)
                if(heap.cell==h.pos)return heap.itemHandle;
            throw new AssertionError("own actual heap not visible");
        }
        public static void exercise(CoopGeneratedRun r,int seat){
            prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword blade=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword mateBlade=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor armor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor mateArmor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy ring=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy();
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy mateRing=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy();
            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile wand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile mateWand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife missile=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife();
            missile.quantity(2);
            own(h,blade);own(p,mateBlade);own(h,armor);own(p,mateArmor);own(h,wand);own(p,mateWand);own(h,missile);
            RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,INTUITION.ordinal()+1,0,true);
            near(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.itemIDSpeedFactor(h,blade),7.65625f,"three native melee factors at lawful rank1");
            near(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.itemIDSpeedFactor(h,armor),6.125f,"three native armor factors at lawful rank1");
            near(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.itemIDSpeedFactor(h,wand),5.25f,"native wand intuition rank1");
            near(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.itemIDSpeedFactor(h,missile),5.25f,"native missile intuition rank1");
            require(!blade.isIdentified()&&!armor.isIdentified()&&!wand.isIdentified(),"group investment alone does not synthesize native individual immediate trigger");
            RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,INTUITION.ordinal()+1,1,true);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t:MAPPED)
                require(h.pointsInTalent(t)==2&&h.rawTalentPoints(t)==0&&p.pointsInTalent(t)==0,"actual private grouped rank");
            near(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.itemIDSpeedFactor(h,missile),12.5f,"native rank2 missile factor");
            require(!blade.isIdentified()&&!armor.isIdentified()&&!wand.isIdentified(),"original grouped rank2 does not retroactively fabricate ID");
            equip(r,p,mateBlade,CoopEquipment.PRIMARY);equip(r,p,mateArmor,CoopEquipment.ARMOR);
            equip(r,h,blade,CoopEquipment.PRIMARY);equip(r,h,armor,CoopEquipment.ARMOR);
            require(blade.isIdentified()&&armor.isIdentified()&&!mateBlade.isIdentified()&&!mateArmor.isIdentified(),"actual owner rank2 equipment callbacks only identify physical own items");
            require(!ring.isKnown()&&!mateRing.isKnown(),"unknown original ring type");
            RatkingStarterSmoke.act(r,p,Kind.PICKUP_ITEM,ground(r,p,mateRing),0,true);
            require(!mateRing.isKnown(),"unranked actual physical ring pickup stays unknown");
            RatkingStarterSmoke.act(r,h,Kind.PICKUP_ITEM,ground(r,h,ring),0,true);
            require(ring.isKnown()&&mateRing.isKnown()&&!ring.isIdentified()&&!mateRing.isIdentified(),"native shared type discovery but not peer item level");
            equip(r,p,mateRing,CoopEquipment.RING);equip(r,h,ring,CoopEquipment.RING);
            require(ring.isIdentified()&&!mateRing.isIdentified(),"rank2 only owner physically identifies own ring");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=CoopFreemanContractSmoke.target(r,h);rat.HT=rat.HP=200;rat.defenseSkill=0;
            wand.cursed=true;revealSafeCurse(r,h,wand);
            int charge=wand.curCharges;
            RatkingStarterSmoke.act(r,h,Kind.ZAP_WAND,RatkingStarterSmoke.handle(r,h,wand),rat.pos,true);
            require(wand.isIdentified()&&wand.curCharges==charge-1&&!mateWand.isIdentified(),"native one real rank2 Scholars zap identifies own wand");
            missile.cursed=true;revealSafeCurse(r,h,missile);
            float left=uses(missile,"uses_left_to_id");
            RatkingStarterSmoke.act(r,h,Kind.THROW_MISSILE,RatkingStarterSmoke.handle(r,h,missile),rat.pos,true);
            near(left-uses(missile,"uses_left_to_id"),5f,"native missile capped available identification progress at actual throw");
            require(!missile.isIdentified(),"native original survival intuition here accelerates, does not fabricate instant ID");
            // The physical owned Shard prevents passive identification only
            // on its own bearer. The opposite seat receives ordinary native
            // passive gear progress, regardless of who is primary.
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion shard=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion();
            require(shard.collect(h.belongings.backpack)&&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion.passiveIDDisabled(h)
                    &&!com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion.passiveIDDisabled(p),"physical independent shard");
            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor blockedArmor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste blockedRing=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste();
            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile blockedWand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
            own(h,blockedArmor);own(h,blockedRing);own(h,blockedWand);
            equip(r,h,blockedArmor,CoopEquipment.ARMOR);equip(r,h,blockedRing,CoopEquipment.RING);
            require(!blockedArmor.isIdentified()&&!blockedRing.isIdentified(),"shard owner prevents native instant gear ID");
            blockedWand.cursed=true;revealSafeCurse(r,h,blockedWand);
            RatkingStarterSmoke.act(r,h,Kind.ZAP_WAND,RatkingStarterSmoke.handle(r,h,blockedWand),rat.pos,true);
            require(blockedWand.readyToIdentify()&&!blockedWand.isIdentified(),"native shard only own wand ready");
            h.defenseProc(rat,6,com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag.PHYSICAL);
            for(int n=0;n<5;n++)p.defenseProc(rat,6,com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag.PHYSICAL);
            require(!blockedArmor.isIdentified()&&!mateArmor.isIdentified(),"actual native armor first available progress");
            h.earnExp(h.maxExp(),null);p.earnExp(p.maxExp(),null);
            require(blockedRing.readyToIdentify()&&!blockedRing.isIdentified()&&mateRing.isIdentified(),"actual native experience-based personal ring ID and shard immunity");
            h.defenseProc(rat,6,com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag.PHYSICAL);
            for(int n=0;n<5;n++)p.defenseProc(rat,6,com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag.PHYSICAL);
            require(blockedArmor.readyToIdentify()&&!blockedArmor.isIdentified()&&mateArmor.isIdentified(),"native real defense callback shard personal both seats");
        }
        public static void main(String[] args)throws Exception {
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-intuition-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    require(h.rawTalentPoints(INTUITION)==2&&p.rawTalentPoints(INTUITION)==0
                            &&h.belongings.armor.readyToIdentify()&&!h.belongings.armor.isIdentified()
                            &&((com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring)h.belongings.ring).readyToIdentify()&&!h.belongings.ring.isIdentified()
                            &&p.belongings.armor.isIdentified()&&p.belongings.ring.isIdentified(),"fresh native private rank/ready/identified state");
                    int ready=0;
                    for(Item item:h.belongings)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile
                            &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)item).readyToIdentify()&&!item.isIdentified())ready++;
                    require(ready==1,"fresh exact blocked wand readiness");
                }
            } else {
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    exercise(r,seat);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(r.checkpoint());}
                }
            }
            System.out.println("PASS original Rat King Royal Intuition seat="+seat+" "+mode);
        }
    }
    /** All five actual grouped attack talents; production class gate stays closed. */
    public static final class RatkingWisdomSmoke {
        static final Talent WISDOM=Talent.KINGS_WISDOM;
        static final Talent[] GROUP={Talent.PROVOKED_ANGER,Talent.LINGERING_MAGIC,Talent.SUCKER_PUNCH,Talent.FOLLOWUP_STRIKE,Talent.PATIENT_STRIKE};
        static void train(CoopGeneratedRun r,Hero h){
            for(int n=0;n<2;n++)RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,WISDOM.ordinal()+1,n,true);
            for(Talent t:GROUP)require(h.rawTalentPoints(t)==0&&h.pointsInTalent(t)==2,"native grouped bonus "+t);
        }
        public static Rat geometry(CoopGeneratedRun r,int seat){
            RatkingStarterSmoke.prepare(r,seat,true);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);h.pos=c-1;p.pos=c+1;
            h.HP=h.HT=500;p.HP=p.HT=500;r.party.refreshVision();
            Rat rat=new Rat();rat.pos=c;rat.HT=rat.HP=500;rat.defenseSkill=0;rat.state=rat.PASSIVE;
            r.floor.mobs.add(rat);Actor.addDelayed(rat,100);r.party.refreshVision();return rat;
        }
        static void due(CoopGeneratedRun r,Hero h){CoopConsumableSmoke.waitDue(r,h);}
        static int hit(CoopGeneratedRun r,Hero h,Rat rat,boolean surprise,boolean isolatePatient){
            due(r,h);
            // Isolate incidental automatic test-fixture waits only for the
            // controlled baseline. The later tested WAIT buff is untouched.
            if(isolatePatient)Buff.detach(h,Talent.PatientStrikeTracker.class);
            if(surprise)Buff.affect(h,Invisibility.class,20f);else Invisibility.dispel(h);
            int before=rat.HP;Random.pushGenerator(83461973L);
            try{RatkingStarterSmoke.act(r,h,Kind.ATTACK,rat.id(),0,true);}finally{Random.popGenerator();}
            return before-rat.HP;
        }
        static boolean available(Hero h,Char t){return Talent.suckerPunchAvailable(h,t);}
        static void verifyBoosts(Hero h,Hero p,int target){
            Talent.FollowupStrikeTracker follow=h.buff(Talent.FollowupStrikeTracker.class);
            require(follow!=null&&follow.object==target&&h.buff(Talent.ProvokedAngerTracker.class)!=null
                    &&h.buff(Talent.LingeringMagicTracker.class)!=null&&h.buff(Talent.PatientStrikeTracker.class)!=null
                    &&p.buff(Talent.FollowupStrikeTracker.class)==null&&p.buff(Talent.ProvokedAngerTracker.class)==null
                    &&p.buff(Talent.LingeringMagicTracker.class)==null,"actual original independently retained attack trackers");
        }
        static void consumed(Hero h){
            require(h.buff(Talent.FollowupStrikeTracker.class)==null&&h.buff(Talent.ProvokedAngerTracker.class)==null
                    &&h.buff(Talent.LingeringMagicTracker.class)==null&&h.buff(Talent.PatientStrikeTracker.class)==null,
                    "each native physical attack tracker consumed exactly once");
        }
        static Bundle exercise(CoopGeneratedRun r,int seat){
            Rat rat=geometry(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Shuriken_Box box=new Shuriken_Box();box.level(10);box.identify(false);
            require(box.collect(h.belongings.backpack),"actual physical ninja artifact");
            CoopEquipmentSmoke.equip(r,h,box,CoopEquipment.MISC);
            Rat other=CoopFreemanContractSmoke.target(r,h);other.HT=other.HP=300;other.defenseSkill=0;other.state=other.PASSIVE;
            r.party.refreshVision();Invisibility.dispel(h);
            require(!other.surprisedBy(h),"ordinary real Shuriken hit, not surprise");
            int before=box.coopCharge();
            RatkingStarterSmoke.act(r,h,Kind.THROW_SHURIKEN,RatkingStarterSmoke.handle(r,h,box),other.pos,true);
            require(box.coopCharge()==before-1&&other.buff(Paralysis.class)!=null&&!available(h,other)&&available(p,other),
                    "native actual shuriken shares only its owner's marker charge "+before+"→"+box.coopCharge()+" level "+box.level()+" hp "+other.HP+" paralysis "+other.buff(Paralysis.class)+" available="+available(h,other)+"/"+available(p,other));

            // The actual unranked shuriken can consume the native marker
            // before the player later invests in the grouped surprise talent.
            train(r,h);train(r,p);
            require(!available(h,other)&&available(p,other),"original shuriken mark also blocks later surprise by same owner");
            require(available(h,rat)&&available(p,rat),"two native surprise opportunities");
            int first=hit(r,h,rat,true,true);
            require(!available(h,rat)&&available(p,rat),"first surprise consumes only actual own mark");
            int repeat=hit(r,h,rat,true,true);
            require(first==repeat+2,"actual original Sucker Punch bonus once "+first+"/"+repeat);
            int peer=hit(r,p,rat,true,true);
            require(!available(h,rat)&&!available(p,rat),"second owner's actual independent native surprise");
            int peerRepeat=hit(r,p,rat,true,true);
            require(peer==peerRepeat+2,"native peer Sucker Punch once "+peer+"/"+peerRepeat);
            Rat legacy=CoopFreemanContractSmoke.target(r,h);legacy.state=legacy.PASSIVE;
            Buff.affect(legacy,Talent.SuckerPunchTracker.class);
            require(!available(h,legacy)&&!available(p,legacy),"legacy target marker conservatively spent without fabricated owner");
            int baseline=hit(r,h,rat,false,true);
            due(r,h);Buff.detach(h,Talent.PatientStrikeTracker.class);Invisibility.dispel(h);
            CoopHuntressSmoke.shoot(r,h,RatkingStarterSmoke.bow(h),rat.pos,true);
            require(h.buff(Talent.FollowupStrikeTracker.class)!=null&&h.buff(Talent.FollowupStrikeTracker.class).object==rat.id()
                    &&p.buff(Talent.FollowupStrikeTracker.class)==null,"native bow creates own followup");
            due(r,h);Buff.affect(h,Barrier.class).setShield(3);h.damage(12,rat,DamageTag.PHYSICAL);
            require(h.buff(Talent.ProvokedAngerTracker.class)!=null,"native shield depletion creates provoked anger");
            RatkingStarterSmoke.act(r,h,Kind.ZAP_WAND,RatkingStarterSmoke.handle(r,h,RatkingStarterSmoke.staff(h)),rat.pos,true);
            require(h.buff(Talent.LingeringMagicTracker.class)!=null,"real native wand creates own lingering magic");
            RatkingStarterSmoke.act(r,h,Kind.WAIT,-1,0,true);due(r,h);verifyBoosts(h,p,rat.id());
            Bundle b=new Bundle();b.put("target",rat.id());b.put("shurikenTarget",other.id());b.put("legacyTarget",legacy.id());b.put("baseline",baseline);return b;
        }
        public static void main(String[] args)throws Exception {
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-wisdom-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle witness=st.read().getBundle("wisdom");
                    Rat rat=(Rat)Actor.findById(witness.getInt("target"));
                    require(rat!=null&&h.rawTalentPoints(WISDOM)==2&&p.rawTalentPoints(WISDOM)==2&&!available(h,rat)&&!available(p,rat),
                            "fresh actual personal once-only marks and grouped ranks");
                    Rat other=(Rat)Actor.findById(witness.getInt("shurikenTarget"));
                    require(other!=null&&!available(h,other)&&available(p,other),"fresh exact one-owner native shuriken marker");
                    Rat legacy=(Rat)Actor.findById(witness.getInt("legacyTarget"));
                    require(legacy!=null&&!available(h,legacy)&&!available(p,legacy),"fresh old marker conservatively remains spent");
                    verifyBoosts(h,p,rat.id());int boosted=hit(r,h,rat,false,false);
                    require(boosted==witness.getInt("baseline")+12,"actual four native bonuses after fresh restore "+boosted+" vs "+witness.getInt("baseline"));
                    consumed(h);
                }
            } else {
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    Bundle b=exercise(r,seat),checkpoint=r.checkpoint();checkpoint.put("wisdom",b);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(checkpoint);}
                }
            }
            System.out.println("PASS original Rat King Kings Wisdom seat="+seat+" "+mode);
        }
    }
    /** All five original grouped defensive effects, native personal base-class rank. */
    public static final class RatkingNobleSmoke {
        static final Talent NOBLE=Talent.NOBLE_CAUSE;
        static final Talent[] GROUP={Talent.IRON_WILL,Talent.BACKUP_BARRIER,Talent.PROTECTIVE_SHADOWS,Talent.NATURES_AID,Talent.AGGRESSIVE_BARRIER};
        static com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.WarriorShield seal(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.WarriorShield.class);
        }
        static int barrier(Hero h){Barrier b=h.buff(Barrier.class);return b==null?0:b.shielding();}
        static void action(CoopGeneratedRun r,Hero h,Kind k,int source,int value){RatkingStarterSmoke.act(r,h,k,source,value,true);}
        static void train(CoopGeneratedRun r,Hero h){
            for(int n=0;n<2;n++)action(r,h,Kind.UPGRADE_TALENT,NOBLE.ordinal()+1,n);
            for(Talent t:GROUP)require(h.pointsInTalent(t)==2&&h.rawTalentPoints(t)==0,"native grouped defensive talent "+t);
        }
        static void waitTicks(CoopGeneratedRun r,Hero h,int count){for(int n=0;n<count;n++)action(r,h,Kind.WAIT,-1,0);}
        static void clearBarrierWithActualDamage(Hero h,Rat source){
            h.damage(20,source,DamageTag.PHYSICAL);require(barrier(h)==0&&h.isAlive(),"actual shield depletion, not synthetic cooldown reset");
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile wand(Hero h,int level){
            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile w=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
            w.level(level);w.identify(false);require(w.collect(h.belongings.backpack),"real owned known wand");return w;
        }
        static Bundle exercise(CoopGeneratedRun r,int seat){
            Rat rat=RatkingWisdomSmoke.geometry(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int oldOwn=seal(h).maxShield(),oldPeer=seal(p).maxShield();train(r,h);
            // Native talent investment recalculates HT; preserve the controlled high-health test fixture only afterward.
            h.HP=h.HT=500;p.HP=p.HT=500;
            require(seal(h).maxShield()==oldOwn+2&&seal(p).maxShield()==oldPeer,"native actual Iron Will independent seal capacity");
            int initial=seal(h).shielding();waitTicks(r,h,32);
            require(seal(h).target==h&&seal(h).shielding()>initial&&seal(p).target==p,"actual scheduled original physical seal recovery");
            h.HP=h.HT/3;p.HP=p.HT/3;
            require(barrier(h)==0&&barrier(p)==0,"initial native low HP shielding fixture");
            action(r,h,Kind.ATTACK,rat.id(),0);
            require(barrier(h)==5&&h.buff(Talent.AggressiveBarrierCooldown.class)!=null&&barrier(p)==0,"original non-Duelist low-health actual attack shield+cooldown");
            action(r,p,Kind.ATTACK,rat.id(),0);
            require(barrier(p)==0&&p.buff(Talent.AggressiveBarrierCooldown.class)==null,"unranked other player gets no barrier");
            clearBarrierWithActualDamage(h,rat);action(r,h,Kind.ATTACK,rat.id(),0);
            require(barrier(h)==0&&h.buff(Talent.AggressiveBarrierCooldown.class)!=null,"actual native fifty-turn cooldown rejects free shielding repeat");
            action(r,h,Kind.TOGGLE_CLOAK,RatkingStarterSmoke.handle(r,h,RatkingStarterSmoke.cloak(h)),0);
            require(h.invisible>0&&h.buff(Talent.ProtectiveShadowsTracker.class)!=null&&p.buff(Talent.ProtectiveShadowsTracker.class)==null,
                    "actual personal cloak activates original protective shadows");
            waitTicks(r,h,6);
            require(barrier(h)==5&&barrier(p)==0,"actual scheduled original protective barrier reaches cap5, not peer");
            action(r,h,Kind.TOGGLE_CLOAK,RatkingStarterSmoke.handle(r,h,RatkingStarterSmoke.cloak(h)),0);
            clearBarrierWithActualDamage(h,rat);
            // Controlled physical final charge fixtures exercise the original
            // non-Mage highest-level criterion and its real native depletion.
            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile high=wand(h,2),mateHigh=wand(p,10);
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand embedded=RatkingStarterSmoke.staff(h).wand();embedded.curCharges=1;
            action(r,h,Kind.ZAP_WAND,RatkingStarterSmoke.handle(r,h,RatkingStarterSmoke.staff(h)),rat.pos);
            require(embedded.curCharges==0&&barrier(h)==0,"actual lowest owned wand final charge does not give backup shielding");
            high.curCharges=1;action(r,h,Kind.ZAP_WAND,RatkingStarterSmoke.handle(r,h,high),rat.pos);
            require(high.curCharges==0&&barrier(h)==5&&barrier(p)==0&&mateHigh.level()==10,
                    "actual own highest-level last charge gives shield despite peer's higher independent wand");
            // The original Nature's Aid belongs to the observer, not the
            // planter. Peer plants/steps; only ranked visible owner receives
            // native Barkskin while the peer obtains the plant's Earthroot Armor.
            com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Seed seed=new com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Seed();
            require(seed.collect(p.belongings.backpack),"real physical Earthroot seed");
            int planted=p.pos;action(r,p,Kind.SEED_PLANT,RatkingStarterSmoke.handle(r,p,seed),0);
            require(r.floor.plants.get(planted)!=null&&!p.belongings.contains(seed),"actual physical planted seed spent");
            int step=CoopTransitionSmoke.adjacent(r.floor,planted);action(r,p,Kind.CELL,step,0);
            require(p.pos==step,"actual peer step off seed");
            action(r,p,Kind.CELL,planted,0);
            require(p.pos==planted&&r.floor.plants.get(planted)==null
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin.class)!=null
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin.class).level()==2
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class)!=null,"actual visible peer plant triggers only ranked observer Barkskin");
            Bundle b=new Bundle();b.put("cap",seal(h).maxShield());b.put("peerCap",seal(p).maxShield());b.put("barrier",barrier(h));return b;
        }
        public static void main(String[] args)throws Exception {
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-noble-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=st.read().getBundle("noble");
                    require(h.rawTalentPoints(NOBLE)==2&&p.rawTalentPoints(NOBLE)==0&&seal(h).maxShield()==b.getInt("cap")
                            &&seal(p).maxShield()==b.getInt("peerCap")&&barrier(h)==b.getInt("barrier")
                            &&h.buff(Talent.AggressiveBarrierCooldown.class)!=null
                            &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin.class)!=null
                            &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin.class)==null
                            &&p.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class)!=null,"fresh native defensive owner effects and grouped rank");
                }
            } else {
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    Bundle b=exercise(r,seat),checkpoint=r.checkpoint();checkpoint.put("noble",b);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(checkpoint);}
                }
            }
            System.out.println("PASS original Rat King Noble Cause seat="+seat+" "+mode);
        }
    }
    /** Original second-tier Royal Meal group; actual food and actor timing. */
    public static final class RatkingRoyalMealSmoke {
        static final Talent MEAL=Talent.RK_ROYAL_MEAL;
        static final Talent[] GROUP={Talent.IRON_STOMACH,Talent.ENERGIZING_MEAL,Talent.MYSTICAL_MEAL,Talent.INVIGORATING_MEAL,Talent.FOCUSED_MEAL};
        public static Rat prepare(CoopGeneratedRun r,int seat){
            Rat rat=RatkingWisdomSmoke.geometry(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            for(Hero a:new Hero[]{h,p})while(a.lvl<8)a.earnExp(a.maxExp(),null);
            // Controlled health and charge witnesses, not a production shortcut.
            for(Hero a:new Hero[]{h,p}){
                a.HP=a.HT;RatkingStarterSmoke.staff(a).wand().curCharges=1;
                RatkingStarterSmoke.staff(a).wand().partialCharge=0;
            }
            r.party.refreshVision();return rat;
        }
        static void action(CoopGeneratedRun r,Hero h,Kind k,int source,int value){RatkingStarterSmoke.act(r,h,k,source,value,true);}
        static void train(CoopGeneratedRun r,Hero h,int rank){
            int budget=h.talentPointsAvailable(2);require(budget>=rank,"native earned second-tier budget");
            for(int n=0;n<rank;n++)action(r,h,Kind.UPGRADE_TALENT,MEAL.ordinal()+1,n);
            require(h.rawTalentPoints(MEAL)==rank&&h.talentPointsAvailable(2)==budget-rank,"actual grouped native investment");
            for(Talent t:GROUP)require(h.rawTalentPoints(t)==0&&h.pointsInTalent(t)==rank,"native grouped meal rank "+t);
        }
        static float meal(CoopGeneratedRun r,Hero h){
            CoopConsumableSmoke.waitDue(r,h);
            Food ration=h.belongings.getItem(Food.class);
            require(ration!=null&&ration.quantity()==1,"exact original physical ration");
            float due=Actor.absoluteTime()+h.cooldown();
            action(r,h,Kind.EAT_RATION,RatkingStarterSmoke.handle(r,h,ration),0);
            require(h.belongings.getItem(Food.class)==null,"one actual native food spent");
            return Actor.absoluteTime()+h.cooldown()-due;
        }
        static int total(Hero h){return h.HP+h.shielding();}
        static int boost(Hero h){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower b=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower.class);
            return b==null?-1:b.dmgBoost;
        }
        static void buffs(Hero h,Hero p,int rank,boolean immediate){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower physical=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge a=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging w=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste speed=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class);
            require(physical!=null&&physical.dmgBoost==Math.round(h.lvl/(4f-rank))&&physical.left==1
                    &&a!=null&&!a.ignoreHornOfPlenty&&w!=null&&speed!=null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)==null,
                    "actual original physical boost, artifact/wand charges, and haste are owned");
            if(immediate)require(h.buff(Talent.WarriorFoodImmunity.class)!=null&&p.buff(Talent.WarriorFoodImmunity.class)==null
                    &&a.left()==1+2*rank&&Math.abs(w.cooldown()-(2+3*rank))<0.001f
                    &&Math.abs(speed.cooldown()-(0.67f+rank))<0.001f,"original personal immunity and exact durations "+a.left()+"/"+w.cooldown()+"/"+speed.cooldown());
        }
        static Bundle exercise(CoopGeneratedRun r,int seat,int rank){
            Rat rat=prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            train(r,h,rank);
            int totalP=total(p);
            float normal=meal(r,p);require(Math.abs(normal-3f)<.001f,"unranked native food takes three turns "+normal);
            p.damage(8,rat,DamageTag.PHYSICAL);require(totalP-total(p)==8,"other seat no actual meal damage immunity");
            float fast=meal(r,h);require(Math.abs(fast-1f)<.001f,"ranked native meal takes one real turn "+fast);
            buffs(h,p,rank,true);
            int before=total(h);h.damage(8,rat,DamageTag.PHYSICAL);
            require(before-total(h)==(rank==1?2:0),"actual owner damage mitigation, original rank "+rank+" lost "+(before-total(h)));
            Bundle b=new Bundle();b.put("target",rat.id());return b;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-royalmeal-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat rat=(Rat)Actor.findById(st.read().getBundle("royalmeal").getInt("target"));
                    require(h.rawTalentPoints(MEAL)==rank&&p.rawTalentPoints(MEAL)==0&&rat!=null&&h.belongings.getItem(Food.class)==null&&p.belongings.getItem(Food.class)==null,"fresh exact rank, physical ration and target");
                    buffs(h,p,rank,true);
                    float charge=RatkingStarterSmoke.staff(h).wand().curCharges+RatkingStarterSmoke.staff(h).wand().partialCharge;
                    int damage=boost(h),before=rat.HP;
                    // The talent is consumed on the next successful hit, not
                    // an arbitrary swing. Create a real native surprise attack
                    // in the persistence fixture, retaining the damage assertion.
                    CoopConsumableSmoke.waitDue(r,h);
                    Buff.affect(h,Invisibility.class,10f);
                    Random.pushGenerator(13L);
                    try{action(r,h,Kind.ATTACK,rat.id(),0);}finally{Random.popGenerator();}
                    require(rat.HP<before&&boost(h)==-1&&damage>0,"actual post-restore native next hit consumes focused meal");
                    for(int n=0;n<4;n++)action(r,h,Kind.WAIT,-1,0);
                    require(h.buff(Talent.WarriorFoodImmunity.class)==null&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)==null
                            &&RatkingStarterSmoke.staff(h).wand().curCharges+RatkingStarterSmoke.staff(h).wand().partialCharge>charge,
                            "actual original timed immunity/haste expire and owned wand recharge advances");
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    Bundle b=exercise(r,seat,rank),checkpoint=r.checkpoint();checkpoint.put("royalmeal",b);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(checkpoint);}
                }
            }
            System.out.println("PASS original Rat King second-tier Royal Meal seat="+seat+" rank="+rank+" "+mode);
        }
    }
    /** Rat King Restoration: native drink/throw, scroll and next actual hits. */
    public static final class RatkingRestorationSmoke {
        static final Talent RESTORE=Talent.RESTORATION;
        static final Talent[] GROUP={Talent.LIQUID_WILLPOWER,Talent.INSCRIBED_POWER,Talent.INSCRIBED_STEALTH,Talent.LIQUID_NATURE,Talent.LIQUID_AGILITY};
        public static Rat prepare(CoopGeneratedRun r,int seat){
            Rat rat=RatkingRoyalMealSmoke.prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            for(Hero a:new Hero[]{h,p}){
                // Two actual known native bottles in each inventory. This
                // fixture proves the physical custody of both input routes.
                com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity();
                potion.quantity(2);potion.identify(false);require(potion.collect(a.belongings.backpack),"two original physical purity bottles");
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging();
                scroll.identify(false);require(scroll.collect(a.belongings.backpack),"actual owned native scroll");
                RatkingStarterSmoke.staff(a).wand().curCharges=RatkingStarterSmoke.staff(a).wand().maxCharges;
            }
            r.party.refreshVision();return rat;
        }
        static void action(CoopGeneratedRun r,Hero h,Kind k,int source,int value){RatkingStarterSmoke.act(r,h,k,source,value,true);}
        static void train(CoopGeneratedRun r,Hero h,int rank){
            int budget=h.talentPointsAvailable(2);require(budget>=rank,"real second-tier point budget");
            for(int n=0;n<rank;n++)action(r,h,Kind.UPGRADE_TALENT,RESTORE.ordinal()+1,n);
            require(h.rawTalentPoints(RESTORE)==rank&&h.talentPointsAvailable(2)==budget-rank,"actual grouped investment");
            for(Talent t:GROUP)require(h.rawTalentPoints(t)==0&&h.pointsInTalent(t)==rank,"native mapped Restoration "+t);
        }
        static Item potion(Hero h){return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity.class);}
        static Item scroll(Hero h){return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging.class);}
        static int barrier(Hero h){Barrier b=h.buff(Barrier.class);return b==null?0:b.shielding();}
        static int shieldAmount(Hero h,int rank){return Math.round(h.HT*(.035f*rank+.03f));}
        static int grass(Level l,int c){
            int n=0;for(int delta:PathFinder.NEIGHBOURS9)if(l.map[c+delta]==Terrain.HIGH_GRASS)n++;return n;
        }
        static void verifyGrass(Level l,int c,int rank){
            require(grass(l,c)==2+2*rank,"exact native nine-cell randomized growth count");
            for(int delta:PathFinder.NEIGHBOURS9)require(l.map[c+delta]==Terrain.HIGH_GRASS||l.map[c+delta]==Terrain.GRASS,"original all eligible surrounding grass");
        }
        static void resetGrass(Level l,int center){
            // Isolate the second real potion's native area geometry and
            // leave the surrounding generated floor and all actors intact.
            for(int delta:PathFinder.NEIGHBOURS9)Level.set(center+delta,Terrain.EMPTY);
        }
        static int empowered(Hero h){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ScrollEmpower b=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ScrollEmpower.class);
            return b==null?0:Integer.parseInt(b.iconTextDisplay());
        }
        static Bundle exercise(CoopGeneratedRun r,int seat,int rank){
            Rat rat=prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            train(r,h,rank);CoopConsumableSmoke.waitDue(r,h);
            int defense=h.defenseSkill(rat);
            action(r,h,Kind.DRINK_POTION,RatkingStarterSmoke.handle(r,h,potion(h)),0);
            require(potion(h).quantity()==1&&potion(p).quantity()==2&&barrier(h)==shieldAmount(h,rank)&&barrier(p)==0,
                    "actual original personal drink, exact native willpower shield");
            verifyGrass(r.floor,h.pos,rank);
            require(rat.rooted&&rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null&&!p.rooted&&
                    h.buff(Talent.LiquidAgilACCTracker.class)!=null&&h.buff(Talent.LiquidAgilACCTracker.class).uses==1&&h.buff(Talent.LiquidAgilEVATracker.class)!=null
                    &&p.buff(Talent.LiquidAgilACCTracker.class)==null&&p.buff(Talent.LiquidAgilEVATracker.class)==null,
                    "original native root and owner liquid agility; no peer or friendly debuff");
            require(h.defenseSkill(rat)==(rank==1?defense*3:Char.INFINITE_EVASION),"native actual defensive multiplier");
            action(r,h,Kind.ATTACK,rat.id(),0);
            require(h.buff(Talent.LiquidAgilACCTracker.class)==null,"physical original melee consumes accuracy once");
            resetGrass(r.floor,rat.pos);
            action(r,h,Kind.THROW_POTION,RatkingStarterSmoke.handle(r,h,potion(h)),rat.pos);
            require(potion(h)==null&&potion(p).quantity()==2&&barrier(h)==shieldAmount(h,rank)&&barrier(p)==0,
                    "exact remaining physical projectile, native caster shield");
            verifyGrass(r.floor,rat.pos,rank);
            require(rat.rooted&&rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null&&!p.rooted
                    &&h.buff(Talent.LiquidAgilACCTracker.class)!=null&&h.buff(Talent.LiquidAgilACCTracker.class).uses==1
                    &&p.buff(Talent.LiquidAgilACCTracker.class)==null,"actual throw impact native root+personal accuracy independent of peer");
            int oldLvl=RatkingStarterSmoke.staff(h).wand().buffedLvl(),peerLvl=RatkingStarterSmoke.staff(p).wand().buffedLvl();
            action(r,h,Kind.READ_SCROLL,RatkingStarterSmoke.handle(r,h,scroll(h)),0);
            require(scroll(h)==null&&scroll(p)!=null&&empowered(h)==1+rank&&empowered(p)==0&&h.invisible>0&&p.invisible==0
                    &&RatkingStarterSmoke.staff(h).wand().buffedLvl()==oldLvl+2&&RatkingStarterSmoke.staff(p).wand().buffedLvl()==peerLvl,
                    "one original actual scroll grants own native invisible and +2 wand level for 2/3 zaps");
            Bundle b=new Bundle();b.put("target",rat.id());b.put("oldLvl",oldLvl);b.put("peerLvl",peerLvl);return b;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-restoration-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=st.read().getBundle("restoration");
                    Rat rat=(Rat)Actor.findById(b.getInt("target"));
                    require(h.rawTalentPoints(RESTORE)==rank&&p.rawTalentPoints(RESTORE)==0&&rat!=null&&potion(h)==null&&potion(p).quantity()==2&&scroll(h)==null&&scroll(p)!=null
                            &&empowered(h)==1+rank&&empowered(p)==0&&h.invisible>0&&p.invisible==0&&RatkingStarterSmoke.staff(h).wand().buffedLvl()==b.getInt("oldLvl")+2,
                            "fresh JVM original Restoration private level, timed effects and exact custody");
                    for(int n=1+rank;n>0;n--){
                        int before=rat.HP;
                        action(r,h,Kind.ZAP_WAND,RatkingStarterSmoke.handle(r,h,RatkingStarterSmoke.staff(h)),rat.pos);
                        require(rat.HP<before&&empowered(h)==n-1&&empowered(p)==0,"actual empowered native zap once "+n);
                    }
                    require(RatkingStarterSmoke.staff(h).wand().buffedLvl()==b.getInt("oldLvl")
                            &&RatkingStarterSmoke.staff(p).wand().buffedLvl()==b.getInt("peerLvl"),"native empowerment ends after exactly two/three actual casts");
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    Bundle b=exercise(r,seat,rank),checkpoint=r.checkpoint();checkpoint.put("restoration",b);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(checkpoint);}
                }
            }
            System.out.println("PASS original Rat King Restoration seat="+seat+" rank="+rank+" "+mode);
        }
    }
    /** Native King's Vision: projectile, searching and personal hidden-target vision. */
    public static final class RatkingVisionSmoke {
        static final Talent VISION=Talent.KINGS_VISION;
        static final Talent[] GROUP={Talent.IMPROVISED_PROJECTILES,Talent.ARCANE_VISION,Talent.WIDE_SEARCH,Talent.HEIGHTENED_SENSES};
        public static Rat prepare(CoopGeneratedRun r,int seat){
            Rat rat=RatkingRoyalMealSmoke.prepare(r,seat);Hero h=r.party.heroes()[seat];
            require(new Food().collect(h.belongings.backpack),"second exact physical food for improvised cooldown");
            RatkingStarterSmoke.staff(h).wand().curCharges=RatkingStarterSmoke.staff(h).wand().maxCharges;
            return rat;
        }
        static void action(CoopGeneratedRun r,Hero h,Kind k,int id,int value,boolean valid){RatkingStarterSmoke.act(r,h,k,id,value,valid);}
        static void train(CoopGeneratedRun r,Hero h,int rank){
            int budget=h.talentPointsAvailable(2);require(budget>=rank,"native earned second-tier budget");
            for(int n=0;n<rank;n++)action(r,h,Kind.UPGRADE_TALENT,VISION.ordinal()+1,n,true);
            require(h.rawTalentPoints(VISION)==rank&&h.talentPointsAvailable(2)==budget-rank,"actual native group rank");
            for(Talent t:GROUP)require(h.rawTalentPoints(t)==0&&h.pointsInTalent(t)==rank,"actual original mapped vision "+t);
        }
        static int food(Level l,int cell){
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=l.heaps.get(cell);
            if(heap==null)return 0;
            int n=0;for(Item i:heap.items)if(i.getClass()==Food.class)n+=i.quantity();return n;
        }
        static void wall(Level l,int center,boolean solid){
            // Controlled local geometry in the actual native generated map.
            for(int dy=-2;dy<=2;dy++)Level.set(center+dy*l.width(),solid?Terrain.WALL:Terrain.EMPTY);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight.CharAwareness awareness(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight.CharAwareness.class);
        }
        static boolean personal(Hero h,int c){return h.fieldOfView!=null&&h.fieldOfView[c];}
        static Bundle exercise(CoopGeneratedRun r,int seat,int rank){
            Rat rat=prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int center=rat.pos,w=r.floor.width();
            train(r,h,rank);
            Food own=h.belongings.getItem(Food.class),peer=p.belongings.getItem(Food.class);
            require(own.quantity()==2&&peer.quantity()==1,"physical independent original ration");
            action(r,p,Kind.THROW_ITEM,RatkingStarterSmoke.handle(r,p,peer),rat.pos,false);
            action(r,h,Kind.THROW_ITEM,RatkingStarterSmoke.handle(r,h,own),p.pos,false);
            int hp=rat.HP;
            action(r,h,Kind.THROW_ITEM,RatkingStarterSmoke.handle(r,h,own),rat.pos,true);
            Talent.ImprovisedProjectileCooldown cd=h.buff(Talent.ImprovisedProjectileCooldown.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness blind=rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class);
            require(rat.HP==hp&&own.quantity()==1&&food(r.floor,rat.pos)==1&&cd!=null&&Math.abs(cd.cooldown()-20)<.001f
                    &&blind!=null&&Math.abs(blind.cooldown()-(1+rank))<.001f&&p.buff(Talent.ImprovisedProjectileCooldown.class)==null,
                    "actual harmless thrown food lands, native target blind and exact owner cooldown");
            float end=Actor.absoluteTime()+cd.cooldown(),blindEnd=Actor.absoluteTime()+blind.cooldown();
            action(r,h,Kind.THROW_ITEM,RatkingStarterSmoke.handle(r,h,own),rat.pos,true);
            require(h.belongings.getItem(Food.class)==null&&food(r.floor,rat.pos)==2&&rat.HP==hp&&p.belongings.getItem(Food.class)==peer
                    &&Math.abs(Actor.absoluteTime()+cd.cooldown()-end)<.001f&&Math.abs(Actor.absoluteTime()+blind.cooldown()-blindEnd)<.001f,
                    "cooldown does not prevent native physical throw and never refreshes blindness");
            int cardinal=h.pos-2,diagonal=h.pos-2+2*w;
            Level.set(cardinal,Terrain.SECRET_DOOR);Level.set(diagonal,Terrain.SECRET_DOOR);r.party.refreshVision();
            require(personal(h,cardinal)&&personal(h,diagonal),"original visible secret-door surfaces");
            action(r,p,Kind.SEARCH,-1,0,true);
            require(r.floor.map[cardinal]==Terrain.SECRET_DOOR&&r.floor.map[diagonal]==Terrain.SECRET_DOOR,"unranked peer cannot search beyond own reach");
            action(r,h,Kind.SEARCH,-1,0,true);
            require(r.floor.map[cardinal]==Terrain.DOOR&&r.floor.map[diagonal]==(rank==1?Terrain.SECRET_DOOR:Terrain.DOOR),
                    "actual original circle versus square radius-2 manual search rank "+rank+" tiles "+r.floor.map[cardinal]+"/"+r.floor.map[diagonal]);
            // Two native mind-vision routes, before and after the real wand.
            Level.set(cardinal,Terrain.EMPTY);Level.set(diagonal,Terrain.EMPTY);
            p.move(center-2);rat.move(center+rank);wall(r.floor,center,true);r.party.refreshVision();
            require(r.floor.distance(h.pos,rat.pos)==rank+1&&personal(h,rat.pos)&&!personal(p,rat.pos)&&awareness(h)==null,
                    "native heightened senses sees through the wall at owner range only");
            rat.move(center+3);r.party.refreshVision();
            require(!personal(h,rat.pos)&&!personal(p,rat.pos),"beyond original heightened senses range, neither personal view sees enemy");
            wall(r.floor,center,false);rat.move(center);r.party.refreshVision();
            action(r,h,Kind.ZAP_WAND,RatkingStarterSmoke.handle(r,h,RatkingStarterSmoke.staff(h)),rat.pos,true);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight.CharAwareness a=awareness(h);
            require(a!=null&&a.charID==rat.id()&&Math.abs(a.cooldown()-(5+5*rank))<.001f&&awareness(p)==null,"actual native wand hit creates only owner's original awareness");
            rat.move(center+3);wall(r.floor,center,true);r.party.refreshVision();
            require(personal(h,rat.pos)&&!personal(p,rat.pos),"native arcane awareness observes target outside heightened range");
            Bundle b=new Bundle();b.put("target",rat.id());b.put("center",center);return b;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-vision-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=st.read().getBundle("vision");
                    Rat rat=(Rat)Actor.findById(b.getInt("target"));r.party.refreshVision();
                    require(rat!=null&&h.rawTalentPoints(VISION)==rank&&p.rawTalentPoints(VISION)==0&&h.belongings.getItem(Food.class)==null
                            &&p.belongings.getItem(Food.class).quantity()==1&&food(r.floor,b.getInt("center"))==2
                            &&awareness(h)!=null&&awareness(h).charID==rat.id()&&awareness(p)==null
                            &&h.buff(Talent.ImprovisedProjectileCooldown.class)!=null&&p.buff(Talent.ImprovisedProjectileCooldown.class)==null
                            &&personal(h,rat.pos)&&!personal(p,rat.pos),"fresh actual physical drops, owner awareness/visibility and cooldown");
                    for(int n=0;n<21;n++)action(r,h,Kind.WAIT,-1,0,true);
                    r.party.refreshVision();
                    require(awareness(h)==null&&h.buff(Talent.ImprovisedProjectileCooldown.class)==null&&!personal(h,rat.pos)&&!personal(p,rat.pos),
                            "native independent timed awareness and cooldown expire, actual hidden target no longer visible");
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    Bundle b=exercise(r,seat,rank),checkpoint=r.checkpoint();checkpoint.put("vision",b);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(checkpoint);}
                }
            }
            System.out.println("PASS original Rat King Kings Vision seat="+seat+" rank="+rank+" "+mode);
        }
    }
    /** Native kill refunds, actual sleeping AI and physical missile wear. */
    public static final class RatkingPursuitSmoke {
        static final Talent PURSUIT=Talent.PURSUIT;
        static final Talent[] GROUP={Talent.LETHAL_MOMENTUM,Talent.SILENT_STEPS,Talent.DURABLE_PROJECTILES};
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone stones(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone.class);
        }
        public static Rat prepare(CoopGeneratedRun r,int seat){
            Rat rat=RatkingRoyalMealSmoke.prepare(r,seat);
            for(Hero a:r.party.heroes()){
                // The test's physical staff level guarantees the native
                // kill fixture isn't obscured by its legitimate zero damage roll.
                RatkingStarterSmoke.staff(a).level(3);
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone stone=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone();
                stone.quantity(2);stone.identify(false);require(stone.collect(a.belongings.backpack),"two actual independent physical stone units");
            }
            return rat;
        }
        static void action(CoopGeneratedRun r,Hero h,Kind k,int id,int v){RatkingStarterSmoke.act(r,h,k,id,v,true);}
        static void train(CoopGeneratedRun r,Hero h,int rank){
            int budget=h.talentPointsAvailable(2);require(budget>=rank,"actual earned second-tier point budget");
            for(int n=0;n<rank;n++)action(r,h,Kind.UPGRADE_TALENT,PURSUIT.ordinal()+1,n);
            require(h.rawTalentPoints(PURSUIT)==rank&&h.talentPointsAvailable(2)==budget-rank,"actual grouped native investment");
            for(Talent t:GROUP)require(h.rawTalentPoints(t)==0&&h.pointsInTalent(t)==rank,"native Pursuit mapped talent "+t);
        }
        static Rat rat(CoopGeneratedRun r,int c,int hp,boolean asleep){
            require(Actor.findChar(c)==null,"native test occupied fixture");
            Rat rat=new Rat();rat.pos=c;rat.HP=rat.HT=hp;rat.defenseSkill=0;rat.state=asleep?rat.SLEEPING:rat.PASSIVE;
            r.floor.mobs.add(rat);Actor.addDelayed(rat,asleep?0:100);r.party.refreshVision();return rat;
        }
        static float kill(CoopGeneratedRun r,Hero h,Hero peer,Rat target,long seed){
            CoopConsumableSmoke.waitDue(r,h);float before=Actor.absoluteTime()+h.cooldown(),other=Actor.absoluteTime()+peer.cooldown();
            require(h.buff(Talent.LethalMomentumTracker.class)==null&&peer.buff(Talent.LethalMomentumTracker.class)==null,"native no invented momentum");
            Random.pushGenerator(seed);
            try{action(r,h,Kind.ATTACK,target.id(),0);}finally{Random.popGenerator();}
            require(!target.isAlive()&&h.buff(Talent.LethalMomentumTracker.class)==null&&peer.buff(Talent.LethalMomentumTracker.class)==null
                    &&Math.abs(Actor.absoluteTime()+peer.cooldown()-other)<.001f,"one native real kill resolves own attack delay, never peer's hp="+target.HP+" alive="+target.isAlive()+" own momentum="+h.buff(Talent.LethalMomentumTracker.class)+" peer momentum="+peer.buff(Talent.LethalMomentumTracker.class)+" peer prior="+other+" now="+(Actor.absoluteTime()+peer.cooldown())+" seed="+seed);
            return Actor.absoluteTime()+h.cooldown()-before;
        }
        static void waits(CoopGeneratedRun r,Hero h,int count){for(int n=0;n<count;n++)action(r,h,Kind.WAIT,-1,0);}
        static void sleep(CoopGeneratedRun r,Hero h,Hero p,int center,int rank){
            int w=r.floor.width(),distance=4-rank,original=h.pos,peerCell=p.pos;
            // Use a native sleeping actor at the exact talent threshold.
            // The other potential threat is actually invisible, not excluded
            // by disabling its actor or changing native AI.
            Buff.affect(p,Invisibility.class,60f);
            Rat s=rat(r,original+distance*w,100,true);
            Random.pushGenerator(48512L);
            try{waits(r,h,12);}finally{Random.popGenerator();}
            require(s.state==s.SLEEPING&&r.floor.distance(h.pos,s.pos)==distance,"native sleeper unaffected at exact owner Silent Steps threshold");
            h.move(original+w);r.party.refreshVision();
            Random.pushGenerator(48123L);
            try{for(int n=0;n<16&&s.state==s.SLEEPING;n++)waits(r,h,1);}finally{Random.popGenerator();}
            require(s.state!=s.SLEEPING,"actual native AI wakes one tile inside Silent Steps range");
            s.destroyWithoutRewards();h.move(original);p.move(peerCell);
            Invisibility.dispel(p);r.party.refreshVision();
            Rat other=rat(r,original+distance*w,100,true);
            Random.pushGenerator(84931L);
            try{for(int n=0;n<16&&other.state==other.SLEEPING;n++)waits(r,h,1);}finally{Random.popGenerator();}
            require(other.state!=other.SLEEPING,"unranked companion's actual visible presence can awaken sleeper");
            other.destroyWithoutRewards();r.party.refreshVision();
        }
        static float wear(CoopGeneratedRun r,Hero h,Hero p,Rat rat,int rank){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone m=stones(h),other=stones(p);
            float expected=100f/Math.round(5f*(1+(1+rank)/4f))+.001f,base=100f/5f+.001f;
            require(Math.abs(m.durabilityPerUse()-expected)<.001f&&Math.abs(other.durabilityPerUse()-base)<.001f,
                    "native exact owner wear formula "+m.durabilityPerUse()+"/"+other.durabilityPerUse());
            float before=m.normalDurabilityLeft(),peer=other.normalDurabilityLeft();
            int oldHP=rat.HP;action(r,h,Kind.THROW_MISSILE,RatkingStarterSmoke.handle(r,h,m),rat.pos);
            require(rat.HP<oldHP&&stones(h).quantity()==1&&Math.abs(stones(h).normalDurabilityLeft()-(before-expected))<.001f
                    &&stones(p).quantity()==2&&stones(p).normalDurabilityLeft()==peer,
                    "actual original landed stone and exact personal durable physical wear");
            return stones(h).normalDurabilityLeft();
        }
        static Bundle exercise(CoopGeneratedRun r,int seat,int rank){
            Rat target=prepare(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            train(r,h,rank);int center=target.pos;target.HP=1;
            float normal=h.peekAttackDelay();int refunds=0,paid=0,N=rank==1?12:3;
            for(int n=0;n<N;n++){
                if(n>0)target=rat(r,center,1,false);
                float spend=kill(r,h,p,target,38612L+n);
                if(Math.abs(spend)<.001f)refunds++;
                else if(Math.abs(spend-normal)<.001f)paid++;
                else throw new AssertionError("non-native free or normal attack time "+spend);
            }
            require(refunds>0&&(rank==1?paid>0:paid==0),"native first rank RNG and second rank certainty "+refunds+"/"+paid);
            Rat peerTarget=rat(r,center,1,false);float peerNormal=p.peekAttackDelay();
            require(Math.abs(kill(r,p,h,peerTarget,62341L)-peerNormal)<.001f,"peer unranked kill never gets refund");
            sleep(r,h,p,center,rank);
            Rat projectile=rat(r,center,500,false);float remaining=wear(r,h,p,projectile,rank);
            Bundle b=new Bundle();b.put("center",center);b.put("wear",remaining);b.put("projectile",projectile.id());return b;
        }
        /** Actual original ShadowClone diagnostic, without declaring that
         * the separate crown or Rogue's Silent Steps unlock is shipped. */
        static void cloneDiagnostic(CoopGeneratedRun r,int seat){
            CoopRogueSmoke.ShadowCloneSmoke.fixture(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            // Native actor-only fixture for this previously unported raw
            // talent; no new ordinary class/talent selection permission.
            h.talents.get(1).put(Talent.SILENT_STEPS,2);
            p.talents.get(1).put(Talent.SILENT_STEPS,0);
            CoopRogueSmoke.ShadowCloneSmoke.spawn(r,h);
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly clone=CoopRogueSmoke.ShadowCloneSmoke.clone(h);
            require(clone!=null&&CoopParty.summonOwner(clone)==h,"actual bound original clone");
            CoopTransitionSmoke.clearThreats(r);
            int center=CoopWandAreaSmoke.blastCenter(r);
            h.move(center-3);p.move(center+3);clone.move(center-2);
            Actor.rebaseCoopActor(clone,200f);Buff.affect(h,Invisibility.class,60f);Buff.affect(p,Invisibility.class,60f);
            Rat sleeper=rat(r,center,100,true);
            Random.pushGenerator(48321L);
            try{waits(r,h,12);}finally{Random.popGenerator();}
            require(sleeper.state==sleeper.SLEEPING,"actual owner rank hides only the real clone at two tiles");
            h.talents.get(1).put(Talent.SILENT_STEPS,0);p.talents.get(1).put(Talent.SILENT_STEPS,2);
            Random.pushGenerator(65231L);
            try{for(int n=0;n<16&&sleeper.state==sleeper.SLEEPING;n++)waits(r,h,1);}finally{Random.popGenerator();}
            require(sleeper.state!=sleeper.SLEEPING,"real clone cannot borrow unrelated peer's Silent Steps");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-pursuit-"),"0.3.2fix1",1006);
            if(args[1].equals("cloneDiagnostic")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){cloneDiagnostic(r,seat);}
                System.out.println("PASS native Shadow Clone exact Silent Steps owner diagnostic seat="+seat);return;
            }
            int rank=Integer.parseInt(args[1]);String mode=args[2],path=args[3];
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=st.read().getBundle("pursuit");
                    Rat projectile=(Rat)Actor.findById(b.getInt("projectile"));
                    require(h.rawTalentPoints(PURSUIT)==rank&&p.rawTalentPoints(PURSUIT)==0&&stones(h).quantity()==1&&stones(p).quantity()==2
                            &&Math.abs(stones(h).normalDurabilityLeft()-b.getFloat("wear"))<.001f&&projectile!=null,
                            "fresh exact grouped rank, stone physical quantity and actual owner wear");
                    projectile.HP=1;float normal=h.peekAttackDelay(),spent=kill(r,h,p,projectile,38612L);
                    require(rank==2?Math.abs(spent)<.001f:Math.abs(spent)<.001f||Math.abs(spent-normal)<.001f,
                            "actual native owner kill continues after fresh JVM");
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    Bundle b=exercise(r,seat,rank),checkpoint=r.checkpoint();checkpoint.put("pursuit",b);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(checkpoint);}
                }
            }
            System.out.println("PASS original Rat King Pursuit seat="+seat+" rank="+rank+" "+mode);
        }
    }
    /** Owner-private floor-arrival projection using actual earned POWER_WITHIN. */
    public static final class RatkingForesightSmoke {
        static boolean expected(CoopGeneratedRun r,int rank){
            if(!(r.floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)||Dungeon.branch!=0)return false;
            int remaining=r.floor.feeling==Level.Feeling.SECRETS?2:1;
            for(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room room:((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)r.floor).rooms())
                if(room instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom)remaining--;
            Random.pushGenerator(Dungeon.seedCurDepth()+1);
            try{return remaining<=0&&Random.Int(4)<2+rank;}finally{Random.popGenerator();}
        }
        static void check(CoopGeneratedRun r,int seat,boolean expected){
            require(r.party.floorForesight(seat)==expected&&!r.party.floorForesight(1-seat)
                    &&r.driver.journal().snapshot(seat).selfSecretHint==expected
                    &&!r.driver.journal().snapshot(1-seat).selfSecretHint,"exact owner-only native floor hint projection");
        }
        public static void prepare(CoopGeneratedRun r,int seat,int rank){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            while(h.lvl<8)h.earnExp(h.maxExp(),null);
            while(p.lvl<8)p.earnExp(p.maxExp(),null);
            RatkingAdmissionSmoke.invest(r,h,Talent.POWER_WITHIN,rank);
            require(h.pointsInTalent(Talent.ROGUES_FORESIGHT)==rank&&p.pointsInTalent(Talent.ROGUES_FORESIGHT)==0,"native mapped legally earned rank");
            check(r,seat,false);
            boolean positive=false;
            for(int depth=2;depth<=4;depth++){
                RatkingStarterSmoke.traverse(r,LevelTransition.Type.REGULAR_EXIT,depth);
                boolean next=expected(r,rank);check(r,seat,next);
                if(next){positive=true;break;}
            }
            require(positive,"real generated floor contains native positive hint");
            // The original deterministic seed scopes do not consume ambient RNG.
            Random.pushGenerator(334455L);int out;
            try{expected(r,rank);out=Random.Int(1000000);}finally{Random.popGenerator();}
            Random.pushGenerator(334455L);try{require(out==Random.Int(1000000),"hint native RNG isolation");}finally{Random.popGenerator();}
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-foresight-"),"0.3.2fix1",1006);
            if(mode.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    prepare(r,seat,rank);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(r.checkpoint());}
                }
            }else{
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    require(expected(r,rank),"same real generated regular floor on restart");
                    check(r,seat,true);
                    require(r.party.heroes()[seat].pointsInTalent(Talent.ROGUES_FORESIGHT)==rank,"persist actual rank");
                }
            }
            System.out.println("PASS original Rat King Foresight owner-private diagnostic seat="+seat+" rank="+rank+" "+mode);
        }
    }
    /** Real physical resin recipes and use with legally earned grouped rank. */
    public static final class RatkingResinSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin resin(Hero h){return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class);}
        static com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand ingredient(Hero h){return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost.class);}
        static com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand target(Hero h){return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning.class);}
        public static void prepare(CoopGeneratedRun r,int seat,int rank){
            Rat rat=RatkingRoyalMealSmoke.prepare(r,seat);int station=rat.pos;
            CoopTransitionSmoke.clearThreats(r);
            Level.set(station,Terrain.ALCHEMY);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            RatkingAdmissionSmoke.invest(r,h,Talent.POWER_WITHIN,rank);
            require(h.pointsInTalent(Talent.WAND_PRESERVATION)==rank&&peer.pointsInTalent(Talent.WAND_PRESERVATION)==0,"native legally earned grouped mapping");
            for(Hero a:new Hero[]{h,peer}){
                com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost f=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost();
                f.level(1);f.identify(false);
                // Original brewing needs curse knowledge, not a known level.
                if(a==h&&rank==2)f.levelKnown=false;
                require(f.collect(a.belongings.backpack),"physical native recipe wand");
                com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning w=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning();
                w.level(0);w.identify(false);w.curCharges=1;require(w.collect(a.belongings.backpack),"physical native target wand");
            }
            Dungeon.energy=20;r.party.refreshVision();require(CoopAlchemy.available(r.party,h)&&CoopAlchemy.available(r.party,peer),"actual authority station range");
        }
        static CoopWorldJournal.AlchemyPlanView plan(CoopGeneratedRun r,Hero h,Item ingredient){
            int id=RatkingStarterSmoke.handle(r,h,ingredient);
            for(CoopWorldJournal.AlchemyPlanView plan:r.driver.journal().snapshot(r.party.slotOf(h)).alchemyPlans)
                if(plan.materials().length==1&&plan.materials()[0]==id)return plan;
            throw new AssertionError("no private native wand recipe");
        }
        static void action(CoopGeneratedRun r,Hero h,Kind k,int a,int b,boolean valid){RatkingStarterSmoke.act(r,h,k,a,b,valid);}
        static void brew(CoopGeneratedRun r,Hero h,Hero peer,int rank){
            CoopWorldJournal.AlchemyPlanView own=plan(r,h,ingredient(h));
            require(own.cost==5,"native recipe energy cost five");
            int energy=Dungeon.energy;Item old=ingredient(h),other=ingredient(peer);
            if(other!=null){
                CoopWorldJournal.AlchemyPlanView foreign=plan(r,peer,other);
                require(foreign.cost==5,"native peer recipe energy cost five");
                action(r,h,Kind.ALCHEMY_PLAN,foreign.id,foreign.cost+1,false);
                require(Dungeon.energy==energy&&ingredient(h)==old&&resin(h)==null,"foreign plan not usable");
            }
            action(r,h,Kind.ALCHEMY_PLAN,own.id,own.cost+1,true);
            require(Dungeon.energy==energy-5&&ingredient(h)==null&&old.quantity()==0&&resin(h)!=null&&resin(h).quantity()==4+rank&&ingredient(peer)==other,"actual consumed native wand and exact owner resin reward");
            action(r,h,Kind.ALCHEMY_PLAN,own.id,own.cost+1,false);
            require(Dungeon.energy==energy-5&&resin(h).quantity()==4+rank,"stale plan cannot consume twice");
        }
        static void apply(CoopGeneratedRun r,Hero h,Hero p,int rank){
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand own=target(h),peer=target(p);
            int source=RatkingStarterSmoke.handle(r,h,resin(h)),target=RatkingStarterSmoke.handle(r,h,own),foreign=RatkingStarterSmoke.handle(r,p,peer);
            require(own.resinBonus==0&&peer.resinBonus==0,"native pre-use physical wands");
            action(r,h,Kind.RESIN_APPLY,source,foreign,false);
            CoopConsumableSmoke.waitDue(r,h);float before=Actor.absoluteTime()+h.cooldown(),pt=Actor.absoluteTime()+p.cooldown();
            int charges=own.curCharges,peerCharges=peer.curCharges;
            // The native one-turn action obeys the hero's original speed buff.
            Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed.class,10f);
            action(r,h,Kind.RESIN_APPLY,source,target,true);
            require(resin(h).quantity()==3+rank&&own.resinBonus==1&&own.curCharges==charges+1&&peer.resinBonus==0&&peer.curCharges==peerCharges
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before-.5f)<.001f&&Math.abs(Actor.absoluteTime()+p.cooldown()-pt)<.001f,
                    "original physical resin and charged wand, exact half-tick owner-only action under Speed");
            action(r,h,Kind.RESIN_APPLY,source,target,false);
            require(resin(h).quantity()==3+rank&&own.resinBonus==1,"stale source/target cannot replay");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-resin-"),"0.3.2fix1",1006);
            if(mode.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                    prepare(r,seat,rank);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];brew(r,h,p,rank);brew(r,p,h,0);apply(r,h,p,rank);
                    require(resin(p).quantity()==4,"peer unranked native yield");
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(r.checkpoint());}
                }
            }else{
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];require(resin(h).quantity()==3+rank&&resin(p).quantity()==4&&target(h).resinBonus==1&&target(p).resinBonus==0&&Dungeon.energy==10,"fresh JVM actual physical resin, target level, shared energy");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    action(r,h,Kind.RESIN_APPLY,RatkingStarterSmoke.handle(r,h,resin(h)),RatkingStarterSmoke.handle(r,h,target(h)),true);
                    require(resin(h).quantity()==1+rank&&target(h).resinBonus==2&&target(p).resinBonus==0,"fresh native second resin at exact cost two");
                    if(rank==1){
                        action(r,h,Kind.RESIN_APPLY,RatkingStarterSmoke.handle(r,h,resin(h)),RatkingStarterSmoke.handle(r,h,target(h)),false);
                        require(resin(h).quantity()==2&&target(h).resinBonus==2,"native insufficient third dose has no debit");
                    }else{
                        action(r,h,Kind.RESIN_APPLY,RatkingStarterSmoke.handle(r,h,resin(h)),RatkingStarterSmoke.handle(r,h,target(h)),true);
                        require(resin(h)==null&&target(h).resinBonus==3,"native final three-unit stack detached exactly once");
                        com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin next=new com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin();next.quantity(4);
                        require(next.collect(h.belongings.backpack),"physical excess test material");
                        action(r,h,Kind.RESIN_APPLY,RatkingStarterSmoke.handle(r,h,next),RatkingStarterSmoke.handle(r,h,target(h)),false);
                        require(next.quantity()==4&&target(h).resinBonus==3,"native maximum level safely denied");
                    }

                }
            }
            System.out.println("PASS original Rat King resin native custody diagnostic seat="+seat+" rank="+rank+" "+mode);
        }
    }
    /** Native personal POWER_WITHIN paths through legally earned rank. */
    public static final class RatkingPowerMechanicsSmoke {
        static void action(CoopGeneratedRun r,Hero h,Kind k,int source,int value,boolean valid){RatkingStarterSmoke.act(r,h,k,source,value,valid);}
        static com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor newArmor(Hero h,boolean rare){
            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor armor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
            armor.identify(false);armor.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential());
            require(armor.collect(h.belongings.backpack),"physical owned replacement armor");return armor;
        }
        static void transfer(CoopGeneratedRun r,Hero owner,Hero peer,int rank,boolean rare){
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor old=owner.belongings.armor;
            com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal seal=old.checkSeal();
            require(seal!=null&&seal.level()==0,"actual starter physical seal");
            old.upgrade();
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph glyph=rare?
                    new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection():
                    new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation();
            old.inscribe(glyph);
            require(seal.getGlyph()==glyph&&seal.level()==1,"native upgraded starter seal stores actual glyph");
            int base=old.trueLevel()-1;boolean transfers=rank==2||rank==1&&!rare;
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor dest=newArmor(owner,rare);
            action(r,owner,Kind.EQUIP_ITEM,RatkingStarterSmoke.handle(r,owner,dest),com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.ARMOR_TRANSFER_SEAL,true);
            require(owner.belongings.armor==dest&&dest.checkSeal()==seal&&old.checkSeal()==null&&old.trueLevel()==base&&dest.trueLevel()==1
                    &&(transfers?old.glyph==null&&dest.glyph==glyph:old.glyph==glyph&&dest.glyph instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential),
                    "native actual physical seal/glyph/level transfer by own rank "+rank+" rare="+rare);
            require(peer.belongings.armor.checkSeal()!=seal,"peer never receives transferred seal");
        }
        static void standalone(CoopGeneratedRun r,Hero h,Hero p,int rank){
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor equipped=h.belongings.armor;
            com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal seal=equipped.checkSeal(),other=p.belongings.armor.checkSeal();
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph original=equipped.glyph;
            int oldLevel=equipped.trueLevel();
            action(r,h,Kind.DETACH_SEAL,RatkingStarterSmoke.handle(r,p,p.belongings.armor),0,false);
            CoopConsumableSmoke.waitDue(r,h);
            float before=Actor.absoluteTime()+h.cooldown(),peer=Actor.absoluteTime()+p.cooldown();
            action(r,h,Kind.DETACH_SEAL,RatkingStarterSmoke.handle(r,h,equipped),0,true);
            require(equipped.checkSeal()==null&&equipped.trueLevel()==oldLevel-1&&h.belongings.backpack.contains(seal)&&seal.level()==1
                    &&(rank>0?seal.getGlyph()==original&&equipped.glyph==null:seal.getGlyph()==null&&equipped.glyph==original)
                    &&p.belongings.armor.checkSeal()==other
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.001f&&Math.abs(Actor.absoluteTime()+p.cooldown()-peer)<.001f,
                    "native actual standalone detach exact physical upgraded seal, own native rank, zero time");
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor dest=newArmor(h,false);
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph keep=dest.glyph;
            int source=RatkingStarterSmoke.handle(r,h,seal),foreign=RatkingStarterSmoke.handle(r,p,p.belongings.armor);
            require(seal.coopAffixMask(h,dest)==(rank>0&&original.getClass()!=keep.getClass()?3:1),"exact owner native glyph-conflict choice mask");
            action(r,h,Kind.AFFIX_SEAL,source,foreign,false);
            if(seal.coopAffixMask(h,dest)==3)
                action(r,h,Kind.AFFIX_SEAL_KEEP_GLYPH,source,RatkingStarterSmoke.handle(r,h,dest),true);
            else{
                action(r,h,Kind.AFFIX_SEAL_KEEP_GLYPH,source,RatkingStarterSmoke.handle(r,h,dest),false);
                action(r,h,Kind.AFFIX_SEAL,source,RatkingStarterSmoke.handle(r,h,dest),true);
            }
            require(dest.checkSeal()==seal&&dest.trueLevel()==1&&dest.glyph==keep&&seal.getGlyph()==keep&&!h.belongings.backpack.contains(seal)
                    &&p.belongings.armor.checkSeal()==other,"native standalone actual re-affix and keep armor glyph");
            action(r,h,Kind.DETACH_SEAL,RatkingStarterSmoke.handle(r,h,dest),0,true);
            require(dest.checkSeal()==null&&dest.trueLevel()==0&&h.belongings.backpack.contains(seal),"actual native unequipped armor detach");
            action(r,h,Kind.AFFIX_SEAL,RatkingStarterSmoke.handle(r,h,seal),RatkingStarterSmoke.handle(r,h,equipped),true);
            require(equipped.checkSeal()==seal&&equipped.trueLevel()==oldLevel&&!h.belongings.backpack.contains(seal),"physical original seal returned to actual equipped armor");
            if(rank==1){
                com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph rare=new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection();
                equipped.inscribe(rare);
                action(r,h,Kind.DETACH_SEAL,RatkingStarterSmoke.handle(r,h,equipped),0,true);
                require(equipped.glyph==rare&&seal.getGlyph()==null,"native rank1 cannot detach rare glyph");
                action(r,h,Kind.AFFIX_SEAL,RatkingStarterSmoke.handle(r,h,seal),RatkingStarterSmoke.handle(r,h,equipped),true);
                require(equipped.checkSeal()==seal&&equipped.glyph==rare,"native rare glyph retained on its actual armor");
            }
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand wand(Hero h,int n){
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand w=n==0?new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost()
                    :n==1?new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning():new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion();
            w.identify(false);require(w.collect(h.belongings.backpack),"physical new wand");return w;
        }
        static int quote(CoopGeneratedRun r,Hero h,Item staff,Item selected){
            int sh=RatkingStarterSmoke.handle(r,h,staff),wh=RatkingStarterSmoke.handle(r,h,selected);
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(r.party.slotOf(h)).inventory)if(row.handle==sh){
                int[] offers=row.staffImbueOffers();for(int i=0;i<offers.length;i+=3)if(offers[i]==wh)return offers[i+1];
            }
            throw new AssertionError("actual private staff imbue quote");
        }
        static void imbue(CoopGeneratedRun r,Hero h,int rank){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff=RatkingStarterSmoke.staff(h);
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand old=staff.wand(),selected=wand(h,0);
            action(r,h,Kind.STAFF_IMBUE,RatkingStarterSmoke.handle(r,h,staff),quote(r,h,staff,selected),true);
            require(staff.wand()==selected&&!h.belongings.backpack.contains(selected)&&h.belongings.backpack.contains(old)==(rank>0)
                    &&(rank==0?h.buff(Talent.WandPreservationCounter.class)==null:h.buff(Talent.WandPreservationCounter.class).count()==1&&old.level()==0),
                    "native first wand preserved only by actual own rank");
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand second=wand(h,1);
            action(r,h,Kind.STAFF_IMBUE,RatkingStarterSmoke.handle(r,h,staff),quote(r,h,staff,second),true);
            require(staff.wand()==second&&!h.belongings.backpack.contains(selected),"native second imbue consumes old physical wand");
            int lvl=h.lvl;h.earnExp(h.maxExp(),null);
            require(h.lvl>lvl&&(rank==2?h.buff(Talent.WandPreservationCounter.class)==null:rank==1?h.buff(Talent.WandPreservationCounter.class)!=null:true),
                    "native rank2 only own refill upon actual level up");
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand third=wand(h,2);
            action(r,h,Kind.STAFF_IMBUE,RatkingStarterSmoke.handle(r,h,staff),quote(r,h,staff,third),true);
            require(staff.wand()==third&&h.belongings.backpack.contains(second)==(rank==2),"native post-level physical old wand only rank2 preserved");
        }
        static void step(CoopGeneratedRun r,Hero h,int rank,int target){
            Level.set(target,Terrain.GRASS);r.party.refreshVision();
            action(r,h,Kind.CELL,target,0,true);
            require(h.pos==target,"actual native grass move");
            Talent.RejuvenatingStepsCooldown cool=h.buff(Talent.RejuvenatingStepsCooldown.class);
            Talent.RejuvenatingStepsFurrow counter=h.buff(Talent.RejuvenatingStepsFurrow.class);
            if(rank==0)require(cool==null&&counter==null,"unranked native peer no grass recursion");
            else require(cool!=null&&counter!=null&&Math.abs(counter.count()-(3-rank))<.001f
                    &&cool.cooldown()>0&&cool.cooldown()<=15-5*rank+.001f
                    &&Math.abs(cool.iconFadePercent()-Math.min(1f,cool.visualcooldown()/(15-5*rank)))<.001f,
                    "actual owner native grass counter and cooldown "+(cool==null?-1:cool.cooldown()));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);String mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-power-mechanics-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(st.read())){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    require(h.pointsInTalent(Talent.POWER_WITHIN)==rank&&p.pointsInTalent(Talent.POWER_WITHIN)==0&&h.belongings.armor.checkSeal()!=null&&p.belongings.armor.checkSeal()!=null
                            &&h.belongings.armor.checkSeal().level()==1&&h.belongings.armor.checkSeal().getGlyph()!=null&&h.belongings.armor.glyph!=null&&h.belongings.armor.checkSeal().getGlyph().getClass()==h.belongings.armor.glyph.getClass()
                            &&p.belongings.armor.checkSeal().level()==1&&p.belongings.armor.checkSeal().getGlyph()!=null&&p.belongings.armor.glyph!=null&&p.belongings.armor.checkSeal().getGlyph().getClass()==p.belongings.armor.glyph.getClass()
                            &&RatkingStarterSmoke.staff(h).wand() instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion
                            &&h.buff(Talent.WandPreservationCounter.class)!=null&&p.buff(Talent.WandPreservationCounter.class)==null
                            &&h.buff(Talent.RejuvenatingStepsFurrow.class)!=null&&h.buff(Talent.RejuvenatingStepsCooldown.class)!=null
                            &&p.buff(Talent.RejuvenatingStepsCooldown.class)==null,"fresh JVM exact physical seal/glyph/wand and personal native grass cooldown");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor=h.belongings.armor;
                    com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal seal=armor.checkSeal();
                    action(r,h,Kind.DETACH_SEAL,RatkingStarterSmoke.handle(r,h,armor),0,true);
                    require(h.belongings.backpack.contains(seal)&&armor.checkSeal()==null&&p.belongings.armor.checkSeal()!=seal,"real fresh JVM seal custody continues");
                    action(r,h,Kind.AFFIX_SEAL,RatkingStarterSmoke.handle(r,h,seal),RatkingStarterSmoke.handle(r,h,armor),true);
                    require(armor.checkSeal()==seal&&armor.trueLevel()==1,"fresh JVM real re-affix");
                }
                System.out.println("PASS native Rat King POWER_WITHIN seal/wand/grass diagnostic seat="+seat+" rank="+rank+" read");return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                Rat rat=RatkingRoyalMealSmoke.prepare(r,seat);int center=rat.pos,w=r.floor.width();CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];RatkingAdmissionSmoke.invest(r,h,Talent.POWER_WITHIN,rank);
                require(CoopParty.portedTalent(Talent.POWER_WITHIN)&&h.pointsInTalent(Talent.RUNIC_TRANSFERENCE)==rank
                        &&h.pointsInTalent(Talent.WAND_PRESERVATION)==rank&&h.pointsInTalent(Talent.REJUVENATING_STEPS)==rank,"actual legally earned mapped group");
                transfer(r,h,p,rank,rank==2);transfer(r,p,h,0,false);
                standalone(r,h,p,rank);standalone(r,p,h,0);
                imbue(r,h,rank);imbue(r,p,0);
                step(r,h,rank,center-1+w);step(r,p,0,center+1+w);
                require(h.buff(Talent.RejuvenatingStepsCooldown.class)!=null&&p.buff(Talent.RejuvenatingStepsCooldown.class)==null,"private owner grass cooldown no peer borrowing");
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore st=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(path))){st.write(r.checkpoint());}
            }
            System.out.println("PASS native Rat King POWER_WITHIN seal/wand/grass diagnostic seat="+seat+" rank="+rank+" write");
        }
    }
    /** Native non-Warrior Runic Transference is also armor glyph loss protection. */
    public static final class RatkingRunicUpgradeSmoke {
        static boolean upgrade(CoopGeneratedRun r,Hero h,com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor,int level,long seed){
            armor.level(level);armor.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation());
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade();
            scroll.identify(false);require(scroll.collect(h.belongings.backpack),"actual physical upgrade scroll");
            Item physical=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade.class);
            require(physical!=null&&physical.quantity()==1,"own exact native scroll");
            CoopConsumableSmoke.waitDue(r,h);
            Random.pushGenerator(seed);
            try{RatkingStarterSmoke.act(r,h,Kind.READ_TARGET_SCROLL,RatkingStarterSmoke.handle(r,h,physical),RatkingStarterSmoke.handle(r,h,armor),true);}
            finally{Random.popGenerator();}
            require(armor.trueLevel()==level+1&&h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade.class)==null,
                    "native actual +1 physical armor and consumed scroll");
            return armor.glyph!=null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-runic-upgrade-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                RatkingRoyalMealSmoke.prepare(r,seat);CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];RatkingAdmissionSmoke.invest(r,h,Talent.POWER_WITHIN,rank);
                com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor own=RatkingPowerMechanicsSmoke.newArmor(h,false),other=RatkingPowerMechanicsSmoke.newArmor(p,false);
                int level=4+rank;boolean observed=false;
                for(long seed=0;seed<48;seed++){
                    boolean peer=upgrade(r,p,other,level,seed);
                    require(upgrade(r,h,own,level,seed),"native ranked non-Warrior glyph protection at +"+level);
                    if(!peer){observed=true;break;}
                }
                require(observed,"actual unrated peer originally loses glyph under native probability");
            }
            System.out.println("PASS native Rat King Runic Transference real upgrade diagnostic seat="+seat+" rank="+rank);
        }
    }
    /** Actual isolated candidate base-class admission, not the mixed KING.
     * Uses the existing generated D1-D11 native boss fixture. Damage/HP and
     * experience are controlled test inputs; floors, boss phases, rewards,
     * point availability and all investments are the real original paths. */
    public static final class RatkingAdmissionSmoke {
        public static final Talent[] GROUPS={Talent.ROYAL_PRIVILEGE,Talent.ROYAL_INTUITION,Talent.KINGS_WISDOM,Talent.NOBLE_CAUSE,
                Talent.RK_ROYAL_MEAL,Talent.RESTORATION,Talent.POWER_WITHIN,Talent.KINGS_VISION,Talent.PURSUIT};
        private static final Talent[][] MAPPED={
                {Talent.HEARTY_MEAL,Talent.EMPOWERING_MEAL,Talent.CACHED_RATIONS,Talent.NATURES_BOUNTY,Talent.STRENGTHENING_MEAL},
                {Talent.VETERANS_INTUITION,Talent.SCHOLARS_INTUITION,Talent.THIEFS_INTUITION,Talent.SURVIVALISTS_INTUITION,Talent.ADVENTURERS_INTUITION},
                {Talent.PROVOKED_ANGER,Talent.LINGERING_MAGIC,Talent.SUCKER_PUNCH,Talent.FOLLOWUP_STRIKE,Talent.PATIENT_STRIKE},
                {Talent.IRON_WILL,Talent.BACKUP_BARRIER,Talent.PROTECTIVE_SHADOWS,Talent.NATURES_AID,Talent.AGGRESSIVE_BARRIER},
                {Talent.IRON_STOMACH,Talent.ENERGIZING_MEAL,Talent.MYSTICAL_MEAL,Talent.INVIGORATING_MEAL,Talent.FOCUSED_MEAL},
                {Talent.LIQUID_WILLPOWER,Talent.INSCRIBED_POWER,Talent.INSCRIBED_STEALTH,Talent.LIQUID_NATURE,Talent.LIQUID_AGILITY},
                {Talent.RUNIC_TRANSFERENCE,Talent.WAND_PRESERVATION,Talent.ROGUES_FORESIGHT,Talent.REJUVENATING_STEPS},
                {Talent.IMPROVISED_PROJECTILES,Talent.ARCANE_VISION,Talent.WIDE_SEARCH,Talent.HEIGHTENED_SENSES},
                {Talent.LETHAL_MOMENTUM,Talent.SILENT_STEPS,Talent.DURABLE_PROJECTILES}};
        // Both legal unboosted budgets, T1 five / T2 six. Reversing the
        // loadouts covers every group to rank two in both actual seats.
        private static final int[][] PROFILES={{2,2,1,0,2,2,2,0,0},{1,0,2,2,0,0,2,2,2}};
        public static int rank(int pattern,int index){return PROFILES[pattern][index];}
        public static void invest(CoopGeneratedRun r,Hero h,Talent t,int rank){
            int tier=0;
            for(int i=0;i<h.talents.size();i++)if(h.talents.get(i).containsKey(t)){tier=i+1;break;}
            require(h.heroClass==HeroClass.RATKING&&tier>0&&tier<=2&&h.rawTalentPoints(t)==0
                    &&CoopParty.portedTalent(t),"actual base Rat King legal talent slot "+t);
            int budget=h.talentPointsAvailable(tier);
            require(budget>=rank,"real earned points "+t);
            for(int n=0;n<rank;n++){
                CoopConsumableSmoke.waitDue(r,h);
                require(r.party.canUpgradeCoopTalent(h,t.ordinal()+1,n),"native current legal rank "+t+" "+n);
                RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,n,true);
            }
            require(h.rawTalentPoints(t)==rank&&h.talentPointsAvailable(tier)==budget-rank,
                    "native rank and individual point debit "+t);
        }
        static void verify(CoopGeneratedRun r,Hero h,int pattern){
            require(h.heroClass==HeroClass.RATKING&&h.subClass==HeroSubClass.NONE&&h.talentPointsAvailable(1)==0
                    &&h.talentPointsAvailable(2)==0&&h.talentPointsAvailable(3)==0,"native Rat King base legal budgets exhausted, KING not selected");
            for(int i=0;i<GROUPS.length;i++){
                int rank=rank(pattern,i);
                require(h.rawTalentPoints(GROUPS[i])==rank,"actual native persisted rank "+GROUPS[i]);
                for(Talent sub:MAPPED[i])require(h.rawTalentPoints(sub)==0&&h.pointsInTalent(sub)==rank,
                        "original mapped rank, never directly invested "+sub);
            }
            require(!CoopParty.portedSubclass(HeroSubClass.KING)&&!r.party.canChooseSubclass(h,HeroSubClass.KING),
                    "real mastery entitlement does not expose unported KING");
        }
        static void denyMastery(CoopGeneratedRun r,Hero h){
            RatkingStarterSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.KING.ordinal()+1,0,false);
            RatkingStarterSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.BATTLEMAGE.ordinal()+1,0,false);
            RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.RK_BATTLEMAGE.ordinal()+1,0,false);
            RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.HEARTY_MEAL.ordinal()+1,0,false);
            require(h.subClass==HeroSubClass.NONE,"no unported nor foreign specialization or mapped investment");
        }
        public static void level(CoopGeneratedRun r){
            for(Hero h:r.party.heroes())while(h.lvl<12)h.earnExp(h.maxExp(),null);
        }
        public static void prepare(CoopGeneratedRun r){
            RatkingStarterSmoke.verifyStarter(r,0,true);RatkingStarterSmoke.verifyStarter(r,1,true);
            CoopTransitionSmoke.clearThreats(r);
            for(Hero h:r.party.heroes()){
                require(!r.party.canUpgradeCoopTalent(h,Talent.POWER_WITHIN.ordinal()+1,0)
                    &&!r.party.canChooseSubclass(h,HeroSubClass.KING),"no early allocated points or KING");
                denyMastery(r,h);
            }
            CoopTenguSmoke.MasterySmoke.prepareUnlocked(r);
            require(Dungeon.depth==11&&r.party.masteryUnlocked()&&r.party.ledger().seals()==1,"actual D10 mask/ash entitlement and generated D11");
            level(r);CoopTransitionSmoke.clearThreats(r);r.party.refreshVision();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];Path path=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-admission-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path);CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    require(Dungeon.depth==11&&r.party.masteryUnlocked(),"fresh JVM actual native D11 and mastery entitlement");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];verify(r,h,i==seat?0:1);denyMastery(r,h);
                        require(RatkingStarterSmoke.staff(h).wand()!=null&&RatkingStarterSmoke.cloak(h)!=null&&RatkingStarterSmoke.bow(h)!=null,
                                "fresh actual personal starter physical gear");
                    }
                    RatkingStarterSmoke.traverse(r,LevelTransition.Type.REGULAR_EXIT,12);
                    for(int i=0;i<2;i++)verify(r,r.party.heroes()[i],i==seat?0:1);
                }
            }else if(mode.equals("forged")){
                // Explicit invalid checkpoint witness, never part of a
                // production room. A closed runtime may not load via save.
                Bundle bad;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.RATKING,HeroClass.RATKING)){
                    r.party.heroes()[seat].subClass=HeroSubClass.KING;
                    bad=r.checkpoint();
                }
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(bad)){
                    throw new AssertionError("closed KING must not be admitted from a checkpoint");
                }catch(java.io.IOException expected){
                    require(expected.getCause() instanceof IllegalArgumentException&&Dungeon.hero==null&&CoopParty.active()==null,
                            "invalid restored native specialization rejected safely");
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.RATKING,HeroClass.RATKING)){
                    prepare(r);
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i],p=r.party.heroes()[1-i];int pattern=i==seat?0:1;
                        for(int t=0;t<GROUPS.length;t++){
                            int peer=p.rawTalentPoints(GROUPS[t]);
                            if(rank(pattern,t)>0)invest(r,h,GROUPS[t],rank(pattern,t));
                            require(p.rawTalentPoints(GROUPS[t])==peer,"legal rank investment never changes peer");
                        }
                        verify(r,h,pattern);denyMastery(r,h);
                        for(Talent t:GROUPS)RatkingStarterSmoke.act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,h.rawTalentPoints(t),false);
                    }
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(r.checkpoint());}
                }
            }
            System.out.println("PASS actual candidate Rat King base class legal tier-one/two allocation, closed KING, "+mode+" seat="+seat);
        }
    }
    /** Rejuvenating Steps preserves original no-regeneration and 200-grass
     * furrow limits on the owning actor, not the global primary hero. */
    public static final class RatkingGrassLimitsSmoke {
        static Talent.RejuvenatingStepsFurrow count(Hero h){return h.buff(Talent.RejuvenatingStepsFurrow.class);}
        static Talent.RejuvenatingStepsCooldown cool(Hero h){return h.buff(Talent.RejuvenatingStepsCooldown.class);}
        static void move(CoopGeneratedRun r,Hero h,int cell){
            Level.set(cell,Terrain.GRASS);r.party.refreshVision();
            RatkingStarterSmoke.act(r,h,Kind.CELL,cell,0,true);
            require(h.pos==cell,"actual movement on original grass");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-grass-limits-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                Rat rat=RatkingRoyalMealSmoke.prepare(r,seat);int center=rat.pos,w=r.floor.width();CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                RatkingAdmissionSmoke.invest(r,h,Talent.POWER_WITHIN,rank);
                RatkingAdmissionSmoke.invest(r,p,Talent.POWER_WITHIN,rank);
                // Controlled distinct original lock allowances. Both actors have
                // the same legal talent; only the depleted owner's regen stops.
                boolean wasLocked=r.floor.locked;r.floor.locked=true;
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lockH=Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lockP=Buff.affect(p,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
                lockH.removeTime(100);
                require(!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration.regenOn(h)
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration.regenOn(p),"independent native regeneration allowances");
                move(r,h,center-1+w);
                require(count(h)==null&&cool(h)!=null&&count(p)==null,"native non-regenerating grass furrow does not add counter, own cooldown");
                move(r,p,center+1+w);
                require(count(p)!=null&&count(p).count()==3-rank&&cool(p)!=null&&count(h)==null,"same floor peer retains ordinary regenerating grass");
                r.floor.locked=wasLocked;lockH.detach();lockP.detach();
                for(int n=0;cool(h)!=null&&n<16;n++)RatkingStarterSmoke.act(r,h,Kind.WAIT,-1,0,true);
                require(cool(h)==null&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration.regenOn(h),"native scheduled cooldown expiry, no reset");
                // Bound fixture sets only a long-run tally; actual terrain and
                // clock action must still be native and stop generating more.
                Buff.count(h,Talent.RejuvenatingStepsFurrow.class,200);
                move(r,h,center-1);
                require(count(h)!=null&&count(h).count()==200&&cool(h)!=null&&count(p).count()==3-rank,
                        "actual native 200-grass cap only owner, still native cooldown");
            }
            System.out.println("PASS actual Rat King Rejuvenating Steps original lock, cooldown expiry and cap seat="+seat+" rank="+rank);
        }
    }

    /** This checks the private authority memory foundation, NOT a live
     * hardcore policy. Public normal frames remain team-wide. */
    public static final class PersonalMapMemorySmoke {
        public static int[] disjointFixture(CoopGeneratedRun r,int seat,boolean enemy){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int origin=h.pos,entry=r.floor.entrance(),exit=r.floor.exit(),remote=-1;
            int[] a=r.party.personalTerrain(seat),b=r.party.personalTerrain(1-seat);
            for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.discoverable[i]&&r.floor.passable[i]
                    &&r.floor.map[i]==Terrain.EMPTY&&r.floor.traps.get(i)==null&&r.floor.heaps.get(i)==null
                    &&Actor.findChar(i)==null&&a[i]<0&&b[i]<0&&r.floor.distance(entry,i)>r.floor.viewDistance+2
                    &&r.floor.distance(exit,i)>r.floor.viewDistance+2){remote=i;break;}
            require(remote>=0,"actual generated remote corridor");
            CoopFirstShopSmoke.moveFixture(r,h,remote);r.party.refreshVision();
            require(!peer.fieldOfView[remote]&&!h.fieldOfView[peer.pos],"actual disjoint seats");
            int target=-1;
            for(int n:PathFinder.NEIGHBOURS8){
                int i=remote+n;
                if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]&&r.floor.traps.get(i)==null
                        &&r.floor.heaps.get(i)==null&&Actor.findChar(i)==null&&h.fieldOfView[i]&&!peer.fieldOfView[i]
                        &&r.party.personalTerrain(1-seat)[i]<0){target=i;break;}
            }
            require(target>=0,"private adjacent target on actual generated map");
            int ratId=-1;
            if(enemy){
                Rat rat=CoopWandAreaSmoke.rat(r,target,400,400);
                Actor.rebaseCoopActor(rat,180f);ratId=rat.id();
            }
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(7),target);
            r.party.refreshVision();
            require(h.fieldOfView[target]&&!peer.fieldOfView[target]&&r.floor.heroFOV[target]
                    &&r.party.personalTerrain(1-seat)[target]<0,"native union retained, private view disjoint");
            return new int[]{remote,peer.pos,target,ratId};
        }

        public static int[] knowledgeFixture(CoopGeneratedRun r,int seat,boolean separated){
            int target=-1;
            if(separated)target=disjointFixture(r,seat,false)[2];
            else{
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
                for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                        &&r.floor.traps.get(i)==null&&r.floor.plants.get(i)==null&&r.floor.heaps.get(i)==null
                        &&r.floor.getTransition(i)==null&&Actor.findChar(i)==null&&a.fieldOfView[i]&&b.fieldOfView[i]
                        &&r.floor.distance(a.pos,i)<=3&&r.floor.distance(b.pos,i)<=3){target=i;break;}
            }
            require(target>=0,"actual native visible effect target");
            int[] images=new int[9];images[8]=target;
            for(Hero h:r.party.heroes()){
                Item[] items={new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),
                        new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame(),
                        new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste().quantity(2),
                        new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror().quantity(2),
                        new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste(),
                        new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost(),
                        new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify().quantity(3),
                        new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity().quantity(2)};
                items[4].level(2);items[5].level(1);
                for(int i=0;i<items.length;i++){
                    require(items[i].collect(h.belongings.backpack),"exact original physical type fixture "+i);
                    images[i]=items[i].image();
                }
            }
            r.party.refreshVision();
            if(!separated){
                Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion potion=owner.belongings.getItem(
                        com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity.class);
                int valid=-1;
                for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&Actor.findChar(i)==null
                        &&owner.fieldOfView[i]&&peer.fieldOfView[i]&&r.floor.distance(owner.pos,i)<=3
                        &&r.floor.heaps.get(i)==null&&r.floor.getTransition(i)==null&&potion.canThrowForCoop(owner,i)){valid=i;break;}
                require(valid>=0,"actual clear native ballistic route to shared visible cell");
                images[8]=valid;
            }
            return images;
        }
        static java.util.Set<Class<?>> knownPersonalTypes(CoopGeneratedRun r,Hero owner){
            java.util.Set<Class<?>> known=new java.util.LinkedHashSet<>();
            for(com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category cat:new com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category[]{
                    com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.POTION,
                    com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.SCROLL,
                    com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.RING,
                    com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WAND})
                for(Class<?> type:cat.classes)if(r.party.knowsType(owner,type))known.add(type);
            return known;
        }
        public static int[] knowledgeDivinationFixture(CoopGeneratedRun r,int learner){
            int[] proof=new int[3];
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[learner],peer=r.party.heroes()[1-learner];
            for(Hero h:r.party.heroes()){
                Item item=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination().quantity(2);
                require(item.collect(h.belongings.backpack)&&item.isIdentified(),"actual exotic canonical native ScrollOfIdentify identity");
                proof[0]=item.image();
            }
            proof[1]=knownPersonalTypes(r,owner).size();proof[2]=knownPersonalTypes(r,peer).size();
            return proof;
        }
        public static void verifyKnowledgeDivination(CoopGeneratedRun r,int learner,int[] proof){
            Hero owner=r.party.heroes()[learner],peer=r.party.heroes()[1-learner];
            require(knownPersonalTypes(r,owner).size()==proof[1]+4&&knownPersonalTypes(r,peer).size()==proof[2],
                    "native divination learns four actual new canonical types only for its reader");
            CoopParty.DivinationReport report=r.party.divinationReport(learner);
            require(report.serial==1&&report.names.size()==4&&r.party.divinationReport(1-learner).serial==0,
                    "native private receipt and actual discovery memory agree");
            require(new java.util.HashSet<>(report.names).size()==4,"native divination resolves four different names");
        }
        /** Authentic owner drink, then native disjoint sight fixture shared by TCP and GL.
         * Position/item fixture setup is test only; production knowledge/FOV stay untouched. */
        public static int[] knowledgeGraphicalFixture(CoopGeneratedRun r,int learner){
            int[] i=knowledgeFixture(r,learner,false);
            Hero owner=r.party.heroes()[learner],peer=r.party.heroes()[1-learner];
            for(int n=0;n<2;n++)r.party.inputs().setConnected(n,true);
            Item pot=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste.class);
            CoopEquipmentSmoke.act(r,owner,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(r,owner,pot),0,true);
            require(pot.quantity()==1&&pot.isIdentified(),"actual native private discovery and consumption");
            for(Hero h:r.party.heroes())h.quickSlots().setSlot(2,h.belongings.getItem(
                    com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste.class));
            int[] sight=disjointFixture(r,learner,true);
            // Place the second viewer on a genuine nearby room behind occlusion so
            // the hidden target lies INSIDE both GL viewport bounds, not merely offscreen.
            int original=peer.pos,near=-1,best=1000;
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.heaps.get(c)==null
                    &&Actor.findChar(c)==null&&!owner.fieldOfView[c]&&r.floor.distance(c,sight[2])<=8){
                boolean[] probe=new boolean[r.floor.length()];peer.pos=c;
                try{r.floor.updateFieldOfView(peer,probe);}finally{peer.pos=original;}
                int d=r.floor.distance(c,sight[2]);
                if(!probe[sight[2]]&&!probe[owner.pos]&&d<best){near=c;best=d;}
            }
            require(near>=0,"actual occluded target lies inside both graphical viewports");
            CoopFirstShopSmoke.moveFixture(r,peer,near);r.party.refreshVision();
            require(!peer.fieldOfView[sight[2]]&&!owner.fieldOfView[peer.pos]&&!peer.fieldOfView[owner.pos]
                    &&r.party.personalTerrain(1-learner)[sight[2]]<0,"actual native near but mutually undisclosed positions");
            r.party.inputs().setConnected(0,false);r.party.inputs().setConnected(1,false);
            return new int[]{sight[0],peer.pos,sight[2],sight[3],i[2]};
        }

        public static int[] knowledgeLostFixture(CoopGeneratedRun r,int learner){
            int[] im=knowledgeFixture(r,learner,false);
            Hero h=r.party.heroes()[learner],peer=r.party.heroes()[1-learner];
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            Item pot=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste.class);
            Item scroll=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror.class);
            CoopEquipmentSmoke.act(r,h,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(r,h,pot),0,true);
            CoopEquipmentSmoke.act(r,h,Kind.READ_SCROLL,CoopItemTransferSmoke.handle(r,h,scroll),0,true);
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,peer,c);
            require(h.belongings.selectKeptForCoop(h.belongings.weapon(),h.belongings.armor()),"real native retained gear selection");
            Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory.class);
            require(h.belongings.lostInventory()&&!h.belongings.contains(pot)&&!h.belongings.contains(scroll)
                    &&r.party.ownerOf(pot)==h&&r.party.ownerOf(scroll)==h&&r.party.knowsType(h,pot.getClass())
                    &&r.party.knowsType(h,scroll.getClass()),"native locked owned items, personal type memory retained");
            r.floor.drop(com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.forCoop(h),c);r.party.refreshVision();
            require(r.floor.heaps.get(c)!=null&&r.floor.heaps.get(c).peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack,
                    "actual owner-bound physical recovery marker");
            im[8]=c;
            r.party.inputs().setConnected(0,false);r.party.inputs().setConnected(1,false);
            return im;
        }
        public static int[] knowledgeShopFixture(CoopGeneratedRun r,int learner){
            int[] im=knowledgeFixture(r,learner,false);Hero[] heroes=r.party.heroes();Hero owner=heroes[learner];
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            Item haste=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste.class);
            CoopEquipmentSmoke.act(r,owner,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(r,owner,haste),0,true);
            for(int depth=1;depth<5;depth++)transition(r,LevelTransition.Type.REGULAR_EXIT,depth+1);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo
                        ||"WarriorBoss".equals(m.getClass().getSimpleName())){boss=m;break;}
            require(boss!=null&&boss.isAlive(),"actual D5 boss");
            CoopFirstShopSmoke.moveFixture(r,owner,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
            CoopFirstShopSmoke.damageBoss(r,boss,owner,1);CoopFirstShopSmoke.damageBoss(r,boss,owner,10000);
            require(!boss.isAlive()&&!r.floor.locked,"actual native boss terminal death for shop fixture");
            int key=CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey.class);
            CoopFirstShopSmoke.moveFixture(r,owner,key);CoopFirstShopSmoke.act(r,owner,Kind.PICKUP_KEY,-1);
            int lock=-1;
            for(int c=0;c<r.floor.length();c++)if(r.floor.map[c]==Terrain.LOCKED_EXIT){lock=c;break;}
            require(lock>=0,"actual locked exit");CoopFirstShopSmoke.moveFixture(r,owner,CoopTransitionSmoke.adjacent(r.floor,lock));
            CoopFirstShopSmoke.act(r,owner,Kind.UNLOCK,lock);require(r.floor.map[lock]==Terrain.UNLOCKED_EXIT,"native exit unlock");
            transition(r,LevelTransition.Type.REGULAR_EXIT,6);
            require(Dungeon.depth==6,"actual native first shop floor");
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper shop=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper){shop=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper)m;break;}
            require(shop!=null,"native generated merchant");int shopCell=shop.pos;
            for(Hero h:heroes)CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,shopCell));
            r.party.refreshVision();
            require(heroes[0].fieldOfView[shopCell]&&heroes[1].fieldOfView[shopCell]&&r.floor.adjacent(heroes[0].pos,shopCell)
                    &&r.floor.adjacent(heroes[1].pos,shopCell),"both actual recipients see native shop");
            require(r.party.knowsType(owner,haste.getClass())&&!r.party.knowsType(heroes[1-learner],haste.getClass()),"private knowledge survives native multi-floor travel");
            // Select a real generated original stock type whose native value
            // rises when known. No replacement stock or added merchant.
            com.shatteredpixel.shatteredpixeldungeon.items.Heap physical=null;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:r.floor.heaps.valueList()){
                if(heap.type!=com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.FOR_SALE||heap.peek()==null)continue;
                Item candidate=heap.peek();Class<?> type=candidate.getClass();
                if(!r.party.hasPrivateTypeKnowledge(type)||r.party.knowsType(heroes[1-learner],type))continue;
                int unknown=0,known=0;
                if(candidate instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion){
                    unknown=com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion.value(type,1,false);
                    known=com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion.value(type,1,true);
                }else if(candidate instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll){
                    unknown=com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll.value(type,1,false);
                    known=com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll.value(type,1,true);
                }
                if(known>unknown&&unknown>0){physical=heap;break;}
            }
            require(physical!=null,"real generated original stock with knowledge-dependent native value");
            Item original=physical.peek();
            if(!r.party.knowsType(owner,original.getClass())){
                Item duplicate=com.watabou.utils.Reflection.newInstance(original.getClass());
                require(duplicate.collect(owner.belongings.backpack),"actual physical duplicate for native identify");
                // A native inventory stack may merge; resolve the actual owned object.
                Item target=null;
                for(Item item:owner.belongings)if(item.getClass()==duplicate.getClass()){target=item;break;}
                Item identify=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify.class);
                require(target!=null&&identify!=null,"native identify target and scroll");
                CoopEquipmentSmoke.act(r,owner,Kind.READ_TARGET_SCROLL,CoopItemTransferSmoke.handle(r,owner,identify),
                        CoopItemTransferSmoke.handle(r,owner,target),true);
            }
            final com.shatteredpixel.shatteredpixeldungeon.items.Heap stock=physical;
            int neutral=r.party.withNeutralMarketKnowledge(stock::salePrice);
            require(r.party.withKnowledgeView(owner,stock::salePrice)>neutral
                    &&r.party.withKnowledgeView(heroes[1-learner],stock::salePrice)==neutral,
                    "actual original native stock value differs only when privately known");
            for(Hero h:heroes){
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband arm=CoopArmbandSmoke.band(10);
                require(arm.collect(h.belongings.backpack),"native physical thief artifact");
                CoopEquipmentSmoke.equip(r,h,arm,CoopEquipment.ARTIFACT);arm.fillBattleCharge();
            }
            int[] proof=java.util.Arrays.copyOf(im,12);
            proof[9]=r.party.withKnowledgeView(heroes[1-learner],original::image);
            proof[10]=neutral;
            proof[11]=r.party.withNeutralMarketKnowledge(()->((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband)
                    heroes[1-learner].belongings.artifact).coopShopChargeCost(heroes[1-learner],original));
            require(proof[11]>0,"actual native neutral theft cost");
            r.party.refreshVision();
            r.party.inputs().setConnected(0,false);r.party.inputs().setConnected(1,false);
            return proof;
        }
        public static void verifyKnowledgeDescriptions(CoopGeneratedRun r,int learner,boolean privateMode){
            Hero owner=r.party.heroes()[learner],peer=r.party.heroes()[1-learner];
            Item a=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror.class);
            Item b=peer.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror.class);
            require(a!=null&&b!=null&&a.isIdentified()&&b.isIdentified()!=privateMode
                    &&a.name().equals(a.trueName())&&(b.name().equals(b.trueName())!=privateMode),"actual private scroll name/type knowledge");
            require(a.desc().equals(b.desc())!=privateMode,"native unidentified scroll description");
            Item pot=peer.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste.class);
            require(pot!=null&&pot.name().equals(pot.trueName())!=privateMode,"native potion name follows actual owner");
            String knownDesc=r.party.withKnowledgeView(owner,()->pot.desc());
            require(knownDesc.equals(pot.desc())!=privateMode,"actual potion info uses private type knowledge");
            Item ring=peer.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.class);
            require(ring!=null&&ring.name().equals(ring.trueName())!=privateMode,"actual ring description/name follows recipient knowledge");
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand wand=peer.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost.class);
            if(privateMode)require(wand!=null&&!wand.isKnown()&&wand.catalogInfo().equals(wand.info())
                    &&wand.name().equals(wand.trueName())==false,"no private wand catalog description bypass");

        }
        public static int[] voteFixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int exit=r.floor.exit();
            require(Actor.findChar(exit)==null&&r.floor.getTransition(exit)!=null,"actual free native exit");
            CoopFirstShopSmoke.moveFixture(r,h,exit);r.party.refreshVision();
            require(h.fieldOfView[exit]&&!peer.fieldOfView[exit],"actual private stair destination");
            return new int[]{h.pos,peer.pos,exit,-1};
        }
        public static void spectatorFixture(CoopGeneratedRun r,int seat,int[] proof){
            int lost=1-seat;
            Hero h=r.party.heroes()[seat],other=r.party.heroes()[lost];
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob source=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)Actor.findById(proof[3]);
            require(source!=null,"actual enemy damage source");
            CoopRecallSmoke.kill(r,other,source);
            CoopRecallSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            for(int i=0;r.party.life(lost)!=CoopParty.Life.LOST;i++){
                require(i<250,"real native bleedout bounded");
                if(r.driver.due()==h)CoopRecallSmoke.submit(r,seat,Kind.WAIT,-1);
                CoopRecallSmoke.advance(r);
            }
            require(r.party.personalTerrain(lost)[proof[2]]<0&&!other.fieldOfView[proof[2]],"lost player cannot gain personal observation");
            r.party.inputs().setConnected(lost,false);r.party.inputs().setConnected(seat,false);
        }
        public static boolean spectatorMemoryUntouched(CoopGeneratedRun r,int lost,int cell){
            return r.party.life(lost)==CoopParty.Life.LOST&&r.party.personalTerrain(lost)[cell]<0;
        }
        static int handle(CoopGeneratedRun r,Hero h,Item item){
            return CoopItemTransferSmoke.handle(r,h,item);
        }
        static void transition(CoopGeneratedRun r,LevelTransition.Type type,int depth){
            CoopTransitionSmoke.clearThreats(r);
            for(int n=0;r.driver.recovery(0)!=null||r.driver.recovery(1)!=null||!(r.driver.due() instanceof Hero);n++){
                require(n<500,"drain actual pending native recovery before a stair vote");
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            LevelTransition stair=CoopTransitionSmoke.stair(r.floor,type);
            CoopTransitionSmoke.place(r,stair);
            CoopTransitionSmoke.vote(r,stair);
            require(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==depth,
                    "actual native stair migration for personal memory");
        }
        static void normalFrame(CoopGeneratedRun r,int cell,int tile){
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
                require(frame.terrain()[cell]==tile,"normal disclosure remains shared");
                String wire=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,true,r.party.inputs().lastSequence(i));
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(new com.badlogic.gdx.utils.JsonReader().parse(wire),i);
            }
        }
        static void write(CoopGeneratedRun r,int seat,Path path)throws Exception{
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int origin=h.pos,entry=r.floor.entrance(),exit=r.floor.exit();
            int cell=-1;
            int[] a=r.party.personalTerrain(seat),b=r.party.personalTerrain(1-seat);
            // Choose actual generated traversable terrain neither player has
            // observed, away from both real staircase viewing areas.
            for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.discoverable[i]&&r.floor.passable[i]
                    &&r.floor.map[i]==Terrain.EMPTY&&r.floor.traps.get(i)==null&&r.floor.heaps.get(i)==null
                    &&Actor.findChar(i)==null&&a[i]<0&&b[i]<0&&r.floor.distance(entry,i)>r.floor.viewDistance+2
                    &&r.floor.distance(exit,i)>r.floor.viewDistance+2){cell=i;break;}
            require(cell>=0,"actual remote generated plain terrain");
            CoopFirstShopSmoke.moveFixture(r,h,cell);r.party.refreshVision();
            require(h.fieldOfView[cell]&&!peer.fieldOfView[cell]&&r.floor.heroFOV[cell]
                    &&r.party.personalTerrain(seat)[cell]==Terrain.EMPTY&&r.party.personalVisited(seat)[cell]
                    &&r.party.personalTerrain(1-seat)[cell]<0&&!r.party.personalVisited(1-seat)[cell],
                    "native disjoint observer memory and unchanged union threat visibility");
            int[] copy=r.party.personalTerrain(seat);copy[cell]=-1;
            require(r.party.personalTerrain(seat)[cell]==Terrain.EMPTY,"immutable private map copies");
            CoopFirstShopSmoke.moveFixture(r,h,origin);r.party.refreshVision();
            require(!h.fieldOfView[cell]&&!peer.fieldOfView[cell]&&!r.floor.heroFOV[cell],"actual later unseen remembered terrain");
            Level.set(cell,Terrain.GRASS,r.floor);r.party.refreshVision();
            require(r.party.personalTerrain(seat)[cell]==Terrain.EMPTY&&r.party.personalTerrain(1-seat)[cell]<0,
                    "unseen physical terrain mutation never refreshes private memory");
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping scroll=
                    new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping();
            scroll.identify();require(scroll.collect(h.belongings.backpack),"actual physical mapping scroll");
            CoopEquipmentSmoke.act(r,h,Kind.READ_SCROLL,handle(r,h,scroll),0,true);
            require(r.floor.mapped[cell]&&r.party.personalMapped(seat)[cell]&&r.party.personalTerrain(seat)[cell]==Terrain.GRASS
                    &&!r.party.personalMapped(1-seat)[cell]&&r.party.personalTerrain(1-seat)[cell]<0
                    &&!h.fieldOfView[cell]&&!peer.fieldOfView[cell],"actual reader mapping only in private memory, not combat FOV");
            normalFrame(r,cell,Terrain.GRASS);
            transition(r,LevelTransition.Type.REGULAR_EXIT,2);
            require(r.party.personalTerrain(seat).length==r.floor.length(),"new floor personal memory has native shape");
            Bundle state=r.checkpoint();state.put("test_cell",cell);
            Bundle floor=state.getBundle("party").getBundle("personal_maps").getBundle("1");
            require(floor.getBundle("seat"+seat).getIntArray("terrain")[cell]==Terrain.GRASS
                    &&floor.getBundle("seat"+(1-seat)).getIntArray("terrain")[cell]<0,"retained real first floor stores independent maps");
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                        new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path.resolve("current"))){store.write(state);}
            Bundle party=state.getBundle("party");party.remove("personal_maps");state.put("party",party);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                        new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path.resolve("legacy"))){store.write(state);}
        }
        static void read(int seat,Path path,boolean legacy)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                        new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path.resolve(legacy?"legacy":"current"))){
                Bundle state=store.read();int cell=state.getInt("test_cell");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    require(Dungeon.depth==2,"fresh JVM second native floor");
                    transition(r,LevelTransition.Type.REGULAR_ENTRANCE,1);
                    require(r.floor.map[cell]==Terrain.GRASS&&!r.party.heroes()[seat].fieldOfView[cell]
                            &&!r.party.heroes()[1-seat].fieldOfView[cell],"real old floor revisited away from observed cell");
                    require(r.party.personalTerrain(seat)[cell]==(legacy?-1:Terrain.GRASS)
                            &&r.party.personalMapped(seat)[cell]!=legacy&&r.party.personalVisited(seat)[cell]!=legacy
                            &&r.party.personalTerrain(1-seat)[cell]<0&&!r.party.personalMapped(1-seat)[cell]
                            &&!r.party.personalVisited(1-seat)[cell],
                            "exact own fresh/revisit memory; legacy cannot borrow team history");
                    normalFrame(r,cell,Terrain.GRASS);
                }
            }
        }
        static void malformed(int seat,Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path.resolve("current"))){
                Bundle state=store.read();
                Bundle party=state.getBundle("party"),maps=party.getBundle("personal_maps"),first=maps.getBundle("1");
                Bundle privateMap=first.getBundle("seat"+seat);int[] terrain=privateMap.getIntArray("terrain");
                terrain[state.getInt("test_cell")]=Terrain.SECRET_DOOR;
                privateMap.put("terrain",terrain);first.put("seat"+seat,privateMap);maps.put("1",first);
                party.put("personal_maps",maps);state.put("party",party);
                try(CoopGeneratedRun ignored=CoopGeneratedRun.restore(state)){
                    throw new AssertionError("tampered hidden terrain must not enter private memory");
                }catch(java.io.IOException expected){
                    require(expected.getCause() instanceof IllegalArgumentException&&Dungeon.hero==null&&CoopParty.active()==null,
                            "corrupt retained private memory rejected safely by actual fresh-room restore");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];Path path=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-personal-map-"),"0.3.2fix1",1006);
            if("write".equals(mode)){
                Files.createDirectories(path.resolve("current"));Files.createDirectories(path.resolve("legacy"));
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){write(r,seat,path);}
            }else if("malformed".equals(mode))malformed(seat,path);
            else read(seat,path,"legacy-read".equals(mode));
            System.out.println("PASS real personal map memory seat="+seat+" "+mode);
        }
    }
}
