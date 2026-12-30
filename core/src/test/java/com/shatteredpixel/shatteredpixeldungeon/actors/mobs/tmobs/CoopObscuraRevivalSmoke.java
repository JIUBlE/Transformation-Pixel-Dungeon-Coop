package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Real unrendered native Dread death, held checkpoint, and scheduled revival. */
public final class CoopObscuraRevivalSmoke {
    private static final String TOKEN = "obscura-revival-fixture";

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static void moveHero(CoopGeneratedRun run, Hero hero, int cell) {
        check(run.floor.passable[cell] && !run.floor.pit[cell] && Actor.findChar(cell) == null,
                "fixture has a free passable hero cell");
        hero.pos = cell;
        run.floor.occupyCell(hero);
    }

    private static Obscura prepare(CoopGeneratedRun run, int seat) {
        // Controlled geometry on the actual generated native level. Other
        // native mobs, the scheduler, damage and all authoritative rules stay enabled.
        int center = CoopWandAreaSmoke.blastCenter(run), w = run.floor.width();
        Hero active = run.party.heroes()[seat], peer = run.party.heroes()[1-seat];
        moveHero(run, active, center-2);
        moveHero(run, peer, center-2-w);
        Obscura owner = new Obscura();
        owner.pos = center+1;
        owner.alignment = Char.Alignment.ENEMY;
        owner.state = owner.WANDERING;
        GameScene.add(owner);
        run.floor.occupyCell(owner);
        check(WarOwned.install(owner, owner.id(), TOKEN, 1, WarOwned.Role.SHADOW) != null,
                "controlled native encounter ownership marker");
        WildDread dread = new WildDread();
        dread.pos = center;
        dread.alignment = owner.alignment;
        dread.state = dread.WANDERING;
        owner.recordOwnedDread(dread);
        GameScene.add(dread);
        run.floor.occupyCell(dread);
        check(WarOwned.inherit(dread, owner) != null && dread.sprite == null && owner.sprite == null,
                "registered original actor pair has no renderer on authority");
        int dreadId = dread.id();
        check(Actor.findChar(center)==dread && Actor.findById(dreadId)==dread,
                "original Dread actually occupies the death cell");
        // Use the original damage/die path, never fake downed state or replace the actor.
        dread.damage(dread.HT+100, active);
        check(owner.revivalPending() && owner.downedDread()==dread && dread.downed()
                        && dread.HP==0 && dread.deathCell()==center
                        && Actor.findById(dreadId)==null && !run.floor.mobs.contains(dread)
                        && dread.buff(WarOwned.class)!=null,
                "actual lethal damage removed the same owned Dread and scheduled revival");
        // One seat also occupies the original death cell: real revival must find
        // a neighboring empty cell and must not overlap the hero.
        if (seat==1) moveHero(run, peer, center);
        run.party.refreshVision();
        return owner;
    }

    private static void verify(CoopGeneratedRun run, Obscura owner, int seat) {
        check(owner.revivalPending() && owner.downedDread()!=null
                        && owner.downedDread().sprite==null && owner.downedDread().downed(),
                "persisted held original Dread has no sprite");
        WildDread dread = owner.downedDread();
        int id = dread.id(), deathCell = dread.deathCell();
        WarOwned mark = dread.buff(WarOwned.class);
        check(mark!=null && mark.belongsTo(owner.id(),TOKEN) && Actor.findById(id)==null,
                "held actor identity and native War ownership survived");
        check((Actor.findChar(deathCell)==run.party.heroes()[1-seat])==(seat==1),
                "expected native death-cell availability");
        for (int slot=0;slot<2;slot++) run.party.inputs().setConnected(slot,true);
        long seq = Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
        boolean actualOwnerTurn = false;
        for (int i=0;i<500 && owner.revivalPending();i++) {
            Actor due=run.driver.due();
            if (due instanceof Hero && run.driver.recovery(run.party.slotOf((Hero)due))==null) {
                int slot=run.party.slotOf((Hero)due);
                check(run.party.inputs().submit(slot,++seq,run.party.inputs().epoch(),Kind.WAIT,-1),
                        "authenticated native wait while revival pending");
            }
            CoopFloorDriver.Result step=run.driver.advanceOne();
            check(step==CoopFloorDriver.Result.ADVANCED || step==CoopFloorDriver.Result.NEED_INPUT,
                    "native revival scheduler progresses: "+step);
            if (due==owner && step==CoopFloorDriver.Result.ADVANCED) actualOwnerTurn=true;
        }
        check(actualOwnerTurn && !owner.revivalPending() && owner.downedDread()==null
                        && owner.ownedWildDread()==dread && dread.id()==id && dread.ownerId()==owner.id()
                        && Actor.findById(id)==dread && Actor.findChar(dread.pos)==dread
                        && run.floor.mobs.contains(dread) && dread.HP==dread.HT && !dread.downed()
                        && dread.alignment==owner.alignment && dread.sprite==null
                        && dread.buff(WarOwned.class)==mark,
                "same original Dread revived exactly once on an actual owner turn, no GUI or ownership loss");
        check(seat==0 ? dread.pos==deathCell : dread.pos!=deathCell
                        && run.floor.adjacent(dread.pos,deathCell)
                        && Actor.findChar(deathCell)==run.party.heroes()[1-seat],
                "native revival uses the old free cell or a free adjacent cell without overlap");
        int matches=0;
        for(Mob mob:run.floor.mobs) if(mob.id()==id) matches++;
        check(matches==1,"exactly one live Dread in native floor collection");
        // Native checkpoint validates every physical mob has its registered Actor.
        check(run.checkpoint()!=null,"revived same actor passes native checkpoint boundary");
    }

    public static void main(String[] args) throws Exception {
        int seat=Integer.parseInt(args[0]);
        String mode=args[1];
        check(seat==0||seat==1,"seat");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                Files.createTempDirectory("tpd-obscura-revival-"),"0.3.2fix1",1006);
        if ("read".equals(mode)) {
            try (CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));
                 CoopGeneratedRun run=CoopGeneratedRun.restore(store.read())) {
                Obscura owner=null;
                for (Mob mob:run.floor.mobs) if(mob instanceof Obscura && ((Obscura)mob).revivalPending()) {
                    check(owner==null,"one pending Obscura fixture"); owner=(Obscura)mob;
                }
                check(owner!=null,"restored original Obscura has pending revival");
                verify(run,owner,seat);
            }
        } else {
            try (CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)) {
                Obscura owner=prepare(run,seat);
                if ("write".equals(mode)) {
                    Path room=Paths.get(args[2]);
                    try (CoopRoomStore store=new CoopRoomStore(room)) { store.write(run.checkpoint()); }
                } else check("live".equals(mode),"mode");
                verify(run,owner,seat);
            }
        }
        System.out.println("PASS actual native Obscura/WildDread revival seat="+seat+" mode="+mode);
    }
}
