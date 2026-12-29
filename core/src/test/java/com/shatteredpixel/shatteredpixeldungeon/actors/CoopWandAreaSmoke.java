package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulRoastMeat;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusedCasting;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneConfluence;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;

/** Each case runs the original, scheduled model on a generated floor with explicit placement fixtures. */
public final class CoopWandAreaSmoke {
    static Wand collect(Hero h,Wand w,int level){
        w.level(level);w.identify(false);w.curCharges=w.maxCharges;check(w.collect(h.belongings.backpack),"wand fixture");return w;
    }
    static Rat rat(CoopGeneratedRun r,int pos,int hp,int max){
        Rat rat=new Rat();rat.pos=pos;rat.HT=max;rat.HP=hp;rat.state=rat.PASSIVE;
        r.floor.mobs.add(rat);Actor.add(rat);r.party.refreshVision();return rat;
    }
    static void zap(CoopGeneratedRun r,Hero h,Wand w,int target,boolean valid){
        act(r,h,Kind.ZAP_WAND,handle(r,h,w),target,valid);
        if(valid) for(int i=0;i<2;i++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
            int[] trace=frame.event.castTrace();boolean[] visible=frame.renderFov();
            check(frame.event.kind==Kind.ZAP_WAND&&frame.event.castColor!=0,"committed spell visual receipt");
            if(i==r.party.slotOf(h)&&r.party.life(i)==CoopParty.Life.ACTIVE)check(trace.length>=2,"owner sees actual cast geometry");
            for(int cell:trace)check(visible[cell],"cast trace cannot reveal unseen cells");
            String wire=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,false,-1);
            check(new com.badlogic.gdx.utils.JsonReader().parse(wire).get("event").get("castTrace").size==trace.length,"wire trace geometry");
        }
    }
    static boolean hasHazard(CoopWorldJournal.Frame f,int cell,int bit){
        int[] a=f.hazards();
        for(int i=0;i<a.length;i+=2)if(a[i]==cell&&(a[i+1]&bit)!=0)return true;
        return false;
    }
    static void next(CoopGeneratedRun r){
        Actor due=r.driver.due();
        if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
            CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
        CoopTransitionSmoke.advance(r);
    }
    static void allowFriendlyFire(CoopGeneratedRun r){
        check(!r.party.friendlyFire(),"safe default");
        CoopTransitionSmoke.submit(r,0,Kind.FRIENDLY_FIRE_ON,-1);
        check(!r.party.friendlyFire(),"one vote cannot permit damage");
        CoopTransitionSmoke.submit(r,1,Kind.FRIENDLY_FIRE_ON,-1);
        check(r.party.friendlyFire(),"both seats enable friendly damage");
    }
    static void disableFriendlyFire(CoopGeneratedRun r,Hero victim){
        CoopTransitionSmoke.submit(r,r.party.slotOf(victim),Kind.FRIENDLY_FIRE_OFF,-1);
        check(!r.party.friendlyFire(),"one vote disables friendly damage");
    }
    static int[] line(CoopGeneratedRun r){
        int w=r.floor.width();
        for(int a=0;a<r.floor.length();a++)for(int d:new int[]{1,w,-1,-w}){
            boolean ok=true;
            for(int i=0;i<5;i++){
                int c=a+i*d;
                if(!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||r.floor.traps.get(c)!=null
                        ||r.floor.heaps.get(c)!=null||r.floor.getTransition(c)!=null||Actor.findChar(c)!=null){ok=false;break;}
            }
            if(ok)return new int[]{a,a+d,a+2*d,a+3*d,a+4*d};
        }
        throw new AssertionError("no fixture corridor");
    }
    static void transfusion(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfTransfusion(),2);
        CoopFirstShopSmoke.moveFixture(r,partner,CoopTransitionSmoke.adjacent(r.floor,owner.pos));
        CoopFirstShopSmoke.untilDue(r,owner);
        owner.HP=owner.HT=40;partner.HT=40;partner.HP=10;
        int charges=w.curCharges,cost=Math.round(owner.HT*.05f),healing=cost+3*w.buffedLvl();
        check(w.coopAim()==Wand.CoopAim.CHARACTER,"support target mode");
        zap(r,owner,w,partner.pos,true);
        check(owner.HP==40-cost&&partner.HP==10+healing&&w.curCharges==charges-1,"real heal and self health cost");
        CoopFirstShopSmoke.untilDue(r,owner);
        // Let recovery complete before placing the exact full-HP fixture.
        while(r.driver.recovery(r.party.slotOf(owner))!=null){next(r);CoopFirstShopSmoke.untilDue(r,owner);}
        partner.HP=partner.HT;owner.HP=owner.HT;
        zap(r,owner,w,partner.pos,true);
        check(partner.shielding()>=healing&&owner.HP==40-cost,"full partner receives native barrier, self pays");
        r.party.defeat(partner);
        zap(r,owner,w,partner.pos,false);
        check(r.party.life(r.party.slotOf(partner))==CoopParty.Life.DOWNED&&partner.HP==0,"no ordinary heal bypassing rescue");
    }
    static void transfusionDown(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfTransfusion(),2);
        CoopFirstShopSmoke.moveFixture(r,partner,CoopTransitionSmoke.adjacent(r.floor,owner.pos));
        CoopFirstShopSmoke.untilDue(r,owner);
        owner.HT=40;owner.HP=1;partner.HT=40;partner.HP=10;
        int charge=w.curCharges;
        zap(r,owner,w,partner.pos,true);
        check(r.party.life(r.party.slotOf(owner))==CoopParty.Life.DOWNED&&owner.HP==0
                &&r.party.life(r.party.slotOf(partner))==CoopParty.Life.ACTIVE&&partner.HP>10
                &&w.curCharges==charge-1,"lethal voluntary health cost downs only caster and commits one heal");
    }

    static void lightning(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfLightning(),2);
        int[] pos=line(r);CoopFirstShopSmoke.moveFixture(r,owner,pos[0]);CoopFirstShopSmoke.moveFixture(r,partner,pos[3]);
        Rat a=rat(r,pos[2],500,500),b=rat(r,pos[4],500,500);
        // Put a second target adjacent to the first or via the ally. The native
        // chain uses the ally as a conductor but must not harm them.
        owner.HT=owner.HP=100;partner.HT=partner.HP=100;
        CoopFirstShopSmoke.untilDue(r,owner);
        long dealt=r.party.combatStats().run(r.party.slotOf(owner)).dealt;
        int hp0=a.HP,hp1=b.HP,charge=w.curCharges,allyHp=partner.HP;
        zap(r,owner,w,a.pos,true);
        check(a.HP<hp0&&b.HP<hp1,"native arc traverses chain and hits both hostiles");
        check(partner.HP==allyHp&&w.curCharges==charge-1,"no direct partner damage, one actual charge");
        int[] t=r.driver.journal().snapshot(r.party.slotOf(partner)).event.castTrace();
        boolean second=false;for(int c:t)if(c==b.pos)second=true;
        check(second,"actual chain endpoint projected, not only aimed tile");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt-dealt==hp0-a.HP+hp1-b.HP,"multi-target attribution");
    }
    static void disintegration(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfDisintegration(),2);
        int[] pos=line(r);CoopFirstShopSmoke.moveFixture(r,owner,pos[0]);CoopFirstShopSmoke.moveFixture(r,partner,pos[1]);
        Rat a=rat(r,pos[3],500,500);r.party.refreshVision();
        // Real barricade interrupts ordinary sight, but the native penetrating ray
        // is aimed at the visible obstruction and continues beyond it.
        Level.set(pos[2],Terrain.BARRICADE);r.party.refreshVision();
        check(owner.fieldOfView[pos[2]]&&w.coopAim()==Wand.CoopAim.GROUND,"visible barrier is aimable");
        CoopFirstShopSmoke.untilDue(r,owner);
        int hp=a.HP,charge=w.curCharges,allyHp=partner.HP;
        zap(r,owner,w,pos[2],true);
        check(r.floor.map[pos[2]]!=Terrain.BARRICADE&&a.HP<hp,"native ray breaks terrain and damages beyond wall");
        check(partner.HP==allyHp&&w.curCharges==charge-1,"penetration cannot directly hit partner");
        int[] t=r.driver.journal().snapshot(r.party.slotOf(partner)).event.castTrace();
        boolean beyond=false;for(int c:t)if(c==a.pos)beyond=true;
        check(beyond,"visible actual beam continues behind aimed obstruction");
    }
    static void corrosion(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfCorrosion(),2);
        int[] pos=line(r);CoopFirstShopSmoke.moveFixture(r,owner,pos[0]);CoopFirstShopSmoke.moveFixture(r,partner,pos[1]);
        Rat a=rat(r,pos[3],500,500);
        owner.HT=owner.HP=100;partner.HT=partner.HP=100;
        CoopFirstShopSmoke.untilDue(r,owner);
        long before=r.party.combatStats().run(r.party.slotOf(owner)).dealt;
        long other=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        int charge=w.curCharges,hp=a.HP;
        zap(r,owner,w,a.pos,true);
        check(w.curCharges==charge-1&&Blob.volumeAt(a.pos,CorrosiveGas.class)>0,"real corrosion blob created");
        boolean visibleOwner=hasHazard(r.driver.journal().snapshot(r.party.slotOf(owner)),a.pos,1);
        check(visibleOwner,"authoritative visible corrosion projection");
        for(int i=0;i<2;i++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
            int[] cells=frame.hazards();boolean[] fov=frame.renderFov();
            for(int j=0;j<cells.length;j+=2)check(fov[cells[j]],"hazards cannot leak outside view");
        }
        for(int i=0;i<1000&&a.HP==hp;i++)next(r);
        check(a.HP<hp&&a.buff(Corrosion.class)!=null,"native gas evolves into damage");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt-before==hp-a.HP
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==other,"delayed damage credited only to proven caster");
        // A second physical cast merges into the original cloud. Mixed gas must
        // not attribute later ticks to whichever player cast most recently.
        Wand second=collect(partner,new WandOfCorrosion(),2);
        zap(r,partner,second,a.pos,true);
        for(int i=0;i<1000&&a.buff(Corrosion.class).responsibleChar(a)!=null;i++)next(r);
        check(a.buff(Corrosion.class)!=null&&a.buff(Corrosion.class).responsibleChar(a)==null,"merged gas loses ambiguous provenance");
        long credit0=r.party.combatStats().run(r.party.slotOf(owner)).dealt;
        long credit1=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        hp=a.HP;
        for(int i=0;i<1000&&a.HP==hp;i++)next(r);
        check(a.HP<hp&&r.party.combatStats().run(r.party.slotOf(owner)).dealt==credit0
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==credit1,"mixed gas damage uncredited instead of incorrect double credit");
    }
    static Rat fireblast(CoopGeneratedRun r,Hero owner,Hero partner,boolean checkpoint){
        Wand w=collect(owner,new WandOfFireblast(),4);
        int[] p=line(r);
        for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[3]);
        Rat rat=rat(r,p[2],500,500);
        Heap heap=r.floor.drop(new ScrollOfIdentify(),p[1]);r.floor.drop(new MysteryMeat(),p[1]);
        // A normal plant and genuinely flammable tile on the native ray.
        r.floor.plant(new Sungrass.Seed(),p[4]);Level.set(p[4],Terrain.BARRICADE);
        owner.HT=owner.HP=100;partner.HT=partner.HP=100;
        CoopFirstShopSmoke.untilDue(r,owner);
        int charge=w.curCharges,cost=(int)Math.ceil(.3*charge);
        cost=Math.max(1,Math.min(3,cost));
        long before=r.party.combatStats().run(r.party.slotOf(owner)).dealt;
        long other=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        zap(r,owner,w,rat.pos,true);
        Fire fire=(Fire)r.floor.blobs.get(Fire.class);
        check(rat.HP<500&&w.curCharges==charge-cost&&partner.HP==100
                &&partner.buff(Burning.class)==null,"native multi-charge cone and direct ally protection");
        check(rat.buff(Burning.class)!=null&&rat.buff(Burning.class).responsibleChar(rat)==owner,
                "direct burning tracks caster");
        check(fire!=null&&fire.provenOwnerAt(rat.pos)==owner&&fire.provenOwnerAt(partner.pos)==owner
                &&hasHazard(r.driver.journal().snapshot(r.party.slotOf(owner)),rat.pos,2),
                "real persisted fire with owner provenance and visible hazard");
        check(heap.items.stream().noneMatch(i->i instanceof ScrollOfIdentify||i instanceof MysteryMeat)
                &&heap.items.stream().anyMatch(i->i instanceof ChargrilledMeat),"adjacent heap burns scroll and cooks meat without sprite");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt-before==500-rat.HP,"direct damage credited");
        if(checkpoint)return rat;
        int initial=Blob.volumeAt(partner.pos,Fire.class);
        for(int i=0;i<1000&&Blob.volumeAt(partner.pos,Fire.class)==initial;i++)next(r);
        check(initial>Blob.volumeAt(partner.pos,Fire.class)&&Blob.volumeAt(partner.pos,Fire.class)>0
                &&partner.HP==100&&partner.buff(Burning.class)==null,
                "default also protects from first scheduled player-attributed flame tick");
        allowFriendlyFire(r);
        for(int i=0;i<1000&&(partner.HP==100||r.floor.map[p[4]]!=Terrain.EMBERS);i++)next(r);
        check(partner.HP<100&&r.floor.map[p[4]]==Terrain.EMBERS&&r.floor.plants.get(p[4])==null,
                "consent enables attributed fire damage while terrain burns natively");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt-before==500-rat.HP
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==other,"delayed fire output credited only to caster");
        return rat;
    }
    public static int blastCenter(CoopGeneratedRun r){
        // Local geometry fixture on the actual generated level. Do not replace
        // the level or the native actor system, nor claim this is natural loot.
        int w=r.floor.width(),h=r.floor.height();
        for(int y=4;y<h-4;y++)for(int x=4;x<w-5;x++){
            int center=x+y*w;boolean safe=true;
            for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++){
                int c=center+dx+dy*w;
                if(r.floor.getTransition(c)!=null||r.floor.heaps.get(c)!=null
                        ||r.floor.plants.get(c)!=null||r.floor.traps.get(c)!=null
                        ||Actor.findChar(c)!=null)safe=false;
            }
            if(!safe)continue;
            for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++)Level.set(center+dx+dy*w,Terrain.EMPTY);
            Level.set(center+4,Terrain.WALL);Level.set(center+3*w,Terrain.WALL);
            return center;
        }
        throw new AssertionError("no blast fixture room");
    }
    static Rat blastwave(CoopGeneratedRun r,Hero owner,Hero partner,boolean checkpoint){
        Wand wand=collect(owner,new WandOfBlastWave(),4);
        int c=blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,owner,c-2);CoopFirstShopSmoke.moveFixture(r,partner,c-w);
        owner.HT=owner.HP=100;partner.HT=partner.HP=100;
        Rat center=rat(r,c,500,500),side=rat(r,c+w,500,500);
        CoopFirstShopSmoke.untilDue(r,owner);
        int charge=wand.curCharges;
        Level.set(c-w+1,Terrain.HIGH_GRASS);
        // The unsupported high-grass callback is rejected before any effect or charge.
        r.party.refreshVision();zap(r,owner,wand,c,false);
        check(wand.curCharges==charge&&center.HP==500&&side.HP==500&&center.pos==c,"unsafe blast preflight rejects atomically");
        Level.set(c-w+1,Terrain.EMPTY);r.party.refreshVision();
        zap(r,owner,wand,partner.pos,false);
        check(wand.curCharges==charge,"cannot directly target ally");
        long before=r.party.combatStats().run(r.party.slotOf(owner)).dealt;
        long other=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        zap(r,owner,wand,c,true);
        check(wand.curCharges==charge-1&&center.pos==c+3&&side.pos==c+2*w
                &&center.HP<500&&side.HP<500&&center.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null
                &&side.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,"real center and radial knockback, collisions and paralysis");
        check(center.enemy()==owner&&side.enemy()==owner,"native monster aggro uses real caster, not global hero");
        check(partner.pos==c-w&&partner.HP==100&&owner.pos==c-2&&owner.HP==100,"allies protected from forced displacement and direct damage");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt-before==1000-center.HP-side.HP
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==other,"direct and collision damage credited only to caster");
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            int[] moves=f.event.displacements();
            boolean[] fov=f.renderFov();
            for(int i=0;i<moves.length;i+=3)check(fov[moves[i+1]]&&fov[moves[i+2]],"no unseen displacement endpoints");
            check(f.entity(center.id()).cell==center.pos&&f.entity(side.id()).cell==side.pos,"same authoritative positions");
            if(slot==r.party.slotOf(owner))check(moves.length==6,"owner sees two real simultaneous push receipts");
            com.badlogic.gdx.utils.JsonValue wire=new com.badlogic.gdx.utils.JsonReader().parse(
                    com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,false,-1));
            check(wire.get("event").get("displacements").size==moves.length,"wire displacements");
            com.badlogic.gdx.utils.JsonValue snapshot=new com.badlogic.gdx.utils.JsonReader().parse(
                    com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,true,-1));
            check(snapshot.get("event").get("displacements").size==0,"rejoin never replays movement");
        }
        if(!checkpoint)for(int i=0;i<100&&r.driver.recovery(r.party.slotOf(owner))!=null;i++)next(r);
        return center;
    }
    static void blastguard(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand wand=collect(owner,new WandOfBlastWave(),4);
        int c=blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,owner,c-2);CoopFirstShopSmoke.moveFixture(r,partner,c-w);
        Rat center=rat(r,c,500,500),side=rat(r,c+w,500,500);
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(center,
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,20f);
        CoopFirstShopSmoke.untilDue(r,owner);
        check(center.rooted,"native root fixture remains active");
        // Chasm callback is guarded rather than silently changing native fall/death rules.
        Level.set(c+2*w,Terrain.CHASM);r.party.refreshVision();
        int charge=wand.curCharges;
        zap(r,owner,wand,c,false);
        check(wand.curCharges==charge&&side.HP==500&&side.pos==c+w,"unsupported landing rejects before damage");
        Level.set(c+2*w,Terrain.EMPTY);r.party.refreshVision();
        zap(r,owner,wand,c,true);
        check(center.HP<500&&center.pos==c&&center.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)==null
                &&side.pos==c+2*w,"root prevents only displacement, not native direct blast damage");
        int[] moves=r.driver.journal().snapshot(r.party.slotOf(owner)).event.displacements();
        check(moves.length==3&&moves[0]==side.id(),"only actual pushed target gets animation");
        boolean[] fov=new boolean[8];fov[1]=fov[2]=fov[4]=true;
        int[] filtered=CoopWorldJournal.visibleDisplacements(new int[]{123,1,2,456,4,5,789,6,1},fov);
        check(java.util.Arrays.equals(filtered,new int[]{123,1,2}),"do not reveal hidden displacement endpoint or actor");
    }
    static void damageOwner(CoopGeneratedRun r,Hero owner,Hero partner){
        int[] p=line(r);for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[4]);
        Rat rat=rat(r,p[2],500,500);
        java.util.LinkedHashMap<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent,Integer> talents=new java.util.LinkedHashMap<>();
        talents.put(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.WELLFED_MEAL,2);owner.talents.add(talents);
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(owner,
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed.class).reset();
        check(owner.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.WELLFED_MEAL)==2,"personal talent fixture");
        Char.DeathAttribution own=v->owner,other=v->partner,unproven=v->null;
        rat.damage(20,own,DamageTag.MAGICAL);check(rat.HP==474,"proven owner receives native WellFed multiplier");
        rat.damage(20,other,DamageTag.MAGICAL);check(rat.HP==454,"partner does not inherit primary or caster talent");
        rat.damage(20,unproven,DamageTag.MAGICAL);check(rat.HP==434,"unknown source does not inherit primary talent");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt==26
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==20,"settled owner-specific damage only");
    }
    static Rat cursedfire(CoopGeneratedRun r, Hero owner, Hero partner, boolean checkpoint){
        Wand w=collect(owner,new WandOfCursedFlame(),4);
        int[] p=line(r);for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[3]);
        Rat rat=rat(r,p[2],500,500);
        Level.set(p[3],Terrain.WATER);
        Heap heap=r.floor.drop(new ScrollOfIdentify(),p[1]);r.floor.drop(new MysteryMeat(),p[1]);
        r.floor.plant(new Sungrass.Seed(),p[4]);Level.set(p[4],Terrain.BARRICADE);
        owner.HT=owner.HP=100;partner.HT=partner.HP=100;
        CoopFirstShopSmoke.untilDue(r,owner);
        int charge=w.curCharges;
        long before=r.party.combatStats().run(r.party.slotOf(owner)).dealt;
        long other=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        zap(r,owner,w,rat.pos,true);
        CursedFlame flame=(CursedFlame)r.floor.blobs.get(CursedFlame.class);
        check(rat.HP<500&&w.curCharges==charge-1&&partner.HP==100
                &&partner.buff(CursedBurning.class)==null,"native direct hit and direct friendly protection");
        check(flame!=null&&flame.provenOwnerAt(rat.pos)==owner&&flame.provenOwnerAt(partner.pos)==owner
                &&hasHazard(r.driver.journal().snapshot(r.party.slotOf(owner)),rat.pos,64)
                &&!hasHazard(r.driver.journal().snapshot(r.party.slotOf(owner)),rat.pos,2),"separate visible cursed fire hazard");
        // Exactly one burnable item for the protected first tick. The original
        // CursedBurning immediately consumes an item on application.
        for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:
                new java.util.ArrayList<>(partner.belongings.backpack.items))
            if(!item.unique&&(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll
                    ||item instanceof MysteryMeat||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio))
                item.detachAll(partner.belongings.backpack);
        ScrollOfIdentify protectedScroll=new ScrollOfIdentify();
        check(protectedScroll.collect(partner.belongings.backpack),"protected item fixture");
        int initial=Blob.volumeAt(partner.pos,CursedFlame.class);
        for(int i=0;i<1000&&Blob.volumeAt(partner.pos,CursedFlame.class)==initial;i++)next(r);
        check(initial>Blob.volumeAt(partner.pos,CursedFlame.class)&&Blob.volumeAt(partner.pos,CursedFlame.class)>0
                &&partner.HP==100&&partner.buff(CursedBurning.class)==null
                &&partner.belongings.backpack.contains(protectedScroll),"default protects peer HP, curse buff and item on actual flame tick");
        check(CursedBurning.applyFrom(partner,4,owner)==null&&partner.belongings.backpack.contains(protectedScroll),
                "authoritative curse entry point cannot bypass default protection");
        allowFriendlyFire(r);
        for(int i=0;i<1000&&(partner.buff(CursedBurning.class)==null||rat.buff(CursedBurning.class)==null);i++)next(r);
        check(rat.buff(CursedBurning.class)!=null&&partner.buff(CursedBurning.class)!=null
                &&rat.buff(CursedBurning.class).responsibleChar(rat)==owner
                &&partner.buff(CursedBurning.class).responsibleChar(partner)==owner
                &&partner.HP<100&&partner.buff(Burning.class)==null&&!partner.belongings.backpack.contains(protectedScroll),
                "consensual native cursed damage survives water, preserves caster and burns actual inventory");
        check(heap.items.stream().noneMatch(i->i instanceof ScrollOfIdentify||i instanceof MysteryMeat)
                &&heap.items.stream().anyMatch(i->i instanceof SoulRoastMeat),"native cursed cooking and scroll consumption");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt-before==500-rat.HP
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==other
                &&r.party.combatStats().run(r.party.slotOf(partner)).otherLoss>0,"personal environmental loss, enemy output");
        if(checkpoint)return rat;
        ScrollOfIdentify restoredScroll=new ScrollOfIdentify();
        check(restoredScroll.collect(partner.belongings.backpack),"new protected item fixture");
        int hp=partner.HP;
        disableFriendlyFire(r,partner);
        CursedBurning burn=partner.buff(CursedBurning.class);
        check(burn.nextTurnDamage().length==0,"revoked consent suppresses curse preview");
        for(int i=0;i<1000&&partner.buff(CursedBurning.class)!=null;i++)next(r);
        check(partner.HP==hp&&partner.buff(CursedBurning.class)==null
                &&partner.belongings.backpack.contains(restoredScroll),"revoked consent removes curse without damage or destruction");
        for(int i=0;i<1000&&r.floor.map[p[4]]!=Terrain.EMBERS;i++)next(r);
        check(r.floor.map[p[4]]==Terrain.EMBERS&&r.floor.plants.get(p[4])==null,
                "native cursed flame consumes flammable terrain");
        check(partner.HP==hp&&partner.buff(CursedBurning.class)==null
                &&partner.belongings.backpack.contains(restoredScroll),"remaining owned flame cannot reapply curse after revocation");
        return rat;
    }
    static void cursedMix(CoopGeneratedRun r, Hero owner, Hero partner){
        int[] p=line(r);for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[4]);
        Rat mixed=rat(r,p[1],500,500),other=rat(r,p[3],500,500);
        Level.set(p[2],Terrain.GRASS);
        CursedFlame flame=CursedFlame.seedFromCast(p[1],4,owner);GameScene.add(flame);
        CursedFlame.seedFromCast(p[3],4,partner);CursedFlame.seedFromCast(p[1],2,partner);
        check(flame.provenOwnerAt(p[1])==null&&flame.provenOwnerAt(p[3])==partner,"mixed cursed flame loses only mixed cell owner");
        long a=r.party.combatStats().run(r.party.slotOf(owner)).dealt,b=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        for(int i=0;i<1000&&(mixed.buff(CursedBurning.class)==null||other.buff(CursedBurning.class)==null);i++)next(r);
        check(mixed.HP<500&&other.HP<500&&mixed.buff(CursedBurning.class).responsibleChar(mixed)==null
                &&other.buff(CursedBurning.class).responsibleChar(other)==partner,"mixed and separate cursed burning owners");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt==a
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt-b==500-other.HP,"only proven cursed damage credited");
        check(Blob.volumeAt(p[2],CursedFlame.class)>0&&flame.provenOwnerAt(p[2])==null,"mixed propagation stays uncredited");
        Blob.seed(p[3],1,CursedFlame.class);
        check(flame.provenOwnerAt(p[3])==null,"ordinary curse ignition clears proven owner");
        owner.HT=owner.HP=partner.HT=partner.HP=100;
        CursedFlame.seedFromCast(partner.pos,3,owner);
        CursedFlame.seedFromCast(partner.pos,3,partner);
        check(flame.provenOwnerAt(partner.pos)==null&&!r.party.friendlyFire(),"mixed player sources remain unproven");
        for(int i=0;i<1000&&partner.buff(CursedBurning.class)==null;i++)next(r);
        check(partner.HP<100&&partner.buff(CursedBurning.class)!=null
                &&partner.buff(CursedBurning.class).responsibleChar(partner)==null,
                "safe default does not grant blanket immunity from unproven/mixed environmental hazards");
    }
    static void cursedDown(CoopGeneratedRun r,Hero owner,Hero victim){
        int[] p=line(r);for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,victim,p[3]);
        owner.HT=owner.HP=100;victim.HT=victim.HP=100;
        allowFriendlyFire(r);
        CursedBurning burning=CursedBurning.applyFrom(victim,6,owner);
        check(burning!=null,"initial native debuff");
        victim.HP=1;
        float before=burning.remaining();
        for(int i=0;i<1000&&r.party.life(r.party.slotOf(victim))==CoopParty.Life.ACTIVE;i++)next(r);
        check(r.party.life(r.party.slotOf(victim))==CoopParty.Life.DOWNED&&victim.HP==0
                &&burning.remaining()==before-1&&burning.cooldown()>0,"lethal cursed tick settles before suspension");
        CoopFirstShopSmoke.moveFixture(r,owner,p[2]);
        com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing heal=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
        heal.identify();check(heal.collect(owner.belongings.backpack),"rescue potion");
        CoopFirstShopSmoke.act(r,owner,Kind.RESCUE,victim.id());
        check(r.party.rescue()!=null,"real rescue starts");
        for(int i=0;i<100&&r.party.rescue()!=null;i++)next(r);
        check(r.party.life(r.party.slotOf(victim))==CoopParty.Life.ACTIVE&&victim.HP>0
                &&victim.buff(CursedBurning.class)==burning&&burning.cooldown()>0
                &&burning.remaining()==before-1,"resume cursed timer without repeating lethal hit");
    }
    static void fireMix(CoopGeneratedRun r,Hero owner,Hero partner){
        int[] p=line(r);
        for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[4]);
        Rat mixed=rat(r,p[1],500,500),other=rat(r,p[3],500,500);
        Level.set(p[2],Terrain.GRASS);
        // Real Fire seed API, isolated fixture to test adjacency and provenance independent of cone spread.
        Fire fire=Fire.seedFromCast(p[1],4,owner);GameScene.add(fire);
        Fire.seedFromCast(p[3],4,partner);
        check(fire.provenOwnerAt(p[1])==owner&&fire.provenOwnerAt(p[3])==partner,"separate sources");
        Fire.seedFromCast(p[1],2,partner);
        check(fire.provenOwnerAt(p[1])==null&&fire.provenOwnerAt(p[3])==partner,"only overlapping cell loses attribution");
        long a=r.party.combatStats().run(r.party.slotOf(owner)).dealt,b=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        for(int i=0;i<1000&&(mixed.HP==500||other.HP==500);i++)next(r);
        check(mixed.HP<500&&other.HP<500&&mixed.buff(Burning.class).responsibleChar(mixed)==null
                &&other.buff(Burning.class).responsibleChar(other)==partner,"mixed and unmixed burning damage");
        check(r.party.combatStats().run(r.party.slotOf(owner)).dealt==a
                &&r.party.combatStats().run(r.party.slotOf(partner)).dealt-b==500-other.HP,"only proven source gets output");
        check(Blob.volumeAt(p[2],Fire.class)>0&&fire.provenOwnerAt(p[2])==null,"spread from mixed adjacent sources stays uncredited");
        // Ordinary fire igniting an already-owned cell may not acquire that owner's identity.
        Blob.seed(p[3],1,Fire.class);
        check(fire.provenOwnerAt(p[3])==null,"ordinary seeds clear provenance");
    }
    static void fireInventory(CoopGeneratedRun r,Hero owner,Hero victim,boolean down){
        int[] p=line(r);for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,victim,p[3]);
        // Remove other eligible items as a deterministic fixture; burnable logic
        // is the original roll and operates on actual backpacks.
        for(Hero h:new Hero[]{owner,victim})
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:
                    new java.util.ArrayList<>(h.belongings.backpack.items))
                if(!item.unique&&(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll
                        ||item instanceof MysteryMeat
                        ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio))
                    item.detachAll(h.belongings.backpack);
        ScrollOfIdentify safe=new ScrollOfIdentify(),vulnerable=new ScrollOfIdentify();
        check(safe.collect(owner.belongings.backpack)&&vulnerable.collect(victim.belongings.backpack),"personal burnable fixtures");
        owner.HT=owner.HP=100;victim.HT=100;victim.HP=down?1:100;
        allowFriendlyFire(r);
        GameScene.add(Fire.seedFromCast(victim.pos,6,owner));
        if(down){
            for(int i=0;i<1000&&r.party.life(r.party.slotOf(victim))==CoopParty.Life.ACTIVE;i++)next(r);
            check(r.party.life(r.party.slotOf(victim))==CoopParty.Life.DOWNED&&victim.HP==0
                    &&victim.belongings.backpack.contains(vulnerable)&&owner.HP==100
                    &&owner.belongings.backpack.contains(safe),"burning down does not burn after incapacitation or affect other pack");
            Burning burning=victim.buff(Burning.class);
            check(burning!=null&&burning.cooldown()>0,"lethal native tick settles time before suspension");
            CoopFirstShopSmoke.moveFixture(r,owner,p[2]);
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing heal=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            heal.identify();check(heal.collect(owner.belongings.backpack),"rescue potion");
            CoopFirstShopSmoke.act(r,owner,Kind.RESCUE,victim.id());
            check(r.party.rescue()!=null,"real rescue starts");
            for(int i=0;i<100&&r.party.rescue()!=null;i++)next(r);
            check(r.party.life(r.party.slotOf(victim))==CoopParty.Life.ACTIVE&&victim.HP>0
                    &&victim.buff(Burning.class)==burning&&burning.cooldown()>0,
                    "rescue restores settled burn timer rather than executing fatal tick twice");
        }else{
            for(int i=0;i<1000&&victim.belongings.backpack.contains(vulnerable);i++)next(r);
            check(victim.HP<100&&!victim.belongings.backpack.contains(vulnerable)
                    &&owner.HP==100&&owner.belongings.backpack.contains(safe),"real prolonged burning consumes only victim's backpack item");
            check(r.party.combatStats().run(r.party.slotOf(owner)).dealt==0
                    &&r.party.combatStats().run(r.party.slotOf(victim)).otherLoss>0,
                    "environmental friendly damage is personal other loss, never output");
        }
    }
    static void fireTalent(CoopGeneratedRun r,Hero owner,Hero partner){
        int[] p=line(r);for(int c:p)Level.set(c,Terrain.EMPTY);
        CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[4]);
        java.util.LinkedHashMap<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent,Integer> negative=new java.util.LinkedHashMap<>();
        negative.put(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.BONE_FIRE,0);owner.talents.add(negative);
        Fire fire=Fire.seedFromCast(p[1],2,owner);
        Fire.seedFromCast(p[3],2,partner);GameScene.add(fire);
        for(int i=0;i<1000&&Blob.volumeAt(p[3],Fire.class)==2;i++)next(r);
        check(Blob.volumeAt(p[1],Fire.class)==2&&Blob.volumeAt(p[3],Fire.class)==1
                &&fire.provenOwnerAt(p[1])==owner&&fire.provenOwnerAt(p[3])==partner,
                "only the elemental negative talent's actual owner produces persistent fire");
        owner.talents.remove(negative);
        for(int i=0;i<1000&&fire.volume>0;i++)next(r);
        check(fire.volume==0,"native fire resumes ordinary expiry when talent removed");
    }
    static void corruption(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfCorruption(),6);
        int dst=CoopWandSmoke.target(r,owner,w);Rat a=rat(r,dst,1,50);
        a.EXP=2;a.maxLvl=10;
        CoopFirstShopSmoke.untilDue(r,owner);
        int e0=owner.exp,e1=partner.exp,kills=Statistics.enemiesSlain,charge=w.curCharges;
        zap(r,owner,w,a.pos,true);
        check(a.alignment==Char.Alignment.ALLY&&a.buff(Corruption.class)!=null,"actual native conversion");
        check(owner.exp==e0+2&&partner.exp==e1+2&&Statistics.enemiesSlain==kills+1,"one shared conversion experience opportunity");
        check(w.curCharges==charge-1,"actual corruption wand charge");
        zap(r,owner,w,a.pos,false);
        check(Statistics.enemiesSlain==kills+1&&owner.exp==e0+2&&partner.exp==e1+2,"no repeated conversion reward");
    }
    static WandOfWarding.Ward ward(CoopGeneratedRun r,Hero owner){
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
            if(m instanceof WandOfWarding.Ward&&((WandOfWarding.Ward)m).summonOwner()==owner)
                return (WandOfWarding.Ward)m;
        throw new AssertionError("no native ward");
    }
    static void warding(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfWarding(),0),q=collect(partner,new WandOfWarding(),0);
        int[] p=line(r);CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[4]);
        zap(r,owner,w,p[1],true);
        WandOfWarding.Ward a=ward(r,owner);
        check(a.pos==p[1]&&a.tier==1&&a.alignment==Char.Alignment.ALLY&&Actor.findById(a.id())==a,"actual owned ward registered");
        zap(r,owner,w,p[1],true);check(a.tier==2,"actual upgrade");
        w.curCharges=w.maxCharges; // Capacity rejection must not be explained by empty charge.
        check(w.curCharges>0&&owner.fieldOfView[p[2]],"charged visible capacity fixture");
        zap(r,owner,w,p[2],false); // full owner capacity
        zap(r,partner,q,p[1],false); // cannot repair or upgrade another player's ward
        zap(r,partner,q,p[3],true);
        WandOfWarding.Ward b=ward(r,partner);
        check(a!=b&&b.pos==p[3]&&b.tier==1,"independent energy and guardian identity");
        zap(r,partner,q,p[3],true);check(b.tier==2,"second owner's tier");
        Rat rat=rat(r,p[2],500,500);rat.state=rat.HUNTING;
        // Immobilize the target, not the real scheduler or summoned actors.
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(rat,
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,30);
        long d0=r.party.combatStats().run(r.party.slotOf(owner)).dealt,
                d1=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        boolean[] beams=new boolean[2];
        for(int i=0;i<200 && (a.totalZaps==0||b.totalZaps==0);i++){
            next(r);
            for(int t=0;t<2;t++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(t);
                CoopWorldJournal.Event event=frame.event;
                if(event.actorId==a.id()||event.actorId==b.id()){
                    int[] trace=event.castTrace();
                    if(trace.length>0){
                        check(event.type==CoopWorldJournal.EventType.WORLD&&event.castColor!=0,"ward native world attack trace");
                        for(int c:trace)check(frame.renderFov()[c],"no unseen ward attack cells");
                        if(t==r.party.slotOf(owner)&&event.actorId==a.id()||t==r.party.slotOf(partner)&&event.actorId==b.id())beams[t]=true;
                    }
                }
            }
        }
        check(beams[0]&&beams[1],"both clients receive own ward attack geometry");
        long x=r.party.combatStats().run(r.party.slotOf(owner)).dealt-d0,
                y=r.party.combatStats().run(r.party.slotOf(partner)).dealt-d1;
        check(a.totalZaps>0&&b.totalZaps>0&&x>0&&y>0&&x+y==500-rat.HP,"real scheduled ward attacks and separate output");
    }
    static void wardVision(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfWarding(),0);
        int[] p=line(r);CoopFirstShopSmoke.moveFixture(r,owner,p[0]);
        CoopFirstShopSmoke.moveFixture(r,partner,p[4]);zap(r,owner,w,p[1],true);
        WandOfWarding.Ward a=ward(r,owner);
        int remote=-1,other=-1;
        for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&Actor.findChar(c)==null
                &&r.floor.trueDistance(c,a.pos)>12){
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int n=c+k;
                if(r.floor.insideMap(n)&&r.floor.passable[n]&&Actor.findChar(n)==null){remote=c;other=n;break;}
            }
            if(remote>=0)break;
        }
        check(remote>=0,"separate LOS fixture");
        CoopFirstShopSmoke.moveFixture(r,owner,remote);CoopFirstShopSmoke.moveFixture(r,partner,other);
        r.party.refreshVision();
        check(owner.fieldOfView[a.pos]&&!partner.fieldOfView[a.pos]&&r.floor.heroFOV[a.pos]&&r.floor.visited[a.pos],
                "ward grants only its owner live sight but shared explored terrain");
        a.destroy();r.party.refreshVision();
        check(!owner.fieldOfView[p[1]]&&!partner.fieldOfView[p[1]]&&r.floor.visited[p[1]],"destroyed ward withdraws live sight only");
    }
    static WandOfLivingEarth.EarthGuardian guardian(CoopGeneratedRun r,Hero h){
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
            if(m instanceof WandOfLivingEarth.EarthGuardian && ((WandOfLivingEarth.EarthGuardian)m).summonOwner()==h)
                return (WandOfLivingEarth.EarthGuardian)m;
        return null;
    }
    static void livingEarth(CoopGeneratedRun r,Hero owner,Hero partner){
        Wand w=collect(owner,new WandOfLivingEarth(),5),q=collect(partner,new WandOfLivingEarth(),5);
        int[] p=line(r);CoopFirstShopSmoke.moveFixture(r,owner,p[0]);CoopFirstShopSmoke.moveFixture(r,partner,p[4]);
        Rat rat=rat(r,p[2],500,500);rat.state=rat.HUNTING;
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(rat,
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,50);
        zap(r,owner,w,p[2],true);
        check(owner.buff(WandOfLivingEarth.RockArmor.class)!=null||guardian(r,owner)!=null,"real armor or summoned guardian");
        check(partner.buff(WandOfLivingEarth.RockArmor.class)==null&&guardian(r,partner)==null,"no partner armor or summon");
        for(int i=0;i<5 && guardian(r,owner)==null;i++)zap(r,owner,w,p[2],true);
        WandOfLivingEarth.EarthGuardian a=guardian(r,owner);
        check(a!=null&&a.HP>0&&Actor.findById(a.id())==a&&owner.buff(WandOfLivingEarth.RockArmor.class)==null,"native armor converted into owned ally");
        for(int i=0;i<5 && guardian(r,partner)==null;i++)zap(r,partner,q,p[2],true);
        WandOfLivingEarth.EarthGuardian b=guardian(r,partner);
        check(b!=null&&b!=a&&guardian(r,owner)==a,"independent earth guardians");
        // Reposition the owner only if needed to ensure a clear native line.
        int repairCell=-1;
        for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&Actor.findChar(c)==null
                &&r.floor.adjacent(c,a.pos)){repairCell=c;break;}
        check(repairCell>=0,"repair fixture");
        CoopFirstShopSmoke.moveFixture(r,owner,repairCell);
        a.HP=1;
        int before=a.HP;
        zap(r,owner,w,a.pos,true);
        check(a.HP>before,"own guardian repair");
        int cross=-1;
        for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&Actor.findChar(c)==null
                &&r.floor.adjacent(c,a.pos)){cross=c;break;}
        check(cross>=0,"cross-owner targeting fixture");CoopFirstShopSmoke.moveFixture(r,partner,cross);
        q.curCharges=q.maxCharges;
        check(partner.fieldOfView[a.pos]&&new Ballistica(partner.pos,a.pos,q.collisionProperties(a.pos)).collisionPos==a.pos
                &&!q.coopCanZap(partner,a.pos),"charged clear line does not permit cross-owner guardian repair");
        int hp=rat.HP;long x0=r.party.combatStats().run(r.party.slotOf(owner)).dealt,y0=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        for(int i=0;i<300 && (r.party.combatStats().run(r.party.slotOf(owner)).dealt==x0
                ||r.party.combatStats().run(r.party.slotOf(partner)).dealt==y0);i++)next(r);
        long x=r.party.combatStats().run(r.party.slotOf(owner)).dealt-x0,y=r.party.combatStats().run(r.party.slotOf(partner)).dealt-y0;
        check(x>0&&y>0&&x+y==hp-rat.HP,"native guardian melee output for both owners");
    }
    static WandOfRegrowth.Lotus regrowth(CoopGeneratedRun r, Hero owner, Hero partner) {
        Wand wand=collect(owner,new WandOfRegrowth(),7);
        int c=blastCenter(r),width=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,owner,c-2);
        CoopFirstShopSmoke.moveFixture(r,partner,c+width);
        Rat rat=rat(r,c+1,500,500);
        CoopFirstShopSmoke.untilDue(r,owner);
        int charge=wand.curCharges,otherHP=partner.HP;
        check(charge>=7,"three-charge fixture");
        zap(r,owner,wand,partner.pos,false);
        zap(r,owner,wand,c,true);
        check(wand.curCharges==charge-3&&wand.snapshotEffectState().regenerationChargesUsed()==3,"physical wand degradation");
        check(rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null&&rat.HP==500,"native root without damage");
        check(partner.HP==otherHP&&partner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null,"cooperative ally not rooted");
        WandOfRegrowth.Lotus lotus=null;
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs)
            if(mob instanceof WandOfRegrowth.Lotus&&((WandOfRegrowth.Lotus)mob).summonOwner()==owner)lotus=(WandOfRegrowth.Lotus)mob;
        check(lotus!=null&&lotus.pos==c&&lotus.HT==46&&Actor.findById(lotus.id())==lotus,"native lotus owner and registered actor");
        int plants=0,grass=0;
        for(com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant:r.floor.plants.valueList())if(r.floor.trueDistance(plant.pos,c)<6)plants++;
        for(int at:r.floor.map)if(at==Terrain.HIGH_GRASS||at==Terrain.FURROWED_GRASS)grass++;
        check(plants>0&&grass>0,"native plants and grass");
        int oldHP=lotus.HP;
        for(int i=0;i<100&&lotus.HP==oldHP;i++)next(r);
        check(lotus.HP<oldHP&&lotus.HP>0,"native scheduled lifetime");
        return lotus;
    }
    static void plants(CoopGeneratedRun r,Hero owner,Hero partner) {
        int c=blastCenter(r),width=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,owner,c-2);
        CoopFirstShopSmoke.moveFixture(r,partner,c+2*width);
        r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.Seed(),c-1);
        r.floor.plant(new Sungrass.Seed(),c+width);
        r.party.refreshVision();
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
            int[] pairs=frame.plants();
            for(int i=0;i<pairs.length;i+=2)check(frame.renderFov()[pairs[i]],"plant is visible to recipient");
            String wire=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,false,-1);
            check(new com.badlogic.gdx.utils.JsonReader().parse(wire).get("plants").size==pairs.length,"native plant projection");
        }
        CoopFirstShopSmoke.act(r,owner,Kind.CELL,c-1);
        check(owner.pos==c-1,"real movement to swiftthistle");
        com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble bubble=owner.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class);
        check(bubble!=null&&partner.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class)==null,"plant grants personal time bubble");
        // An explicit pressure from the other side cannot borrow the first player's time bubble.
        partner.HP=Math.max(1,partner.HT/2);
        partner.move(c+width,false);
        check(r.floor.plants.get(c+width)==null&&partner.buff(Sungrass.Health.class)!=null,"other player's plant resolves immediately");
        r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Seed(),c);
        CoopFirstShopSmoke.act(r,owner,Kind.CELL,c);
        check(owner.pos==c&&r.floor.plants.get(c)!=null,"own time bubble delays own press");
        bubble.detach();
        check(r.floor.plants.get(c)==null&&owner.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class)!=null,"deferred plant resolves inline on own expiry");
        check(partner.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class)==null,"delayed buff not assigned to another hero");
        owner.subClass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WARDEN;
        Level.set(c+1,Terrain.HIGH_GRASS);Level.set(c+width+1,Terrain.HIGH_GRASS);
        CoopFirstShopSmoke.act(r,owner,Kind.CELL,c+1);
        check(owner.pos==c+1&&r.floor.map[c+1]==Terrain.FURROWED_GRASS,"warden's grass remains furrowed");
        CoopFirstShopSmoke.act(r,partner,Kind.CELL,c+width+1);
        check(partner.pos==c+width+1&&r.floor.map[c+width+1]==Terrain.GRASS,"non-warden partner's grass not furrowed");
    }
    public static void main(String[] args)throws Exception {
        int slot=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-area-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Hero owner=r.party.heroes()[slot],partner=r.party.heroes()[1-slot];
            CoopTransitionSmoke.clearThreats(r);
            switch(mode){
                case "transfusion":transfusion(r,owner,partner);break;
                case "transfusion_down":transfusionDown(r,owner,partner);break;
                case "lightning":lightning(r,owner,partner);break;
                case "disintegration":disintegration(r,owner,partner);break;
                case "corrosion":corrosion(r,owner,partner);break;
                case "fireblast":fireblast(r,owner,partner,false);break;
                case "blastwave":blastwave(r,owner,partner,false);break;
                case "blastguard":blastguard(r,owner,partner);break;
                case "damageowner":damageOwner(r,owner,partner);break;
                case "cursedfire":cursedfire(r,owner,partner,false);break;
                case "cursedmix":cursedMix(r,owner,partner);break;
                case "curseddown":cursedDown(r,owner,partner);break;
                case "firemix":fireMix(r,owner,partner);break;
                case "fireinventory":fireInventory(r,owner,partner,false);break;
                case "firedown":fireInventory(r,owner,partner,true);break;
                case "firetalent":fireTalent(r,owner,partner);break;
                case "corruption":corruption(r,owner,partner);break;
                case "warding":warding(r,owner,partner);break;
                case "wardvision":wardVision(r,owner,partner);break;
                case "earth":livingEarth(r,owner,partner);break;
                case "regrowth":regrowth(r,owner,partner);break;
                case "plants":plants(r,owner,partner);break;
                default:throw new IllegalArgumentException(mode);
            }
            check(Dungeon.hero==r.party.heroes()[0],"global primary never swapped");
            System.out.printf("PASS slot=%d native %s authority and effects%n",slot,mode);
        }
    }
    /** Specialization diagnostics using the original authoritative staff attacks with controlled subclass fixtures.
     * Explicit fixture specialization and talents are not proof of legal mastery access. */
    public static final class BattlemageSmoke {
        static Hero owner,peer;
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff;
        static int center;
        static Wand create(String type){
            switch(type){
                case "missile":return new WandOfMagicMissile();
                case "blastwave":return new WandOfBlastWave();
                case "corrosion":return new WandOfCorrosion();
                case "corruption":return new WandOfCorruption();
                case "cursedflame":return new WandOfCursedFlame();
                case "disintegration":return new WandOfDisintegration();
                case "fireblast":return new WandOfFireblast();
                case "frost":return new WandOfFrost();
                case "lightning":return new WandOfLightning();
                case "earth":return new WandOfLivingEarth();
                case "prismatic":return new WandOfPrismaticLight();
                case "regrowth":return new WandOfRegrowth();
                case "transfusion":return new WandOfTransfusion();
                case "warding":return new WandOfWarding();
                default:throw new IllegalArgumentException(type);
            }
        }
        static void fixture(CoopGeneratedRun r,int seat,String type){
            owner=r.party.heroes()[seat];peer=r.party.heroes()[1-seat];
            check(CoopParty.portedSubclass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BATTLEMAGE),"fixed original specialization admitted on candidate branch");
            CoopTransitionSmoke.clearThreats(r);
            center=blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,owner,center-1);
            CoopFirstShopSmoke.moveFixture(r,peer,center-r.floor.width());
            owner.upLevel(20);
            owner.subClass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BATTLEMAGE;
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.initSubclassTalents(owner);
            owner.talents.get(2).put(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EMPOWERED_STRIKE,3);
            staff=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff(create(type));
            staff.level(6);staff.updateWand(false);staff.identify(false);
            check(staff.collect(owner.belongings.backpack),"physical controlled staff fixture");
            CoopEquipmentSmoke.equip(r,owner,staff,CoopEquipment.PRIMARY);
        }
        static void ready(CoopGeneratedRun r,Rat enemy){
            CoopDuelistSmoke.ready(r,owner);
            enemy.defenseSkill=0;
            Wand w=staff.wand();w.curCharges=0;w.partialCharge=0;
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EmpoweredStrikeTracker marker=
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(owner,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EmpoweredStrikeTracker.class,10f);
            check(marker.target==owner&&peer.buff(marker.getClass())==null,"owner-specific proc fixture");
        }
        static void staffEffect(CoopGeneratedRun r,String type){
            Rat enemy=rat(r,center,5000,5000);
            Wand another=collect(owner,new WandOfMagicMissile(),0),otherPeer=collect(peer,new WandOfMagicMissile(),0);
            if("warding".equals(type)){
                // Real native ward creation and repair ownership, then isolate the staff proc.
                act(r,owner,Kind.ZAP_WAND,handle(r,owner,staff),center-2,true);
                act(r,owner,Kind.ZAP_WAND,handle(r,owner,staff),center-2,true);
                Wand q=collect(peer,new WandOfWarding(),3);
                zap(r,peer,q,center-r.floor.width()*2,true);zap(r,peer,q,center-r.floor.width()*2,true);
            }
            ready(r,enemy);
            another.curCharges=1;another.partialCharge=0;otherPeer.curCharges=1;otherPeer.partialCharge=0;
            int beforeWard=0,beforePeerWard=0;
            switch(type){
                case "blastwave": Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,30f);break;
                case "frost": Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class,10f);break;
                case "cursedflame": CursedBurning.applyFrom(enemy,8f,owner);break;
                case "fireblast":
                    GameScene.add(Blob.seed(center,8,Fire.class));
                    Buff.affect(enemy,Burning.class).reigniteFrom(enemy,owner);
                    Buff.affect(owner,Burning.class).reigniteFrom(owner,enemy);
                    GameScene.add(Blob.seed(center+1,8,Fire.class));
                    break;
                case "regrowth":Level.set(owner.pos,Terrain.GRASS);break;
                case "transfusion":
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm charm=Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class,50f);
                    charm.object=owner.id();break;
                case "warding":
                    ward(r,owner).totalZaps=1;ward(r,peer).totalZaps=1;
                    beforeWard=ward(r,owner).totalZaps;beforePeerWard=ward(r,peer).totalZaps;break;
            }
            if("disintegration".equals(type))
                check(staff.reachFactor(owner)==4&&staff.reachFactor(peer)==1,"native empowered reach before hit");
            int hp=enemy.HP,peerHp=peer.HP;
            long spent=owner.actionSpendCount();
            long output=r.party.combatStats().run(r.party.slotOf(owner)).dealt,peerOutput=r.party.combatStats().run(r.party.slotOf(peer)).dealt;
            act(r,owner,Kind.ATTACK,enemy.id(),0,true);
            if("blastwave".equals(type)||"fireblast".equals(type)||"cursedflame".equals(type)){
                check(r.party.combatStats().run(r.party.slotOf(owner)).dealt-output==hp-enemy.HP
                        &&r.party.combatStats().run(r.party.slotOf(peer)).dealt==peerOutput,
                        "native staff proc and melee share actual owner, no omitted or double-counted damage: "+type);
            }
            check(enemy.HP<hp&&staff.wand().partialCharge>=.499f
                    &&owner.actionSpendCount()==spent+1&&peer.HP==peerHp,"actual staff damage, native half-charge, one attack, default FF off; hp="+hp+"->"+enemy.HP+" partial="+staff.wand().partialCharge+" spends="+(owner.actionSpendCount()-spent)+" peer="+peerHp+"->"+peer.HP);
            switch(type){
                case "missile": check(another.curCharges==2&&Math.abs(another.partialCharge-.25f)<.001f&&otherPeer.curCharges==1&&otherPeer.partialCharge==0,"native 1.25 other-wand recharge only actual owner");break;
                case "blastwave":check(enemy.buff(WandOfBlastWave.BWaveOnHitTracker.class)!=null&&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)==null,"native blast consumes paralysis and applies immunity");break;
                case "corrosion":
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze dose=enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class);
                    check(dose!=null&&dose.provenOwner()==owner,"native acidic ooze and proven actual owner");
                    Bundle oozeState=new Bundle();dose.storeInBundle(oozeState);
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze reconstructed=new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze();
                    reconstructed.restoreFromBundle(oozeState);
                    check(reconstructed.provenOwner()==owner,"owner survives native buff serialization");
                    break;
                case "corruption":check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok.class)!=null,"native amok");break;
                case "cursedflame":check(enemy.buff(CursedBurning.class)!=null&&enemy.buff(CursedBurning.class).responsibleChar(enemy)==owner,"native ignition keeps actual owner");break;
                case "disintegration":check(staff.reachFactor(owner)==2&&staff.reachFactor(peer)==1,"native unempowered reach only owner");break;
                case "fireblast":check(enemy.buff(Burning.class)==null&&owner.buff(Burning.class)==null&&peer.buff(Burning.class)==null&&Fire.volumeAt(center,Fire.class)==0,"native blast extinguishes all");break;
                case "frost":
                    check(enemy.buff(WandOfFrost.PendingStaffFreeze.class)!=null&&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null,"post-hit native freeze scheduled");
                    for(int i=0;i<100&&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null;i++)next(r);
                    check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)!=null,"native delayed freeze after damage");break;
                case "lightning":check(owner.buff(WandOfLightning.LightningCharge.class)!=null&&peer.buff(WandOfLightning.LightningCharge.class)==null,"native self lightning charge");break;
                case "earth":check(owner.buff(WandOfLivingEarth.RockArmor.class)!=null&&peer.buff(WandOfLivingEarth.RockArmor.class)==null,"native personal rock armor");break;
                case "prismatic":check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple.class)!=null,"native cripple");break;
                case "regrowth":check(owner.buff(Sungrass.Health.class)!=null&&peer.buff(Sungrass.Health.class)==null,"native personal grass heal");break;
                case "transfusion":check(owner.buff(Barrier.class)!=null&&peer.buff(Barrier.class)==null,"native charmed target self shield");break;
                case "warding":check(ward(r,owner).totalZaps<beforeWard&&ward(r,peer).totalZaps==beforePeerWard,"only owner's ward repaired");break;
            }
        }
        /** Controlled placement/status for two real sockets; native ATTACK remains the only delivery. */
        public static void attributionFixture(CoopGeneratedRun r,int seat,String type){
            fixture(r,seat,type);
            Rat enemy=rat(r,center,5000,5000);
            ready(r,enemy);
            switch(type){
                case "blastwave": Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,30f);break;
                case "cursedflame": CursedBurning.applyFrom(enemy,8f,owner);break;
                case "fireblast":
                    GameScene.add(Blob.seed(center,8,Fire.class));
                    Buff.affect(enemy,Burning.class).reigniteFrom(enemy,owner);
                    Buff.affect(owner,Burning.class).reigniteFrom(owner,enemy);
                    GameScene.add(Blob.seed(center+1,8,Fire.class));break;
                default:throw new IllegalArgumentException(type);
            }
            r.party.refreshVision();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-proc-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                fixture(r,seat,type);staffEffect(r,type);
                check(Dungeon.hero==r.party.heroes()[0],"authority never swaps global primary");
            }
            System.out.println("PASS native Battlemage staff proc diagnostic "+type+" seat "+seat);
        }
    }

    /** Native original/alternate talent effects with explicit diagnostic fixtures.
     * Subclass entitlement is exercised separately by the real mastery test;
     * the alternate pool remains unavailable to cooperative metamorphosis. */
    public static final class StaffTalentSmoke {
        static Talent[] OLD={Talent.EMPOWERED_STRIKE,Talent.MYSTICAL_CHARGE,Talent.EXCESS_CHARGE};
        static Talent[] NEW={Talent.FOCUSED_CASTING,Talent.ARCANE_CONFLUENCE,Talent.LONG_ARM};
        private static float charge(Wand w){return w.curCharges+w.partialCharge;}
        private static float meter(CloakOfShadows cloak){
            Bundle b=new Bundle();cloak.storeInBundle(b);return cloak.coopCharge()+b.getFloat("partialcharge");
        }
        public static int fixture(CoopGeneratedRun r,int slot,boolean advanced){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[slot],p=r.party.heroes()[1-slot];
            int c=blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);
            CoopFirstShopSmoke.moveFixture(r,p,c+r.floor.width());
            check(CoopParty.portedSubclass(HeroSubClass.BATTLEMAGE),"fixed original specialization admitted on candidate branch");
            h.upLevel(20);h.subClass=HeroSubClass.BATTLEMAGE;
            if(advanced)for(int i=0;i<3;i++)h.metamorphedTalents.put(OLD[i],NEW[i]);
            Talent.initSubclassTalents(h);
            Talent[] talents=advanced?NEW:OLD;
            for(int i=0;i<3;i++)h.talents.get(2).put(talents[i],i==2?2:3);
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            staff.level(6);staff.updateWand(false);staff.wand().fillBattleCharge();
            check(h.belongings.weapon()==staff&&staff.wand() instanceof WandOfMagicMissile,"real native starting staff");
            for(Hero a:r.party.heroes()){
                CloakOfShadows cloak=new CloakOfShadows();cloak.identify(false);
                check(cloak.collect(a.belongings.backpack),"actual artifact fixture");
                CoopEquipmentSmoke.equip(r,a,cloak,CoopEquipment.ARTIFACT);
            }
            rat(r,c,5000,5000).defenseSkill=0;
            return c;
        }
        private static void zapStaff(CoopGeneratedRun r,Hero h,int c){
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            act(r,h,Kind.ZAP_WAND,handle(r,h,staff),c,true);
        }
        static void original(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            Wand w=staff.wand();
            CoopFirstShopSmoke.untilDue(r,h);w.fillBattleCharge();
            float before=charge(w);int lvl=w.buffedLvl(),peerShield=p.shielding();
            zapStaff(r,h,c);
            check(charge(w)==before-1&&h.buff(Barrier.class)!=null
                    &&h.shielding()==Math.round(lvl*.67f*2)
                    &&h.buff(Talent.EmpoweredStrikeTracker.class)!=null
                    &&p.buff(Talent.EmpoweredStrikeTracker.class)==null&&p.shielding()==peerShield,"native full-staff shield and personal empowered cast");
            CoopFirstShopSmoke.untilDue(r,h);
            CloakOfShadows my=h.belongings.getItem(CloakOfShadows.class),other=p.belongings.getItem(CloakOfShadows.class);
            my.clearBattleCharge();other.clearBattleCharge();
            w.clearBattleCharge();
            Char enemy=Actor.findChar(c);
            int hp=enemy.HP;
            check(Wand.procChanceMultiplier(h)==2.5f&&Wand.procChanceMultiplier(p)==1f,"owner multiplier only");
            act(r,h,Kind.ATTACK,enemy.id(),0,true);
            check(enemy.HP<hp&&w.partialCharge==.5f&&Math.abs(meter(my)-.375f)<.001f&&meter(other)==0
                    &&h.buff(Talent.EmpoweredStrikeTracker.class)==null,"one real hit recharges only owner's artifact with rank3 (1.5 turns) and half wand charge: hp="+hp+"->"+enemy.HP
                    +", wand="+w.partialCharge+", own="+meter(my)+", peer="+meter(other)+", empowered="+(h.buff(Talent.EmpoweredStrikeTracker.class)!=null));
            // Deterministic isolated native damage-proc unit, in addition to the
            // full actual scheduled attack above. Identical input damage, both seats.
            Buff.prolong(h,Talent.EmpoweredStrikeTracker.class,10f);
            check(staff.proc(h,enemy,100)==150,"rank3 empowers owner's exact native proc by 50%");
        }
        private static void detail(CoopGeneratedRun r,int seat,int icon,String metric){
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
                com.badlogic.gdx.utils.JsonValue parsed=new com.badlogic.gdx.utils.JsonReader().parse(
                        com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,true,-1));
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(parsed,i);
                boolean found=false;
                for(com.badlogic.gdx.utils.JsonValue row:parsed.get("selfBuffDetails"))
                    if(row.getInt("icon")==icon){
                        found=true;
                        check("NATIVE".equals(row.getString("mode"))&&row.getFloat("turns")>=0
                                &&(metric==null||metric.equals(row.getString("metric"))),"native personal duration and stack detail");
                    }
                check(found==(i==seat),"private buff detail");
            }
        }
        private static void focus(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            Wand w=staff.wand();
            Wand other=collect(h,new WandOfFrost(),2);
            h.STR=staff.STRReq()+14; // explicit strength fixture, not earned advancement
            int str=staff.STRReq(),excess=h.STR()-str;
            check(staff.reachFactor(h)==1+MagesStaff.longArmReachBonus(Math.max(0,excess),2)&&staff.reachFactor(p)==1,"native strength-based reach only owner");
            CoopFirstShopSmoke.untilDue(r,h);w.fillBattleCharge();
            int lvl=w.buffedLvl();float full=charge(w);
            zapStaff(r,h,c);
            check(h.buff(FocusedCasting.class).levelBonus()==1&&charge(w)==full-1&&w.buffedLvl()==lvl+1
                    &&p.buff(FocusedCasting.class)==null,"first native cast starts concentration");
            CoopFirstShopSmoke.untilDue(r,h);w.curCharges=0;w.partialCharge=.5f;
            check(w.hasChargeForCast(h)&&!w.hasChargeForCast(p),"only owner's focus permits real fractional cast");
            zapStaff(r,h,c);
            check(charge(w)==0&&h.buff(FocusedCasting.class).levelBonus()==2&&w.buffedLvl()==lvl+2,"zero integer charge half-cost cast increments native stack");
            detail(r,seat,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.FOCUSED_CASTING,"+2");
            CoopFirstShopSmoke.untilDue(r,h);w.clearBattleCharge();
            act(r,h,Kind.ATTACK,Actor.findChar(c).id(),0,true);
            check(h.buff(FocusedCasting.class)==null&&h.buff(ArcaneConfluence.class)!=null
                    &&p.buff(ArcaneConfluence.class)==null&&w.partialCharge==.5f,"actual melee cancels focus and starts native gathering");
            detail(r,seat,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARCANE_CONFLUENCE,null);
            CoopFirstShopSmoke.untilDue(r,h);other.fillBattleCharge();
            act(r,h,Kind.ZAP_WAND,handle(r,h,other),c,true);
            check(h.buff(ArcaneConfluence.class)==null,"any physical wand interrupts gathering");
            CoopFirstShopSmoke.untilDue(r,h);
            act(r,h,Kind.ATTACK,Actor.findChar(c).id(),0,true);
            check(h.buff(ArcaneConfluence.class)!=null,"actual melee starts fresh gathering");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-battlemage-talent-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=store.read(),proof=root.getBundle("staffTalentProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        ArcaneConfluence ac=h.buff(ArcaneConfluence.class);
                        check(ac!=null&&ac.id()==proof.getInt("ac")&&Math.abs(ac.cooldown()-proof.getFloat("cooldown"))<.001f
                                &&p.buff(ArcaneConfluence.class)==null,"fresh JVM native gathering actor and timer");
                        for(int i=0;i<3;i++)check(h.metamorphedTalents.get(OLD[i])==NEW[i]&&h.pointsInTalent(NEW[i])==(i==2?2:3),"fixture's native replacement mapping persisted");
                        MagesStaff staff=h.belongings.getItem(MagesStaff.class);
                        Wand own=h.belongings.getItem(WandOfFrost.class),other=p.belongings.getItem(MagesStaff.class).wand();
                        for(int n=0;n<1000&&ac.cooldown()>0;n++)next(r);
                        // Selection of the actual delayed actor is authoritative.
                        for(int n=0;n<1000&&r.driver.due()!=ac&&h.buff(ArcaneConfluence.class)!=null;n++)next(r);
                        check(h.buff(ArcaneConfluence.class)==ac,"native delayed deadline");
                        staff.wand().fillBattleCharge();own.clearBattleCharge();other.clearBattleCharge();
                        next(r);
                        check(h.buff(ArcaneConfluence.class)==null&&charge(own)==3&&charge(other)==0,"rank3 overflow uses native 2*1.5, owner only: own="+charge(own)+" peer="+charge(other)+" pending="+(h.buff(ArcaneConfluence.class)!=null));
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                int c=fixture(r,seat,!"original".equals(mode));
                if("original".equals(mode))original(r,seat,c);
                else{
                    focus(r,seat,c);
                    ArcaneConfluence ac=r.party.heroes()[seat].buff(ArcaneConfluence.class);
                    Bundle root=r.checkpoint(),proof=new Bundle();
                    proof.put("ac",ac.id());proof.put("cooldown",ac.cooldown());root.put("staffTalentProof",proof);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(root);}
                }
            }
            System.out.println("PASS native Battlemage staff talent diagnostic "+mode+" seat "+seat);
        }
    }

    /** Select only real private quotes; the original imbue is a zero-time item mutation. */
    public static final class StaffImbueSmoke {
        static final int HIDDEN=Integer.MIN_VALUE;
        static CoopWorldJournal.InventoryItem row(CoopGeneratedRun r,Hero h,com.shatteredpixel.shatteredpixeldungeon.items.Item i){
            int id=handle(r,h,i);
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(r.party.slotOf(h)).inventory)if(row.handle==id)return row;
            throw new AssertionError("item not projected");
        }
        static int[] quote(CoopGeneratedRun r,Hero h,MagesStaff staff,Wand target){
            int id=handle(r,h,target);
            int[] offers=row(r,h,staff).staffImbueOffers();
            for(int i=0;i<offers.length;i+=3)if(offers[i]==id)return new int[]{offers[i+1],offers[i+2]};
            throw new AssertionError("missing native private quote");
        }
        static int charger(Hero h,Wand w){
            for(Wand.Charger c:h.buffs(Wand.Charger.class))if(c.wand()==w)return c.id();
            throw new AssertionError("missing physical native wand charger");
        }
        public static void fixture(CoopGeneratedRun r,int slot){
            CoopTransitionSmoke.clearThreats(r);
            for(Hero h:r.party.heroes()){
                while(h.lvl<8)h.earnExp(h.maxExp(),null);
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.WAND_PRESERVATION.ordinal()+1,0,true);
                check(h.pointsInTalent(Talent.WAND_PRESERVATION)==1,"legitimate native rank");
                MagesStaff staff=h.belongings.getItem(MagesStaff.class);
                staff.level(2);staff.updateWand(false);
                Wand frost=collect(h,new WandOfFrost(),4);
                Wand cursed=new WandOfCorrosion();cursed.level(3);cursed.cursed=true;
                check(cursed.collect(h.belongings.backpack),"controlled unknown cursed native wand fixture");
                cursed.levelKnown=false;cursed.cursedKnown=false;cursed.curChargeKnown=false;
            }
            check(CoopParty.portedSubclass(HeroSubClass.BATTLEMAGE),"fixed original specialization admitted on candidate branch");
        }
        static void first(CoopGeneratedRun r,int slot){
            Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            MagesStaff staff=h.belongings.getItem(MagesStaff.class),other=peer.belongings.getItem(MagesStaff.class);
            Wand prev=staff.wand(),target=h.belongings.getItem(WandOfFrost.class);
            int handle=handle(r,h,staff),foreign=handle(r,peer,other);
            int[] qt=quote(r,h,staff,target),pt=quote(r,peer,other,peer.belongings.getItem(WandOfFrost.class));
            check(row(r,h,staff).staffImbuePreserve&&qt[1]==5&&quote(r,h,staff,h.belongings.getItem(WandOfCorrosion.class))[1]==HIDDEN,
                    "owner-visible native level, preserve warning, unknown wand hides outcome");
            for(int n=0;n<2;n++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(n);
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(
                        new com.badlogic.gdx.utils.JsonReader().parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,true,-1)),n);
            }
            act(r,h,Kind.STAFF_IMBUE,foreign,pt[0],false);
            act(r,peer,Kind.STAFF_IMBUE,handle,qt[0],false);
            act(r,h,Kind.STAFF_IMBUE,handle,pt[0],false);
            // Changing an actual input item invalidates the original confirmation
            // even if the ordinary handle did not change (known/unknown state).
            target.level(5);act(r,h,Kind.STAFF_IMBUE,handle,qt[0],false);target.level(4);
            CoopFirstShopSmoke.untilDue(r,h);
            int before=charger(h,prev);prev.curCharges=2;target.curCharges=1;
            float due=Actor.absoluteTime()+h.cooldown();int q=quote(r,h,staff,target)[0];
            act(r,h,Kind.STAFF_IMBUE,handle(r,h,staff),q,true);
            check(staff.wand()==target&&staff.trueLevel()==5&&target.trueLevel()==5&&target.curCharges==3
                    &&h.belongings.contains(prev)&&prev.trueLevel()==0&&!h.belongings.contains(target)
                    &&charger(h,prev)!=before&&CoopItemTransferSmoke.charges(h,target)
                    &&!CoopItemTransferSmoke.charges(peer,target)&&other.wand() instanceof WandOfMagicMissile
                    &&h.buff(Talent.WandPreservationCounter.class).count()==1&&peer.buff(Talent.WandPreservationCounter.class)==null
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-due)<.001f,"native level merge, old physical wand +0, exact charger ownership and zero time");
            check(h.quickSlots().getSlot(staff)>=0&&!row(r,h,staff).staffImbuePreserve,"native quickslot retained and once-only preservation");
            act(r,h,Kind.STAFF_IMBUE,handle,q,false);
        }
        static void second(CoopGeneratedRun r,int slot){
            Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            Wand prev=staff.wand(),cursed=h.belongings.getItem(WandOfCorrosion.class);
            int[] q=quote(r,h,staff,cursed);
            check(q[1]==HIDDEN&&!row(r,h,staff).staffImbuePreserve,"unidentified level not disclosed and no second preservation");
            act(r,h,Kind.STAFF_IMBUE,handle(r,h,staff),q[0],true);
            check(staff.wand()==cursed&&staff.cursed&&staff.cursedKnown&&staff.hasCurseEnchant()&&cursed.cursed
                    &&!h.belongings.contains(prev)&&!CoopItemTransferSmoke.charges(h,prev)&&h.buff(Talent.WandPreservationCounter.class).count()==1
                    &&row(r,h,staff).zapAllowed&&"ENEMY".equals(row(r,h,staff).zapAim)&&peer.belongings.getItem(MagesStaff.class).wand() instanceof WandOfMagicMissile,
                    "native curse confirmed, old wand destroyed, discarded old charger gone, partner unaffected");
            act(r,h,Kind.UNEQUIP_ITEM,handle(r,h,staff),0,false);
        }
        static void cure(CoopGeneratedRun r,int slot){
            Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            check(staff.cursed&&staff.hasCurseEnchant()&&staff.wand().cursed
                    &&h.buff(Talent.WandPreservationCounter.class).count()==1&&h.belongings.getItem(WandOfMagicMissile.class)!=null
                    &&peer.buff(Talent.WandPreservationCounter.class)==null,"persisted native curse, old wand and exact owner preservation");
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse();
            scroll.identify(false);check(scroll.collect(h.belongings.backpack),"native curse removal fixture");
            act(r,h,Kind.READ_TARGET_SCROLL,handle(r,h,scroll),handle(r,h,staff),true);
            check(!staff.cursed&&!staff.hasCurseEnchant()&&!staff.wand().cursed&&row(r,h,staff).zapAllowed
                    &&h.belongings.getItem(scroll.getClass())==null&&staff.wand() instanceof WandOfCorrosion,
                    "actual native remove-curse restores embedded wand usability");
            int c=CoopTransitionSmoke.adjacent(r.floor,h.pos);
            Rat enemy=rat(r,c,500,500);
            staff.wand().fillBattleCharge();
            act(r,h,Kind.ZAP_WAND,handle(r,h,staff),c,true);
            check(staff.wand().curCharges<staff.wand().maxCharges&&enemy.isAlive(),"real newly imbued wand casts from same physical staff");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-imbue-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=store.read(),proof=root.getBundle("imbueProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[slot];MagesStaff staff=h.belongings.getItem(MagesStaff.class);
                        check(charger(h,staff.wand())==proof.getInt("staffCharger")
                                &&charger(h,h.belongings.getItem(WandOfMagicMissile.class))==proof.getInt("oldCharger"),"both real item-owned timer ids survive restart");
                        cure(r,slot);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                fixture(r,slot);first(r,slot);second(r,slot);
                Hero h=r.party.heroes()[slot];MagesStaff staff=h.belongings.getItem(MagesStaff.class);
                Bundle root=r.checkpoint(),proof=new Bundle();
                proof.put("staffCharger",charger(h,staff.wand()));proof.put("oldCharger",charger(h,h.belongings.getItem(WandOfMagicMissile.class)));
                root.put("imbueProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(root);}
            }
            System.out.println("PASS native staff private imbue "+mode+" seat "+slot);
        }
    }

    /** Delayed post-hit actor and existing native summon are exercised in new JVMs. */
    public static final class StaffPersistSmoke {
        static Bundle write(CoopGeneratedRun r,int seat,String scenario){
            BattlemageSmoke.fixture(r,seat,scenario);
            Hero h=BattlemageSmoke.owner,p=BattlemageSmoke.peer;
            MagesStaff staff=BattlemageSmoke.staff;
            int[] cells=line(r);
            CoopFirstShopSmoke.moveFixture(r,h,cells[0]);
            CoopFirstShopSmoke.moveFixture(r,p,cells[4]);
            Rat enemy=rat(r,cells[2],5000,5000);
            Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,50f);
            if("earth".equals(scenario)){
                for(int n=0;n<5&&guardian(r,h)==null;n++){
                    CoopFirstShopSmoke.untilDue(r,h);staff.wand().fillBattleCharge();
                    act(r,h,Kind.ZAP_WAND,handle(r,h,staff),enemy.pos,true);
                }
                check(guardian(r,h)!=null,"actual owner staff summon");
                Wand q=collect(p,new WandOfLivingEarth(),5);
                for(int n=0;n<5&&guardian(r,p)==null;n++){
                    CoopFirstShopSmoke.untilDue(r,p);q.fillBattleCharge();
                    zap(r,p,q,enemy.pos,true);
                }
                check(guardian(r,p)!=null,"actual peer summon");
            }
            // Only relocate fixture characters, never substitute their actual actions or effects.
            int attackCell=-1;
            for(int k:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=enemy.pos+k;
                if(r.floor.insideMap(c)&&r.floor.passable[c]&&Actor.findChar(c)==null&&r.floor.traps.get(c)==null){attackCell=c;break;}
            }
            check(attackCell>=0,"clear melee fixture");
            CoopFirstShopSmoke.moveFixture(r,h,attackCell);
            BattlemageSmoke.ready(r,enemy);
            if("frost".equals(scenario))Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class,20f);
            WandOfLivingEarth.EarthGuardian a=guardian(r,h),b=guardian(r,p);
            if("earth".equals(scenario)){
                check(a!=null&&b!=null,"both actual summons present at attack");
                a.HP=1;b.HP=1;
            }
            act(r,h,Kind.ATTACK,enemy.id(),0,true);
            Bundle proof=new Bundle();proof.put("enemy",enemy.id());
            if("earth".equals(scenario)){
                check(a.HP>1&&b.HP==1&&a.summonOwner()==h&&b.summonOwner()==p
                    &&a.defenseSkill==(h.lvl+4)/2&&b.defenseSkill==(p.lvl+4)/2,
                    "native melee restoration repairs and scales actual owner's guardian only");
                proof.put("a",a.id());proof.put("b",b.id());proof.put("aHP",a.HP);
            }else{
                WandOfFrost.PendingStaffFreeze pending=enemy.buff(WandOfFrost.PendingStaffFreeze.class);
                check(pending!=null&&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null,"post-hit waiting actor");
                Bundle actor=new Bundle();pending.storeInBundle(actor);
                proof.put("actor",actor);proof.put("id",pending.id());proof.put("cooldown",pending.cooldown());
            }
            Bundle root=r.checkpoint();root.put("staffPersistProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat enemy=(Rat)Actor.findById(proof.getInt("enemy"));
            check(enemy!=null&&enemy.isAlive(),"real target restored");
            if("earth".equals(scenario)){
                WandOfLivingEarth.EarthGuardian a=guardian(r,h),b=guardian(r,p);
                check(a!=null&&b!=null&&a.id()==proof.getInt("a")&&b.id()==proof.getInt("b")
                    &&a.HP==proof.getInt("aHP")&&b.HP==1&&a.defenseSkill==(h.lvl+4)/2
                    &&b.defenseSkill==(p.lvl+4)/2,"native distinct owner guardian identities and HP persisted");
                BattlemageSmoke.owner=h;BattlemageSmoke.peer=p;BattlemageSmoke.staff=h.belongings.getItem(MagesStaff.class);
                BattlemageSmoke.ready(r,enemy);a.HP=1;b.HP=1;
                check(r.floor.adjacent(h.pos,enemy.pos),"restored native melee position");
                act(r,h,Kind.ATTACK,enemy.id(),0,true);
                check(a.HP>1&&b.HP==1&&a.summonOwner()==h&&b.summonOwner()==p,"restored guardian repaired by actual owner");
            }else{
                WandOfFrost.PendingStaffFreeze pending=enemy.buff(WandOfFrost.PendingStaffFreeze.class);
                check(pending!=null&&pending.id()==proof.getInt("id")&&Math.abs(pending.cooldown()-proof.getFloat("cooldown"))<.001f,
                    "fresh JVM pending actor id and deadline");
                Bundle actor=new Bundle(),saved=proof.getBundle("actor");
                pending.storeInBundle(actor);
                check(actor.getInt("attacker")==h.id()&&actor.getInt("duration")==saved.getInt("duration")
                    &&actor.getInt("duration")>0,"native source and exact duration persisted");
                for(int n=0;n<100&&r.driver.due()!=pending;n++)next(r);
                check(r.driver.due()==pending,"authoritative pending actor scheduled");
                next(r);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost f=enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class);
                check(f!=null&&enemy.buff(WandOfFrost.PendingStaffFreeze.class)==null
                    &&Actor.findById(proof.getInt("id"))==null,"one delayed native freeze resolved after restart");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-persist-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        store.write(write(r,seat,scenario));
                    }
                }else{
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("staffPersistProof"));}
                }
            }
            System.out.println("PASS native staff persistence "+scenario+" "+phase+" seat "+seat);
        }
    }

    public static final class CursedCastSmoke {
        public static long seed(Wand w,Hero h,int target,String type,int direction)throws Exception{
            return seed(w,h,target,type,direction,2);
        }
        public static long seed(Wand w,Hero h,int target,String type,int direction,int choices)throws Exception{
            java.lang.reflect.Method m=CursedWand.class.getDeclaredMethod("randomCoopEffect",com.shatteredpixel.shatteredpixeldungeon.items.Item.class,Hero.class,Ballistica.class);
            m.setAccessible(true);
            Ballistica bolt=new Ballistica(h.pos,target,Ballistica.MAGIC_BOLT);
            for(long i=0;i<50000;i++){
                long seed=i*918151L+731;
                com.watabou.utils.Random.pushGenerator(seed);
                try{
                    Object e=m.invoke(null,w,h,bolt);
                    if(e.getClass().getSimpleName().equals(type)&&(direction<0||com.watabou.utils.Random.Int(choices)==direction))return seed;
                }finally{com.watabou.utils.Random.popGenerator();}
            }
            throw new AssertionError("no valid native random effect "+type);
        }
        public static int fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            int c=blastCenter(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,c-1);
            CoopFirstShopSmoke.moveFixture(r,p,c-r.floor.width());
            h.HP=h.HT=40;p.HP=p.HT=40;
            Rat enemy=rat(r,c,90,100);enemy.defenseSkill=0;
            return c;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String effect=args[1];int direction=Integer.parseInt(args[2]);
            boolean imbued=args.length>3&&"staff".equals(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-native-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                int c=fixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                Rat enemy=(Rat)Actor.findChar(c);
                Wand w=collect(h,new WandOfFireblast(),5);w.cursed=w.cursedKnown=true;
                com.shatteredpixel.shatteredpixeldungeon.items.Item physical=w;
                if(imbued){
                    MagesStaff staff=h.belongings.getItem(MagesStaff.class);
                    act(r,h,Kind.STAFF_IMBUE,handle(r,h,staff),StaffImbueSmoke.quote(r,h,staff,w)[0],true);
                    check(staff.cursed&&staff.wand()==w&&staff.hasCurseEnchant(),"native curse imbued into physical staff");
                    physical=staff;
                }
                int id=handle(r,h,physical);int peerId=handle(r,p,p.belongings.getItem(MagesStaff.class));
                CoopFirstShopSmoke.untilDue(r,h);w.curCharges=3;w.partialCharge=0;
                h.HP=30;
                check(w.coopAimAllowed(h)&&w.coopAim()==Wand.CoopAim.ENEMY,"known cursed character-only permitted");
                act(r,h,Kind.ZAP_WAND,peerId,c,false);
                act(r,h,Kind.ZAP_WAND,id,p.pos,false);
                check(w.curCharges==3,"foreign handles and default FF rejected without charge");
                if("FriendlyOoze".equals(effect)){
                    allowFriendlyFire(r);effect="SelfOoze";
                }else if("FriendlyHealth".equals(effect)){
                    allowFriendlyFire(r);effect="HealthTransfer";c=p.pos;
                }else if("SelfDown".equals(effect)){
                    effect="HealthTransfer";h.HP=1;
                }else if("LightningDown".equals(effect)){
                    effect="LightningBolt";h.HP=1;
                }
                // Physical item and owner were already resolved; pin only the RNG
                // seed of the authentic selector inside the accepted native action.
                long roll=seed(w,h,c,effect,direction);
                int enemyBefore=enemy.HP,ownerBefore=h.HP,peerBefore=p.HP;
                long spent=h.actionSpendCount();
                com.watabou.utils.Random.pushGenerator(roll);
                try{act(r,h,Kind.ZAP_WAND,id,c,true);}
                finally{com.watabou.utils.Random.popGenerator();}
                check(w.curCharges==2&&w.partialCharge==0&&h.actionSpendCount()==spent+1,"one physical charge and one scheduled action");
                switch(effect){
                    case "BurnAndFreeze":
                        Char burned=direction==0?enemy:h,frozen=direction==0?h:enemy;
                        check(burned.buff(Burning.class)!=null&&burned.buff(Burning.class).responsibleChar(burned)==h
                                &&frozen.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)!=null,
                                "native opposite fire/frost and actual owner");
                        break;
                    case "Bubbles":
                        check(enemy.HP==enemyBefore&&h.HP==ownerBefore&&enemy.buff(Burning.class)==null,"native harmless bubble");
                        break;
                    case "SelfOoze":
                        check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class)!=null
                            &&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class)!=null
                            &&(p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class)!=null)==r.party.friendlyFire(),
                            "actual self/area ooze with FF-aware peer");
                        check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class).provenOwner()==h,
                            "native ooze keeps caster provenance");
                        break;
                    case "HealthTransfer":
                        int d=Dungeon.scalingDepth()*2;Char target=c==p.pos?p:enemy;
                        if("SelfDown".equals(args[1])){
                            check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.HP==0&&r.party.life(1-seat)==CoopParty.Life.ACTIVE
                                    &&target.HP==enemyBefore+d/2,"self risk uses proper native downed lifecycle, other seat remains active");
                            break;
                        }
                        int before=target==p?peerBefore:enemyBefore;
                        check(direction==0?h.HP==ownerBefore+d/2&&target.HP==before-d:
                            h.HP==ownerBefore-d&&target.HP==Math.min(target.HT,before+d/2),"native depth-scaled exact exchange");
                        break;
                    case "LightningBolt":
                        check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.HP==0&&r.party.life(1-seat)==CoopParty.Life.ACTIVE
                                &&enemy.HP<enemyBefore&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class)!=null,
                                "lethal native self electric damage downs only caster; committed effect continues and peer benefits");
                        break;
                    case "Levitate":
                        check(enemy.flying&&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation.class)!=null&&!p.flying,
                            "native levitation on actual target");
                        break;
                    case "Alarm":
                        Bundle ai=new Bundle();enemy.storeInBundle(ai);check(enemy.state==enemy.WANDERING&&ai.getInt("target")==h.pos,"native alarm beckons toward actual caster");
                        break;
                    case "MassInvuln":
                        for(Char ch:new Char[]{h,p,enemy})check(ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class)!=null
                            &&ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless.class)!=null,"native global protection");
                        break;
                }
                if(!r.party.friendlyFire())check(p.HP==peerBefore&&p.buff(Burning.class)==null
                        &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null,"peer not harmed by default");
                check(Dungeon.hero==r.party.heroes()[0],"never switch global hero");
            }
            System.out.println("PASS native cursed random effect "+args[1]+" "+direction+" seat "+seat+" "+(imbued?"staff":"wand"));
        }
    }

    public static final class StaffCurseSmoke{
        public static MagesStaff fixture(CoopGeneratedRun r,int seat,String type){
            int c=CursedCastSmoke.fixture(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat enemy=(Rat)Actor.findChar(c);
            enemy.HP=enemy.HT=5000;
            Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,300f);
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            staff.level(6);staff.updateWand(false);staff.identify(false);
            h.STR=staff.STRReq()+4;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment curse;
            switch(type){
                case "Annoying":curse=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying();break;
                case "Friendly":curse=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly();break;
                case "Dazzling":curse=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling();break;
                default:throw new AssertionError(type);
            }
            // Controlled physical curse fixture, not a replacement proc.
            staff.enchant(curse);staff.cursed=staff.cursedKnown=true;staff.wand().cursed=staff.wand().cursedKnown=true;
            check(staff.coopMeleeAllowed()&&staff.hasCurseEnchant(),"actual admitted native staff curse");
            if("Annoying".equals(type)){
                Rat witness=rat(r,c+1,500,500);
                Rat ally=rat(r,c+r.floor.width(),500,500);ally.alignment=Char.Alignment.ALLY;
                Buff.prolong(witness,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,300f);
                Buff.prolong(ally,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,300f);
                Buff.prolong(p,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,300f);
            }
            r.party.refreshVision();
            return staff;
        }
        public static Rat target(CoopGeneratedRun r,int seat){
            return (Rat)Actor.findChar(r.party.heroes()[seat].pos+1);
        }
        public static boolean triggered(CoopGeneratedRun r,int seat,String type){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat e=target(r,seat);
            switch(type){
                case "Annoying":
                    Rat witness=(Rat)Actor.findChar(e.pos+1);
                    Bundle ai=new Bundle();witness.storeInBundle(ai);
                    return witness.state==witness.WANDERING&&ai.getInt("target")==h.pos;
                case "Friendly":
                    return h.isCharmedBy(e)&&e.isCharmedBy(h);
                case "Dazzling":
                    return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class)!=null;
            }
            return false;
        }
        static void attackUntil(CoopGeneratedRun r,int seat,String type){
            Hero h=r.party.heroes()[seat];Rat enemy=target(r,seat);
            int before=enemy.HP;
            // Unforced native proc probability; seeded gameplay RNG merely makes
            // the authentic repeated actor actions reproducible.
            for(int i=0;i<150&&!triggered(r,seat,type);i++){
                CoopFirstShopSmoke.untilDue(r,h);
                com.watabou.utils.Random.pushGenerator(7593L+i*818141L);
                try{act(r,h,Kind.ATTACK,enemy.id(),0,true);}
                finally{com.watabou.utils.Random.popGenerator();}
            }
            check(triggered(r,seat,type)&&enemy.HP<before,"actual curse proc on authentic damaging melee");
        }
        static Bundle write(CoopGeneratedRun r,int seat,String type){
            fixture(r,seat,type);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat enemy=target(r,seat);
            attackUntil(r,seat,type);
            Bundle proof=new Bundle();
            proof.put("target",enemy.id());
            switch(type){
                case "Annoying":
                    Rat witness=(Rat)Actor.findChar(enemy.pos+1),ally=(Rat)Actor.findChar(enemy.pos+r.floor.width());
                    check(ally.state==ally.PASSIVE&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class)!=null,
                            "alarm only hostile population; teammate's invisibility untouched");
                    proof.put("witness",witness.id());proof.put("ally",ally.id());break;
                case "Friendly":
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm hc=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class),
                            ec=enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class);
                    check(hc.object==enemy.id()&&ec.object==h.id()&&!ec.ignoreNextHit&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class)==null,
                            "native mutual charm, hit immunity consumed, no peer charm");
                    proof.put("own",hc.id());proof.put("other",ec.id());proof.put("ownTime",hc.cooldown());proof.put("otherTime",ec.cooldown());
                    break;
                case "Dazzling":
                    check(p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class)==null,"default FF blocks peer blindness");
                    h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class).detach();
                    allowFriendlyFire(r);r.party.refreshVision();attackUntil(r,seat,type);
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness own=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class),
                            other=p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class);
                    check(other!=null&&own.cooldown()>other.cooldown(),"opt-in peer receives native half-duration blindness");
                    proof.put("own",own.id());proof.put("other",other.id());proof.put("ownTime",own.cooldown());proof.put("otherTime",other.cooldown());
                    break;
            }
            Bundle root=r.checkpoint();root.put("staffCurseProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String type,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat enemy=(Rat)Actor.findById(proof.getInt("target"));
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            check(staff.coopMeleeAllowed()&&staff.cursed&&staff.getEnchant().getClass().getSimpleName().equals(type)&&staff.wand().cursed,"same cursed legal physical staff restored");
            check(triggered(r,seat,type),"original curse effect state survived new JVM");
            if("Annoying".equals(type)){
                Rat witness=(Rat)Actor.findById(proof.getInt("witness")),ally=(Rat)Actor.findById(proof.getInt("ally"));
                check(witness.state==witness.WANDERING&&ally.state==ally.PASSIVE&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class)!=null,
                        "real alarm target and peer invisibility persisted");
            }else{
                Buff a,b;
                if("Friendly".equals(type)){
                    a=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class);
                    b=enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class);
                }else{
                    a=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class);
                    b=p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class);
                }
                check(a!=null&&b!=null&&a.id()==proof.getInt("own")&&b.id()==proof.getInt("other")
                        &&Math.abs(a.cooldown()-proof.getFloat("ownTime"))<.001f&&Math.abs(b.cooldown()-proof.getFloat("otherTime"))<.001f,
                        "real curse buff actor identity and deadlines restored");
                if("Friendly".equals(type)){
                    int hp=enemy.HP;
                    act(r,h,Kind.ATTACK,enemy.id(),0,false);
                    check(enemy.HP==hp&&h.isCharmedBy(enemy),"native restored charm prevents attack without spending time");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-curse-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        store.write(write(r,seat,type));
                    }
                }else{
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,type,root.getBundle("staffCurseProof"));}
                }
            }
            System.out.println("PASS native melee curse "+type+" "+phase+" seat "+seat);
        }
    }

    public static final class StaffHazardSmoke{
        public static MagesStaff fixture(CoopGeneratedRun r,int seat,String type){
            int c=CursedCastSmoke.fixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HP=h.HT=1000;p.HP=p.HT=1000;
            Rat enemy=(Rat)Actor.findChar(c);enemy.HP=enemy.HT=10000;
            Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,1000f);
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);staff.level(6);staff.updateWand(false);staff.identify(false);h.STR=staff.STRReq()+4;
            staff.enchant("Displacing".equals(type)?new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing():
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive());
            staff.cursed=staff.cursedKnown=true;staff.wand().cursed=staff.wand().cursedKnown=true;
            check(staff.coopMeleeAllowed(),"actual admitted physical curse");
            if("Explosive".equals(type)){
                Rat witness=rat(r,h.pos+r.floor.width(),1000,1000);
                Buff.prolong(witness,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,1000f);
            }
            return staff;
        }
        public static int fuse(MagesStaff staff){
            Bundle b=new Bundle();staff.getEnchant().storeInBundle(b);return b.getInt("durability");
        }
        static void attack(CoopGeneratedRun r,Hero h,Char target,long seed){
            CoopFirstShopSmoke.untilDue(r,h);
            com.watabou.utils.Random.pushGenerator(seed);
            try{act(r,h,Kind.ATTACK,target.id(),0,true);}
            finally{com.watabou.utils.Random.popGenerator();}
        }
        static void teleport(CoopGeneratedRun r,Hero h,Char target){
            int old=target.pos;Buff.prolong(target,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,500f);
            for(int i=0;i<150&&target.pos==old;i++)attack(r,h,target,731L+819721L*i);
            int c=target.pos;
            check(c!=old&&target.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null
                    &&r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&!r.floor.secret[c]
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.getTransition(c)==null&&Actor.findChar(c)==target,
                    "native same-floor safe displacement and root clearing");
            if(target instanceof Hero){
                com.watabou.utils.PathFinder.buildDistanceMap(old,r.floor.passable);
                check(com.watabou.utils.PathFinder.distance[c]!=Integer.MAX_VALUE,"PVP landing remains connected");
            }
        }
        static Bundle write(CoopGeneratedRun r,int seat,String type){
            MagesStaff staff=fixture(r,seat,type);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat enemy=(Rat)Actor.findChar(h.pos+1);Bundle proof=new Bundle();proof.put("enemy",enemy.id());
            if("Displacing".equals(type)){
                int old=enemy.pos;teleport(r,h,enemy);
                int enemyPos=enemy.pos;
                check(p.pos!=old&&p.pos!=enemyPos,"no peer displacement during native enemy hit");
                CoopFirstShopSmoke.moveFixture(r,p,old);p.HT=p.HP=10000;
                act(r,h,Kind.ATTACK,p.id(),0,false);
                check(p.pos==old,"default FF movement rejected");
                allowFriendlyFire(r);teleport(r,h,p);
                proof.put("enemyPos",enemyPos);proof.put("heroPos",p.pos);
            }else{
                int unsafe=h.pos-1;
                com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
                Heap heap=r.floor.drop(potion,unsafe);
                check(!staff.coopMeleeAllowed(h,enemy),"unsafe potion blast preflight");
                int f=fuse(staff),hp=enemy.HP;
                act(r,h,Kind.ATTACK,enemy.id(),0,false);
                check(fuse(staff)==f&&enemy.HP==hp&&heap.items.contains(potion),"unsafe attack no damage, spending or destroying item");
                heap.destroy();
                int grass=h.pos-r.floor.width();
                Level.set(grass,Terrain.GRASS);
                int goldCell=h.pos-1;
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold().quantity(13),goldCell);
                int chestCell=h.pos+r.floor.width()-1;
                Heap chest=r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food(),chestCell);
                chest.type=Heap.Type.CHEST;
                check(staff.coopMeleeAllowed(h,enemy),"audited ordinary heap/terrain allowed");
                int previous=fuse(staff);boolean reduced=false;
                for(int i=0;i<150&&fuse(staff)>10;i++){
                    attack(r,h,enemy,3189L+918151L*i);
                    int now=fuse(staff);check(now<=previous&&now>=0,"native nonnegative descending fuse before explosion");
                    reduced|=now<previous;previous=now;
                }
                check(reduced&&fuse(staff)>0&&fuse(staff)<=10,"actual native hot fuse, no prior blast");
                proof.put("fuse",fuse(staff));proof.put("grass",grass);proof.put("gold",goldCell);proof.put("chest",chestCell);
                proof.put("witness",Actor.findChar(h.pos+r.floor.width()).id());
                check(h.HP==1000&&p.HP==1000&&r.floor.map[grass]==Terrain.GRASS&&r.floor.heaps.get(goldCell)!=null
                        &&chest.type==Heap.Type.CHEST,"no premature blast side effects");
            }
            Bundle root=r.checkpoint();root.put("staffHazardProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String type,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat enemy=(Rat)Actor.findById(proof.getInt("enemy"));
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            check(staff.coopMeleeAllowed()&&staff.cursed&&staff.getEnchant().getClass().getSimpleName().equals(type),"exact cursed staff persisted");
            if("Displacing".equals(type)){
                check(enemy.pos==proof.getInt("enemyPos")&&p.pos==proof.getInt("heroPos")&&r.party.friendlyFire()
                        &&Actor.findChar(enemy.pos)==enemy&&Actor.findChar(p.pos)==p,"both actual displaced actors and consent persisted");
            }else{
                check(fuse(staff)==proof.getInt("fuse")&&h.HP==1000&&p.HP==1000,"exact physical hot fuse restored in new JVM");
                Rat witness=(Rat)Actor.findById(proof.getInt("witness"));
                int witnessHP=witness.HP,enemyHP=enemy.HP;
                long output=r.party.combatStats().run(seat).dealt;
                for(int i=0;i<100&&fuse(staff)!=100;i++)attack(r,h,enemy,7319L+i*89173L);
                check(fuse(staff)==100&&h.HP<1000&&p.HP==1000&&witness.HP<witnessHP&&enemy.HP<enemyHP
                        &&r.party.combatStats().run(seat).dealt-output>=witnessHP-witness.HP,
                        "native owner/self and bystander damage, actual output credited, default FF protection, fuse reset");
                check(r.floor.map[proof.getInt("grass")]==Terrain.EMBERS&&r.floor.heaps.get(proof.getInt("gold"))==null
                        &&r.floor.heaps.get(proof.getInt("chest")).type==Heap.Type.HEAP,"original grass burn, ordinary supplies destroyed, chest opened");
                allowFriendlyFire(r);
                int hp=p.HP;
                for(int i=0;i<150&&p.HP==hp;i++)attack(r,h,enemy,3641L+i*819731L);
                check(p.HP<hp&&fuse(staff)==100,"mutual consent enables native explosion damage to peer");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-hazard-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        store.write(write(r,seat,type));
                    }
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,type,root.getBundle("staffHazardProof"));}
                }
            }
            System.out.println("PASS native melee hazardous curse "+type+" "+phase+" seat "+seat);
        }
    }

    public static final class PressurizedSmoke{
        public static MagesStaff fixture(CoopGeneratedRun r,int seat){
            int c=CursedCastSmoke.fixture(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat enemy=(Rat)Actor.findChar(c);enemy.HP=enemy.HT=5000;
            Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,1000f);
            h.HP=h.HT=1000;p.HP=p.HT=1000;
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            staff.level(6);staff.updateWand(false);staff.identify(false);h.STR=staff.STRReq()+4;
            staff.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous());
            check(!staff.coopMeleeAllowed(),"unreviewed full random curse remains closed");
            act(r,h,Kind.ATTACK,enemy.id(),0,false);
            staff.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Pressurized());staff.cursed=staff.cursedKnown=true;
            staff.wand().cursed=staff.wand().cursedKnown=true;
            check(staff.coopMeleeAllowed(),"physical native geyser curse admitted");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental fiery=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
            fiery.pos=c+r.floor.width();fiery.HP=fiery.HT=1000;fiery.state=fiery.PASSIVE;
            r.floor.mobs.add(fiery);Actor.add(fiery);
            Buff.prolong(fiery,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,1000f);
            r.party.refreshVision();
            return staff;
        }
        static void strike(CoopGeneratedRun r,int seat,Rat enemy,boolean unsafe){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=enemy.pos,oldOwner=h.pos,oldPeer=p.pos,peerHP=0;
            // A dry center makes the native terrain conversion an observable
            // receipt of the unforced stochastic curse proc.
            check(!r.floor.water[c],"dry center");
            for(int i=0;i<150&&!r.floor.water[c];i++){
                CoopFirstShopSmoke.untilDue(r,h);
                Buff.affect(p,Burning.class).reignite(p);
                GameScene.add(Blob.seed(c,3,Fire.class));
                peerHP=p.HP;long before=h.actionSpendCount();
                com.watabou.utils.Random.pushGenerator(5813L+i*818141L);
                try{act(r,h,Kind.ATTACK,enemy.id(),0,true);}
                finally{com.watabou.utils.Random.popGenerator();}
                check(h.actionSpendCount()==before+1,"one authentic physical attack even if native geyser pushes caster");
            }
            check(r.floor.water[c]&&Fire.volumeAt(c,Fire.class)==0&&p.buff(Burning.class)==null
                    &&h.pos!=oldOwner,"native flood/extinguish and caster self knockback");
            if(unsafe)check(enemy.pos==c&&r.floor.map[c+2]==Terrain.WELL,"unaudited landing safely withheld, original well retained");
            else check(enemy.pos==c+2,"native melee geyser directs center away from actual attacker");
            if(r.party.friendlyFire())check(p.pos!=oldPeer,"opt-in adjacent teammate displaced by original geyser");
            else check(p.pos==oldPeer&&p.HP==peerHP,"default FF protects peer motion and damage, beneficial extinguish remains");
        }
        static Bundle write(CoopGeneratedRun r,int seat){
            fixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat enemy=(Rat)Actor.findChar(h.pos+1);
            Char fiery=Actor.findChar(enemy.pos+r.floor.width());int oldFiery=fiery.pos,oldHP=fiery.HP;
            long out=r.party.combatStats().run(seat).dealt;int c=enemy.pos;
            strike(r,seat,enemy,false);
            check(fiery.HP<oldHP&&fiery.pos!=oldFiery&&r.party.combatStats().run(seat).dealt-out>=oldHP-fiery.HP,
                    "native fiery splash and impact credited to actual owner, not primary");
            Bundle root=r.checkpoint(),proof=new Bundle();
            proof.put("center",c);proof.put("enemy",enemy.id());proof.put("fiery",fiery.id());proof.put("enemyPos",enemy.pos);
            proof.put("fieryPos",fiery.pos);proof.put("fieryHP",fiery.HP);proof.put("ownPos",h.pos);proof.put("peerPos",p.pos);
            root.put("pressurizedProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat enemy=(Rat)Actor.findById(proof.getInt("enemy"));
            Char fiery=(Char)Actor.findById(proof.getInt("fiery"));
            MagesStaff staff=h.belongings.getItem(MagesStaff.class);
            check(staff.getEnchant() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Pressurized&&staff.cursed
                    &&staff.coopMeleeAllowed()&&r.floor.water[proof.getInt("center")]
                    &&h.pos==proof.getInt("ownPos")&&p.pos==proof.getInt("peerPos")&&enemy.pos==proof.getInt("enemyPos")
                    &&fiery.pos==proof.getInt("fieryPos")&&fiery.HP==proof.getInt("fieryHP"),
                    "native terrain and actual actor state survived a fresh JVM");
            // Controlled second placement, with real opted-in friendly effects
            // and an unaudited destination which must never run its callback.
            int c=blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-r.floor.width());
            enemy.pos=c;enemy.state=enemy.PASSIVE;
            Level.set(c+2,Terrain.WELL);allowFriendlyFire(r);r.party.refreshVision();
            strike(r,seat,enemy,true);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String phase=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pressurized-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat));}
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,root.getBundle("pressurizedProof"));}
                }
            }
            System.out.println("PASS native pressurized melee "+phase+" seat "+seat);
        }
    }

    public static final class CursedAreaSmoke{
        public static void align(CoopGeneratedRun r,Hero h){
            // A newly installed native mob can reconcile exploration/combat
            // before the first pending WAIT. Observe the decision boundary,
            // then submit a WAIT only against the reconciled input epoch.
            for(int i=0;i<1000;i++){
                CoopFloorDriver.Result result=r.driver.advanceOne();
                if(result==CoopFloorDriver.Result.NEED_INPUT){
                    Actor due=r.driver.due();
                    check(due instanceof Hero,"native decision actor");
                    if(due==h)return;
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                }else check(result==CoopFloorDriver.Result.ADVANCED,"native decision alignment: "+result);
            }
            throw new AssertionError("native caster never reached decision boundary");
        }
        public static final class Fixture{
            public final CoopGeneratedRun r;
            public final int seat,c,hOld,pOld,target;
            public final String scenario;
            public final Hero h,p;
            public final Char enemy,witness;
            public final Wand wand;
            public final long output,peerOutput,spent,seed;
            public final int charge;
            public Fixture(CoopGeneratedRun r,int seat,String scenario)throws Exception{
                this.r=r;this.seat=seat;this.scenario=scenario;
                c=CursedCastSmoke.fixture(r,seat);h=r.party.heroes()[seat];p=r.party.heroes()[1-seat];
                enemy=Actor.findChar(c);enemy.HP=enemy.HT=1000;
                Buff.prolong(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,1000f);
                // Roots are required only for teleport's native root clearing;
                // they must not prevent the native geyser from moving its target.
                if(scenario.startsWith("Geyser"))Buff.detach(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class);
                h.HP=h.HT=100;p.HP=p.HT=100;
                wand=collect(h,new WandOfFireblast(),5);wand.cursed=wand.cursedKnown=true;
                if(scenario.startsWith("Lightning")){
                    witness=rat(r,h.pos+r.floor.width(),1000,1000);
                }else if(scenario.startsWith("Geyser")){
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental fire=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
                    fire.pos=c+r.floor.width();fire.HP=fire.HT=1000;fire.state=fire.PASSIVE;
                    r.floor.mobs.add(fire);Actor.add(fire);
                    Buff.prolong(fire,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,1000f);
                    witness=fire;
                }else witness=null;
                align(r,h);
                if("TeleportSelf".equals(scenario))Buff.prolong(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,1000f);
                if("TeleportPeer".equals(scenario))Buff.prolong(p,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,1000f);
                if(scenario.startsWith("Geyser")){
                    Buff.affect(p,Burning.class).reignite(p);
                    GameScene.add(Blob.seed(c,3,Fire.class));
                }
                hOld=h.pos;pOld=p.pos;target="TeleportPeer".equals(scenario)?pOld:c;
                wand.curCharges=3;wand.partialCharge=0;charge=wand.curCharges;spent=h.actionSpendCount();
                output=r.party.combatStats().run(seat).dealt;peerOutput=r.party.combatStats().run(1-seat).dealt;
                String effect=scenario.startsWith("Teleport")?"RandomTeleport":scenario.startsWith("Geyser")?"Geyser":"LightningBolt";
                int direction="TeleportSelf".equals(scenario)?1:scenario.startsWith("Teleport")?0:-1;
                seed=CursedCastSmoke.seed(wand,h,target,effect,direction);
                r.party.refreshVision();
            }
            boolean ff(){return scenario.endsWith("FF")||"TeleportPeer".equals(scenario);}
            void landing(Char ch,int old){
                check(ch.pos!=old&&r.floor.passable[ch.pos]&&!r.floor.pit[ch.pos]&&!r.floor.secret[ch.pos]
                        &&r.floor.traps.get(ch.pos)==null&&r.floor.plants.get(ch.pos)==null
                        &&r.floor.getTransition(ch.pos)==null&&Actor.findChar(ch.pos)==ch
                        &&ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null,
                        "authentic safe teleport and native root removal");
                if(ch instanceof Hero){
                    com.watabou.utils.PathFinder.buildDistanceMap(old,r.floor.passable);
                    check(com.watabou.utils.PathFinder.distance[ch.pos]!=Integer.MAX_VALUE,"hero teleport stays path connected");
                }
            }
            public void verify(boolean immediate){
                // The synchronous actor test requires an exact one-spend cast.
                // TCP may subsequently run the native impact paralysis ticks.
                check((immediate?h.actionSpendCount()==spent+1:h.actionSpendCount()>=spent+1)&&wand.curCharges==charge-1,
                    "single physical charge and authentic native action: "+h.actionSpendCount()+"/"+(spent+1)+" charges "+wand.curCharges+"/"+(charge-1));
                check(r.party.friendlyFire()==ff()&&Dungeon.hero==r.party.heroes()[0],"actual mutual consent and unchanged global hero");
                if(scenario.startsWith("Teleport")){
                    Char moved="TeleportSelf".equals(scenario)?h:"TeleportPeer".equals(scenario)?p:enemy;
                    landing(moved,moved==h?hOld:moved==p?pOld:c);
                    check((h.pos!=hOld)==(moved==h)&&(p.pos!=pOld)==(moved==p)&&(enemy.pos!=c)==(moved==enemy),
                            "exact single displaced actor");
                    check(h.HP==100&&p.HP==100&&enemy.HP==1000,"teleport alone does no damage");
                }else if(scenario.startsWith("Geyser")){
                    check(r.floor.water[c]&&Fire.volumeAt(c,Fire.class)==0&&p.buff(Burning.class)==null&&h.pos!=hOld
                            &&(p.pos!=pOld)==ff(),"native flood, self movement, beneficial extinguishing and protected peer motion");
                    check(witness.HP<1000&&witness.pos!=c+r.floor.width()&&r.party.combatStats().run(seat).dealt-output>=1000-witness.HP
                            &&r.party.combatStats().run(1-seat).dealt==peerOutput,"native fiery water damage attributed only to owner");
                    if(!ff())check(p.HP==100,"default peer damage blocked");
                }else{
                    int minimum=5+Dungeon.scalingDepth()/4,maximum=10+Dungeon.scalingDepth()/4;
                    for(Char ch:new Char[]{h,enemy,witness}){
                        int loss=(ch==h?100:1000)-ch.HP;
                        check(loss>=minimum&&loss<=maximum,"each original overlapping victim struck exactly once");
                        if(immediate)check(ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,"native half-duration stun");
                    }
                    int loss=100-p.HP;
                    check(ff()?loss>=minimum&&loss<=maximum:loss==0,"native PVP damage only by mutual consent");
                    if(immediate){
                        check((p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null)==ff(),
                                "native PVP stun only with consent");
                        for(Hero ch:new Hero[]{h,p})check(ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class)!=null,
                                "both heroes retain native recharge benefit");
                    }
                    check(r.party.combatStats().run(seat).dealt-output==2000-enemy.HP-witness.HP
                            &&r.party.combatStats().run(1-seat).dealt==peerOutput,"exact PvE lightning output credited only to actual owner");
                }
            }
            Bundle proof(){
                Bundle b=new Bundle();b.put("center",c);b.put("charge",wand.curCharges);b.put("ff",r.party.friendlyFire());
                for(Char ch:all()){
                    String id="ch"+ch.id();b.put(id+"pos",ch.pos);b.put(id+"HP",ch.HP);
                    for(Class<? extends Buff> type:buffTypes()){
                        Buff buff=ch.buff(type);String key=id+type.getSimpleName();
                        b.put(key+"id",buff==null?-1:buff.id());
                        if(buff!=null)b.put(key+"time",buff.cooldown());
                    }
                }
                int[] ids=new int[all().length];int i=0;for(Char ch:all())ids[i++]=ch.id();
                b.put("ids",ids);b.put("output",r.party.combatStats().run(seat).dealt);return b;
            }
            Char[] all(){return witness==null?new Char[]{h,p,enemy}:new Char[]{h,p,enemy,witness};}
        }
        static java.util.List<Class<? extends Buff>> buffTypes(){
            return java.util.Arrays.asList(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class);
        }
        static Bundle write(CoopGeneratedRun r,int seat,String scenario)throws Exception{
            Fixture f=new Fixture(r,seat,scenario);int id=handle(r,f.h,f.wand);
            act(r,f.h,Kind.ZAP_WAND,id,f.pOld,false);
            check(f.wand.curCharges==f.charge,"default peer targeting does not spend charge");
            if(f.ff())allowFriendlyFire(r);
            com.watabou.utils.Random.pushGenerator(f.seed);
            try{act(r,f.h,Kind.ZAP_WAND,id,f.target,true);}
            finally{com.watabou.utils.Random.popGenerator();}
            f.verify(true);Bundle root=r.checkpoint();root.put("cursedAreaProof",f.proof());return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat];
            Wand w=h.belongings.getItem(WandOfFireblast.class);
            check(w!=null&&w.cursed&&w.cursedKnown&&w.curCharges==proof.getInt("charge")&&r.party.friendlyFire()==proof.getBoolean("ff")
                    &&r.party.combatStats().run(seat).dealt==proof.getLong("output"),"exact physical charge, consent and attribution restored");
            for(int id:proof.getIntArray("ids")){
                Char ch=(Char)Actor.findById(id);String key="ch"+id;
                check(ch!=null&&ch.pos==proof.getInt(key+"pos")&&ch.HP==proof.getInt(key+"HP")&&Actor.findChar(ch.pos)==ch,
                        "exact native actor identity, position and HP restored");
                for(Class<? extends Buff> type:buffTypes()){
                    Buff buff=ch.buff(type);String b=key+type.getSimpleName();int expected=proof.getInt(b+"id");
                    check(expected<0?buff==null:buff!=null&&buff.id()==expected&&Math.abs(buff.cooldown()-proof.getFloat(b+"time"))<0.001f,
                            "exact native queued effect identity/time restored");
                }
            }
            if(scenario.startsWith("Geyser"))check(r.floor.water[proof.getInt("center")],"native water persists");
            if(scenario.startsWith("Lightning")){
                for(int i=0;i<2000&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class)!=null;i++)next(r);
                check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class)==null
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)==null,
                    "restored native stun/recharge actually expire on scheduler");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-area-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat,scenario));}
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("cursedAreaProof"));}
                }
            }
            System.out.println("PASS native curse "+scenario+" "+phase+" seat "+seat);
        }
    }

    public static final class CursedCloudSmoke{
        public static final class Fixture{
            public final CoopGeneratedRun r;
            public final Hero h,p;
            public final Char enemy,witness;
            public final Wand w;
            public final int seat,c,grass,charge;
            public final String type;
            public final boolean ff,fire;
            public final long seed,spent,out,other;
            public Fixture(CoopGeneratedRun r,int seat,String scenario)throws Exception{
                this.r=r;this.seat=seat;
                ff=scenario.endsWith("FF");type=ff?scenario.substring(0,scenario.length()-2):scenario;
                fire="FireBall".equals(type);
                c=CursedCastSmoke.fixture(r,seat);h=r.party.heroes()[seat];p=r.party.heroes()[1-seat];
                enemy=Actor.findChar(c);enemy.HP=enemy.HT=1000;
                grass=c+r.floor.width();
                witness=rat(r,grass,1000,1000);
                if(fire){
                    Level.set(grass,Terrain.GRASS);
                    Level.set(p.pos,Terrain.GRASS);
                }
                h.HP=h.HT=1000;p.HP=p.HT=1000;
                w=collect(h,new WandOfFireblast(),5);w.cursed=w.cursedKnown=true;
                CursedAreaSmoke.align(r,h);
                w.curCharges=3;w.partialCharge=0;charge=w.curCharges;
                spent=h.actionSpendCount();out=r.party.combatStats().run(seat).dealt;other=r.party.combatStats().run(1-seat).dealt;
                seed=CursedCastSmoke.seed(w,h,c,fire?"FireBall":"RandomGas",fire?-1:"Confusion".equals(type)?0:"Toxic".equals(type)?1:2,3);
            }
            public Blob cloud(){
                return CursedCloudSmoke.cloud(r,type);
            }
            public void immediate(){
                check(w.curCharges==charge-1&&h.actionSpendCount()==spent+1,"exactly one physical cursed wand action");
                Blob b=cloud();
                int cell=fire?grass:c;
                check(b!=null&&b.cur[cell]==initialVolume(type)&&source(b,cell)==h,"native exact seeded volume and physical owner");
                if(fire){
                    int min=5+Dungeon.scalingDepth(),max=10+Dungeon.scalingDepth()*2;
                    for(Char ch:new Char[]{h,enemy,witness}){
                        int loss=1000-ch.HP;
                        check(loss>=min&&loss<=max&&ch.buff(Burning.class)!=null
                                &&ch.buff(Burning.class).responsibleChar(ch)==h,"one native fireball hit and attributed burning");
                    }
                    int loss=1000-p.HP;
                    check(ff?loss>=min&&loss<=max&&p.buff(Burning.class)!=null:loss==0&&p.buff(Burning.class)==null,
                            "only mutual consent enables fireball harm");
                    check(r.party.combatStats().run(seat).dealt-out==2000-enemy.HP-witness.HP
                            &&r.party.combatStats().run(1-seat).dealt==other,"actual attributed native initial HP loss");
                }else{
                    check(h.HP==1000&&p.HP==1000&&enemy.HP==1000&&witness.HP==1000,
                            "gas cast itself seeds but does not jump a scheduled native cloud tick");
                    check(!affected(h,type)&&!affected(p,type)&&!affected(enemy,type),"no premature native gas effects");
                }
            }
        }
        static Blob cloud(CoopGeneratedRun r,String type){
            return r.floor.blobs.get("FireBall".equals(type)?Fire.class:"Confusion".equals(type)?
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas.class:"Toxic".equals(type)?
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class:
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class);
        }
        static Hero source(Blob b,int cell){
            if(b instanceof Fire)return ((Fire)b).provenOwnerAt(cell);
            if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas)b).provenOwnerAt(cell);
            if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)b).provenOwnerAt(cell);
            return ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas)b).provenOwnerAt(cell);
        }
        static int initialVolume(String type){
            return "FireBall".equals(type)?4:"Confusion".equals(type)?800:"Toxic".equals(type)?500:200;
        }
        static boolean affected(Char ch,String type){
            return "FireBall".equals(type)?ch.buff(Burning.class)!=null:"Confusion".equals(type)?
                   ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class)!=null:"Toxic".equals(type)?
                   ch.HP<1000:ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null;
        }
        static Bundle write(CoopGeneratedRun r,int seat,String scenario)throws Exception{
            Fixture f=new Fixture(r,seat,scenario);
            int id=handle(r,f.h,f.w);
            act(r,f.h,Kind.ZAP_WAND,id,f.p.pos,false);
            check(f.w.curCharges==f.charge,"nonconsented direct peer cast cannot spend charge");
            if(f.ff)allowFriendlyFire(r);
            com.watabou.utils.Random.pushGenerator(f.seed);
            try{act(r,f.h,Kind.ZAP_WAND,id,f.c,true);}
            finally{com.watabou.utils.Random.popGenerator();}
            f.immediate();
            Bundle proof=new Bundle();Blob b=f.cloud();
            proof.put("cloudId",b.id());proof.put("cloudTime",b.cooldown());proof.put("volume",b.volume);
            proof.put("cells",b.cur);proof.put("center",f.c);proof.put("grass",f.grass);proof.put("charge",f.w.curCharges);
            proof.put("enemy",f.enemy.id());proof.put("witness",f.witness.id());proof.put("ownerHP",f.h.HP);
            proof.put("peerHP",f.p.HP);proof.put("enemyHP",f.enemy.HP);proof.put("witnessHP",f.witness.HP);
            proof.put("out",r.party.combatStats().run(seat).dealt);proof.put("other",f.other);
            Bundle root=r.checkpoint();root.put("cursedCloudProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            boolean ff=scenario.endsWith("FF");String type=ff?scenario.substring(0,scenario.length()-2):scenario;
            boolean fire="FireBall".equals(type);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char enemy=(Char)Actor.findById(proof.getInt("enemy")),witness=(Char)Actor.findById(proof.getInt("witness"));
            int c=proof.getInt("center"),grass=proof.getInt("grass");Blob b=cloud(r,type);
            check(b!=null&&b.id()==proof.getInt("cloudId")&&Math.abs(b.cooldown()-proof.getFloat("cloudTime"))<0.001f
                    &&b.volume==proof.getInt("volume")&&java.util.Arrays.equals(b.cur,proof.getIntArray("cells"))
                    &&source(b,fire?grass:c)==h,"exact native cloud cells, volume, actor timing and source survive new JVM");
            check(r.party.friendlyFire()==ff&&h.belongings.getItem(WandOfFireblast.class).curCharges==proof.getInt("charge")
                    &&h.HP==proof.getInt("ownerHP")&&p.HP==proof.getInt("peerHP")&&enemy.HP==proof.getInt("enemyHP")
                    &&witness.HP==proof.getInt("witnessHP"),"native immediate character state and physical cost restored");
            long out=proof.getLong("out");
            if(fire){
                check(enemy.buff(Burning.class).responsibleChar(enemy)==h&&witness.buff(Burning.class).responsibleChar(witness)==h,
                        "native scheduled burning owner restored");
                for(int i=0;i<1000&&(r.floor.map[grass]!=Terrain.EMBERS||enemy.HP==proof.getInt("enemyHP"));i++)next(r);
                check(r.floor.map[grass]==Terrain.EMBERS&&enemy.HP<proof.getInt("enemyHP")
                        &&(p.HP<1000)==ff&&r.party.combatStats().run(seat).dealt>out,
                        "restored ordinary flame burns real terrain and inflicts owner-attributed native delayed damage");
            }else{
                // Observe actual blob turns after restoration, not an invoked
                // evolve() or direct synthetic delivery. Stop while both
                // affected native statuses are still present.
                for(int i=0;i<2000&&!(affected(h,type)&&affected(enemy,type)&&affected(witness,type)&&(!ff||affected(p,type)));i++)next(r);
                check(affected(h,type)&&affected(enemy,type)&&affected(witness,type)&&affected(p,type)==ff,
                        "diffused native self/hostile effects and current FF protection after restore");
                check(source(b,h.pos)==h&&source(b,witness.pos)==h,"native diffusion preserves source into multiple cells");
                if("Toxic".equals(type)){
                    check(r.party.combatStats().run(seat).dealt-out==2000-enemy.HP-witness.HP
                            &&r.party.combatStats().run(1-seat).dealt==proof.getLong("other"),"exact delayed toxic output credited only to owner");
                    // A legacy unmixed checkpoint used one proven_caster_id.
                    Bundle old=new Bundle();b.storeInBundle(old);old.put("fire_casters",new int[0]);old.put("proven_caster_id",h.id());
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas legacy=new com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas();
                    legacy.restoreFromBundle(old);
                    check(source(legacy,h.pos)==h&&source(legacy,witness.pos)==h,"legacy whole-cloud ownership upgraded without changing cell volume");
                    // Independent later casts can now coexist on a shared
                    // floor. A real native diffusion overlap is deliberately
                    // unproven, never falsely attributed to either seat.
                    b.fullyClear();
                    int left=c-2,right=c+2;
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.seedFromCast(left,500,h);
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.seedFromCast(right,500,p);
                    check(source(b,left)==h&&source(b,right)==p,"distinct physical owner proofs on same cloud actor");
                    for(int i=0;i<1000&&b.cur[c]==0;i++)next(r);
                    check(b.cur[c]>0&&source(b,c)==null&&source(b,left)==h&&source(b,right)==p,
                            "mixed actual diffusion cell unproven while separate source regions retain ownership");
                    Bundle mixed=new Bundle();b.storeInBundle(mixed);
                    check(mixed.getInt("proven_caster_id")==0,"mixed owner map never serialized as one legacy owner");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-cloud-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat,scenario));}
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("cursedCloudProof"));}
                }
            }
            System.out.println("PASS native cursed cloud "+scenario+" "+phase+" seat "+seat);
        }
    }

    public static final class CursedSummonSmoke{
        public static final class Fixture{
            public final CoopGeneratedRun r;public final Hero h,p;
            public final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob enemy;
            public final Wand w;public final int c,seat,charge,expected,exp0,exp1,kills;
            public final boolean summon,mimic;public final long seed,spent;
            public final java.util.Set<Integer> before=new java.util.HashSet<>();
            public final com.shatteredpixel.shatteredpixeldungeon.items.Item prize;
            @SuppressWarnings("unchecked")
            public Fixture(CoopGeneratedRun r,int seat,String scenario)throws Exception{
                this.r=r;this.seat=seat;summon=scenario.startsWith("Summon");
                c=CursedCastSmoke.fixture(r,seat);h=r.party.heroes()[seat];p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=1000;
                Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> type=
                    (Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob>)Class.forName(
                        "com.shatteredpixel.shatteredpixeldungeon.actors.mobs."+(summon?"Rat":scenario));
                mimic=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic.class.isAssignableFrom(type);
                if(type==Rat.class){enemy=(Rat)Actor.findChar(c);prize=null;}
                else{
                    ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)Actor.findChar(c)).destroyWithoutRewards();
                    if(mimic){
                        prize=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
                        enemy=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic.fromContent(c,
                            (Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic>)type,Dungeon.depth,
                            java.util.Arrays.asList(prize,new com.shatteredpixel.shatteredpixeldungeon.items.Gold(31)));
                    }else{
                        prize=null;enemy=type.getDeclaredConstructor().newInstance();enemy.pos=c;
                    }
                    enemy.alignment=Char.Alignment.ENEMY;enemy.state=enemy.PASSIVE;r.floor.mobs.add(enemy);Actor.add(enemy);
                }
                enemy.HP=enemy.HT=1000;r.party.refreshVision();
                w=collect(h,new WandOfFireblast(),5);w.cursed=w.cursedKnown=true;
                CursedAreaSmoke.align(r,h);w.curCharges=3;w.partialCharge=0;charge=w.curCharges;spent=h.actionSpendCount();
                exp0=h.exp;exp1=p.exp;kills=com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)before.add(m.id());
                expected=summon?Integer.parseInt(scenario.substring("Summon".length())):1;
                if(summon){
                    check(com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap.coopCastAllowed(c),"audited ordinary pressure on all native destinations");
                    long chosen=0;
                    java.lang.reflect.Method select=CursedWand.class.getDeclaredMethod("randomCoopEffect",com.shatteredpixel.shatteredpixeldungeon.items.Item.class,Hero.class,Ballistica.class);
                    select.setAccessible(true);
                    Ballistica bolt=new Ballistica(h.pos,c,Ballistica.MAGIC_BOLT);
                    for(long i=0;i<50000;i++){
                        long roll=i*918151L+731;com.watabou.utils.Random.pushGenerator(roll);
                        try{
                            Object e=select.invoke(null,w,h,bolt);
                            if(!"SummonMonsters".equals(e.getClass().getSimpleName()))continue;
                            int n=1;
                            if(com.watabou.utils.Random.Int(2)==0){n++;if(com.watabou.utils.Random.Int(2)==0)n++;}
                            if(n==expected){chosen=roll;break;}
                        }finally{com.watabou.utils.Random.popGenerator();}
                    }
                    check(chosen!=0,"native selection and native count rolls");seed=chosen;
                }else seed=CursedCastSmoke.seed(w,h,c,"SheepPolymorph",-1);
            }
            public java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> spawned(){
                java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> out=new java.util.ArrayList<>();
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(!before.contains(m.id()))out.add(m);
                return out;
            }
            public void effects(){
                check(h.HP==1000&&p.HP==1000&&w.curCharges==charge-1&&h.actionSpendCount()==spent+1,"one actual physical wand cast, not extra actions");
                java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> all=spawned();
                check(all.size()==expected,"exact native spawn/replacement count");
                if(summon){
                    check(Actor.findById(enemy.id())==enemy&&enemy.HP==1000&&h.exp==exp0&&p.exp==exp1
                        &&com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==kills,"summon creates threat, no immediate kill/reward");
                    for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:all)
                        check(m.isAlive()&&m.alignment==Char.Alignment.ENEMY&&r.floor.adjacent(c,m.pos)
                            &&Actor.findById(m.id())==m&&Math.abs(m.cooldown()-2f)<0.001f,
                            "native actual enemy from mob rotation, actual original delayed actor");
                }else{
                    check(Actor.findById(enemy.id())==null&&!r.floor.mobs.contains(enemy)&&enemy.HP==0,
                        "native destroy lifecycle, not damage simulation or ordinary loot-generating death");
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob sh=all.get(0);
                    check(sh.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep.class
                        &&sh.pos==c&&sh.alignment==Char.Alignment.NEUTRAL&&sh.cooldown()>=8f&&sh.cooldown()<12f,
                        "native exact replacement sheep, original 10±2 time");
                    check(com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==kills+1&&h.exp==exp0+enemy.EXP&&p.exp==exp1+enemy.EXP,
                        "native kill progression shared once, not doubled global kill");
                    Heap heap=r.floor.heaps.get(c);
                    if(mimic)check(heap!=null&&heap.items.contains(prize)
                        &&heap.items.stream().anyMatch(i->i instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold&&i.quantity()==31),
                        "original physical mimic chest contents survive replacement exactly once");
                    else check(heap==null,"ordinary polymorph does not fabricate or drop kill loot");
                }
                check(r.party.combatStats().run(seat).dealt==0&&r.party.combatStats().run(1-seat).dealt==0,
                    "no synthetic HP damage or PvE damage output for native no-damage curse");
            }
        }
        static Bundle write(CoopGeneratedRun r,int seat,String scenario)throws Exception{
            Fixture f=new Fixture(r,seat,scenario);int handle=handle(r,f.h,f.w);
            act(r,f.h,Kind.ZAP_WAND,handle,f.p.pos,false);
            check(f.w.curCharges==f.charge,"unauthorized peer target rejected");
            int unsafe=f.summon?f.c+1:f.c;
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap trap=
                new com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap();
            Level.set(unsafe,Terrain.TRAP);r.floor.traps.put(unsafe,trap.set(unsafe));
            java.lang.reflect.Method selector=CursedWand.class.getDeclaredMethod("randomCoopEffect",
                com.shatteredpixel.shatteredpixeldungeon.items.Item.class,Hero.class,Ballistica.class);
            selector.setAccessible(true);com.watabou.utils.Random.pushGenerator(f.seed);
            try{Object effect=selector.invoke(null,f.w,f.h,new Ballistica(f.h.pos,f.c,Ballistica.MAGIC_BOLT));
                check(!effect.getClass().getSimpleName().equals(f.summon?"SummonMonsters":"SheepPolymorph")
                    &&trap.active&&f.w.curCharges==f.charge,"unsafe native pressure candidate omitted without firing trap or consuming charge");
            }finally{com.watabou.utils.Random.popGenerator();}
            r.floor.traps.remove(unsafe);Level.set(unsafe,Terrain.EMPTY);
            // A locked arena is ineligible even with otherwise ordinary terrain.
            r.floor.locked=true;
            com.watabou.utils.Random.pushGenerator(f.seed);
            try{Object effect=selector.invoke(null,f.w,f.h,new Ballistica(f.h.pos,f.c,Ballistica.MAGIC_BOLT));
                check(!effect.getClass().getSimpleName().equals(f.summon?"SummonMonsters":"SheepPolymorph"),"locked encounter excludes native spawn/replacement");
            }finally{com.watabou.utils.Random.popGenerator();r.floor.locked=false;}
            com.watabou.utils.Random.pushGenerator(f.seed);
            try{act(r,f.h,Kind.ZAP_WAND,handle,f.c,true);}
            finally{com.watabou.utils.Random.popGenerator();}
            f.effects();
            Bundle proof=new Bundle();proof.put("c",f.c);proof.put("charge",f.w.curCharges);proof.put("enemy",f.enemy.id());
            proof.put("exp0",f.h.exp);proof.put("exp1",f.p.exp);proof.put("kills",com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain);
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> all=f.spawned();
            int[] ids=new int[all.size()],cells=new int[all.size()];float[] times=new float[all.size()];String[] types=new String[all.size()];
            for(int i=0;i<all.size();i++){ids[i]=all.get(i).id();cells[i]=all.get(i).pos;times[i]=all.get(i).cooldown();types[i]=all.get(i).getClass().getName();}
            proof.put("ids",ids);proof.put("cells",cells);proof.put("times",times);proof.put("types",types);
            Bundle root=r.checkpoint();root.put("cursedSummonProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];boolean summon=scenario.startsWith("Summon");
            check(h.belongings.getItem(WandOfFireblast.class).curCharges==proof.getInt("charge")
                &&h.exp==proof.getInt("exp0")&&p.exp==proof.getInt("exp1")&&com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==proof.getInt("kills"),
                "exact same restored charge and shared native progression");
            check((Actor.findById(proof.getInt("enemy"))!=null)==summon,"actual original enemy existence restored");
            int[] ids=proof.getIntArray("ids"),cells=proof.getIntArray("cells");float[] times=proof.getFloatArray("times");String[] types=proof.getStringArray("types");
            for(int i=0;i<ids.length;i++){
                Char m=Actor.findCharById(ids[i]);
                check(m!=null&&m.pos==cells[i]&&m.getClass().getName().equals(types[i])&&Math.abs(m.cooldown()-times[i])<0.001f,
                    "identical actual native spawn identity/cell/deadline in separate JVM");
            }
            if(summon){
                java.util.Set<Integer> acted=new java.util.HashSet<>();
                for(int i=0;i<1000&&acted.size()<ids.length;i++){
                    Actor due=r.driver.due();
                    for(int id:ids)if(due==Actor.findById(id)&&due!=null)acted.add(id);
                    next(r);
                }
                check(acted.size()==ids.length,"all native summoned enemies execute real scheduled turns");
            }else{
                for(int i=0;i<1500&&Actor.findById(ids[0])!=null;i++)next(r);
                check(Actor.findById(ids[0])==null,"restored native replacement expires normally");
                if(scenario.endsWith("Mimic")){
                    Heap heap=r.floor.heaps.get(proof.getInt("c"));
                    check(heap!=null&&heap.items.stream().anyMatch(i->i instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing)
                        &&heap.items.stream().anyMatch(i->i instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold&&i.quantity()==31),
                        "exact physical mimic content persists after JVM and sheep expiration");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-summon-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat,scenario));}
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("cursedSummonProof"));}
                }
            }
            System.out.println("PASS native curse "+scenario+" "+phase+" seat "+seat);
        }
    }

    public static final class CursedConeSmoke{
        public static final String[] STATUS={"Burning","Frost","Poison","Ooze","Paralysis"};
        static Class<? extends Buff> status(int n){
            return n==0?Burning.class:n==1?com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class:
                n==2?com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class:
                n==3?com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class:
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class;
        }
        public static final class Fixture{
            public final CoopGeneratedRun r;public final Hero h,p;
            public final Char enemy,victim;public final Wand w;
            public final int seat,c,charge,element;public final boolean ff;
            public final long seed,spent;
            public Fixture(CoopGeneratedRun r,int seat,String scenario)throws Exception{
                this.r=r;this.seat=seat;ff=scenario.endsWith("FF");element=Integer.parseInt(scenario.substring(0,1));
                c=CursedCastSmoke.fixture(r,seat);h=r.party.heroes()[seat];p=r.party.heroes()[1-seat];
                enemy=Actor.findChar(c);enemy.HP=enemy.HT=1000;h.HP=h.HT=1000;p.HP=p.HT=1000;
                if(ff){
                    enemy.pos=c-3;
                    CoopFirstShopSmoke.moveFixture(r,p,c);victim=p;
                }else{
                    CoopFirstShopSmoke.moveFixture(r,p,c+2);victim=enemy;
                }
                r.party.refreshVision();
                w=collect(h,new WandOfFireblast(),5);w.cursed=w.cursedKnown=true;
                CursedAreaSmoke.align(r,h);w.curCharges=3;w.partialCharge=0;charge=w.curCharges;spent=h.actionSpendCount();
                Ballistica bolt=new Ballistica(h.pos,c,Ballistica.MAGIC_BOLT);
                com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE cone=
                    new com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE(new Ballistica(h.pos,bolt.collisionPos,Ballistica.STOP_SOLID),8,90,Ballistica.STOP_SOLID);
                check(cone.cells.contains(p.pos)&&cone.cells.contains(c)&&(!ff||!cone.cells.contains(enemy.pos)),
                        "native cone geometry includes peer as area or actual consented target");
                java.lang.reflect.Method m=CursedWand.class.getDeclaredMethod("randomCoopEffect",com.shatteredpixel.shatteredpixeldungeon.items.Item.class,Hero.class,Ballistica.class);
                m.setAccessible(true);
                long selected=0;
                for(long i=0;i<50000;i++){
                    long roll=i*918151L+731;
                    com.watabou.utils.Random.pushGenerator(roll);
                    try{
                        Object e=m.invoke(null,w,h,bolt);
                        if(!"ConeOfColors".equals(e.getClass().getSimpleName()))continue;
                        com.watabou.utils.Random.NormalIntRange(5+Dungeon.scalingDepth(),10+Dungeon.scalingDepth()*2);
                        if(com.watabou.utils.Random.Int(5)==element){selected=roll;break;}
                    }finally{com.watabou.utils.Random.popGenerator();}
                }
                check(selected!=0,"actual native cone and element RNG seed found");seed=selected;
            }
            public void immediate(){
                check(w.curCharges==charge-1&&h.actionSpendCount()==spent+1&&h.HP==1000,
                        "one actual physical cursed cone action; caster excluded");
                int loss=1000-victim.HP,min=5+Dungeon.scalingDepth(),max=10+Dungeon.scalingDepth()*2;
                check(loss>=min&&loss<=max&&victim.buff(status(element))!=null,"one native elemental hit and chosen status "+STATUS[element]);
                for(int i=0;i<STATUS.length;i++)if(i!=element)check(victim.buff(status(i))==null,"not another elemental status");
                Char spared=ff?enemy:p;check(spared.HP==1000,"no out-of-cone or protected friendly hit");
                for(int i=0;i<STATUS.length;i++)check(spared.buff(status(i))==null,"no out-of-cone or protected friendly status");
                if(element==0)check(victim.buff(Burning.class).responsibleChar(victim)==h,"actual burning owner");
                if(element==2)check(victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class).responsibleChar(victim)==h,"actual poison owner");
                if(element==3)check(victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class).provenOwner()==h,"actual ooze owner");
                check(r.party.combatStats().run(seat).dealt==(ff?0:loss)&&r.party.combatStats().run(1-seat).dealt==0,"actual caster-only PvE output; PvP excluded");
                for(int i=0;i<2;i++){
                    CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
                    int[] trace=frame.event.castTrace();
                    check(trace.length>2,"native cone ray geometry, not a single target-only visual");
                    for(int cell:trace)check(frame.renderFov()[cell],"native cone trace never exposes hidden cell");
                }
            }
        }
        static Bundle write(CoopGeneratedRun r,int seat,String scenario)throws Exception{
            Fixture f=new Fixture(r,seat,scenario);
            int id=handle(r,f.h,f.w);act(r,f.h,Kind.ZAP_WAND,id,f.p.pos,false);
            check(f.w.curCharges==f.charge,"unauthorized peer action cannot consume charge");
            if(f.ff)allowFriendlyFire(r);
            if(f.ff&&f.element==1){
                // Every native cone victim may roll Frost; no unsafe
                // candidate when a freezable potion sits in its backpack.
                com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=
                        new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
                check(potion.collect(f.p.belongings.backpack)&&f.p.belongings.backpack.items.contains(potion),"physical potion fixture");
                java.lang.reflect.Method select=CursedWand.class.getDeclaredMethod("randomCoopEffect",
                        com.shatteredpixel.shatteredpixeldungeon.items.Item.class,Hero.class,Ballistica.class);
                select.setAccessible(true);com.watabou.utils.Random.pushGenerator(f.seed);
                try{Object e=select.invoke(null,f.w,f.h,new Ballistica(f.h.pos,f.c,Ballistica.MAGIC_BOLT));
                    check(!"ConeOfColors".equals(e.getClass().getSimpleName())&&f.w.curCharges==f.charge
                        &&f.p.belongings.backpack.items.contains(potion),"unsafe candidate omitted before any inventory/charge mutation");
                }finally{com.watabou.utils.Random.popGenerator();}
                potion.detach(f.p.belongings.backpack);
            }
            com.watabou.utils.Random.pushGenerator(f.seed);
            try{act(r,f.h,Kind.ZAP_WAND,id,f.c,true);}
            finally{com.watabou.utils.Random.popGenerator();}
            f.immediate();
            Bundle proof=new Bundle();proof.put("charge",f.w.curCharges);proof.put("victim",f.victim.id());proof.put("hp",f.victim.HP);
            proof.put("statusTime",f.victim.buff(status(f.element)).cooldown());proof.put("enemy",f.enemy.id());
            Bundle root=r.checkpoint();root.put("cursedConeProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int element=Integer.parseInt(scenario.substring(0,1));
            Char victim=Actor.findCharById(proof.getInt("victim")),enemy=Actor.findCharById(proof.getInt("enemy"));
            boolean ff=scenario.endsWith("FF");
            check(r.party.friendlyFire()==ff&&victim!=null&&victim.HP==proof.getInt("hp")
                &&victim.buff(status(element))!=null&&Math.abs(victim.buff(status(element)).cooldown()-proof.getFloat("statusTime"))<0.001f
                &&h.belongings.getItem(WandOfFireblast.class).curCharges==proof.getInt("charge")
                &&(ff?enemy:p).HP==1000,"exact native immediate curse, virtual status deadline and one physical charge after JVM restore");
            if(element==0||element==2||element==3){
                if(element==0)check(victim.buff(Burning.class).responsibleChar(victim)==h,"restored burning owner");
                if(element==2)check(victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class).responsibleChar(victim)==h,"restored poison owner");
                if(element==3)check(victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class).provenOwner()==h,"restored ooze owner");
                for(int i=0;i<500&&victim.HP==proof.getInt("hp");i++)next(r);
                check(victim.HP<proof.getInt("hp")&&(ff?enemy:p).HP==1000&&r.party.combatStats().run(seat).dealt==(ff?0:1000-victim.HP),
                    "actual restored delayed elemental damage and exact owner accounting");
            }else{
                for(int i=0;i<1000&&victim.buff(status(element))!=null;i++)next(r);
                check(victim.buff(status(element))==null,"restored native freeze/stun expires without fabricated turns");
            }
            check(Dungeon.hero==r.party.heroes()[0],"global hero unchanged");
        }
        static void multiple(CoopGeneratedRun r,int seat)throws Exception{
            Fixture f=new Fixture(r,seat,"0");
            int cell=f.c+r.floor.width()+1;
            Char witness=rat(r,cell,1000,1000);
            com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE cone=
                new com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE(new Ballistica(f.h.pos,f.c,Ballistica.STOP_SOLID),8,90,Ballistica.STOP_SOLID);
            check(cone.cells.contains(cell),"off-axis victim is within actual native cone");
            long roll=CursedCastSmoke.seed(f.w,f.h,f.c,"ConeOfColors",-1);
            com.watabou.utils.Random.pushGenerator(roll);
            try{act(r,f.h,Kind.ZAP_WAND,handle(r,f.h,f.w),f.c,true);}
            finally{com.watabou.utils.Random.popGenerator();}
            int loss=2000-f.enemy.HP-witness.HP;
            for(Char victim:new Char[]{f.enemy,witness}){
                check(1000-victim.HP>=5+Dungeon.scalingDepth()&&1000-victim.HP<=10+2*Dungeon.scalingDepth(),
                    "both independent real victims in full cone receive native damage");
                int n=0;
                for(int i=0;i<STATUS.length;i++)if(victim.buff(status(i))!=null)n++;
                check(n==1,"one original random element for each actual victim");
            }
            check(f.p.HP==1000&&f.h.HP==1000&&f.w.curCharges==2&&f.h.actionSpendCount()==f.spent+1
                    &&r.party.combatStats().run(seat).dealt==loss&&r.party.combatStats().run(1-seat).dealt==0,
                    "actual multi-target hit, no default friendly damage, one physical charge and one native action");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-cone-"),"0.3.2fix1",1006);
            if("Multi".equals(scenario)){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){multiple(r,seat);}
                System.out.println("PASS native multi-target cursed cone seat "+seat);
                return;
            }
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat,scenario));}
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("cursedConeProof"));}
                }
            }
            System.out.println("PASS native cursed cone "+scenario+" "+phase+" seat "+seat);
        }
    }

    public static final class CursedGrowthSmoke{
        public static final class Fixture{
            public final CoopGeneratedRun r;
            public final Hero h,p;
            public final Char enemy;
            public final Wand w;
            public final int c,grass,seat,charge;
            public final boolean flock,ff;
            public final long seed,spent;
            public Fixture(CoopGeneratedRun r,int seat,String scenario)throws Exception{
                this.r=r;this.seat=seat;flock=scenario.equals("SummonSheep");ff=scenario.endsWith("FF");
                c=CursedCastSmoke.fixture(r,seat);h=r.party.heroes()[seat];p=r.party.heroes()[1-seat];
                enemy=Actor.findChar(c);enemy.HP=enemy.HT=1000;grass=c+1;
                h.HP=h.HT=1000;p.HP=p.HT=1000;
                if(flock){
                    com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap trap=
                            new com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap();
                    check(com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap.coopCastAllowed(c),"ordinary audited flock geometry");
                    Level.set(grass,Terrain.TRAP);
                    r.floor.traps.put(grass,trap.set(grass));
                    check(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap.coopCastAllowed(c)
                        &&r.floor.traps.get(grass)==trap,"unsafe pressure flock omitted without triggering or disarming");
                    r.floor.traps.remove(grass);
                    Level.set(grass,Terrain.EMPTY);
                }
                w=collect(h,new WandOfFireblast(),5);w.cursed=w.cursedKnown=true;
                CursedAreaSmoke.align(r,h);
                w.curCharges=3;w.partialCharge=0;charge=w.curCharges;spent=h.actionSpendCount();
                seed=CursedCastSmoke.seed(w,h,c,flock?"SummonSheep":"SpawnRegrowth",-1);
            }
            public void immediate(){
                check(w.curCharges==charge-1&&h.actionSpendCount()==spent+1&&h.HP==1000&&p.HP==1000&&enemy.HP==1000,
                        "exact one cursed physical cast; no damage or extra turns");
                if(flock){
                    java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> sheep=sheep(r);
                    check(sheep.size()==22,"full original radius-two native flock excluding three actors");
                    for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep sh:sheep){
                        check(sh.isAlive()&&sh.alignment==Char.Alignment.NEUTRAL&&Actor.findById(sh.id())==sh
                            &&r.floor.distance(c,sh.pos)<=2&&sh.cooldown()>=4f&&sh.cooldown()<8f,"original neutral sheep cell and native lifetime");
                    }
                    check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.HazardAssistTracker.class)!=null,
                        "original flock hazard assist applied once");
                }else{
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth b=growth(r);
                    check(b!=null&&b.cur[c]==30&&b.volume==30&&b.provenOwnerAt(c)==h,"exact native seeded regrowth, actual caster");
                    check(!rooted(h)&&!rooted(p)&&!rooted(enemy)&&r.floor.map[grass]==Terrain.EMPTY,
                        "native cast only seeds, no premature growth or roots");
                }
            }
        }
        public static java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> sheep(CoopGeneratedRun r){
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> out=new java.util.ArrayList<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep.class)out.add((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep)m);
            return out;
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth growth(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class);
        }
        static boolean rooted(Char ch){return ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null;}
        static Bundle write(CoopGeneratedRun r,int seat,String scenario)throws Exception{
            Fixture f=new Fixture(r,seat,scenario);
            int id=handle(r,f.h,f.w);
            act(r,f.h,Kind.ZAP_WAND,id,f.p.pos,false);
            check(f.w.curCharges==f.charge,"nonconsented direct peer cast rejected");
            if(f.ff)allowFriendlyFire(r);
            com.watabou.utils.Random.pushGenerator(f.seed);
            try{act(r,f.h,Kind.ZAP_WAND,id,f.c,true);}
            finally{com.watabou.utils.Random.popGenerator();}
            f.immediate();
            Bundle proof=new Bundle();proof.put("c",f.c);proof.put("grass",f.grass);proof.put("charge",f.w.curCharges);proof.put("enemy",f.enemy.id());
            if(f.flock){
                java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep> all=sheep(r);
                int[] ids=new int[all.size()],cells=new int[all.size()];float[] times=new float[all.size()];
                for(int i=0;i<all.size();i++){ids[i]=all.get(i).id();cells[i]=all.get(i).pos;times[i]=all.get(i).cooldown();}
                proof.put("ids",ids);proof.put("cells",cells);proof.put("times",times);
            }else{
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth b=growth(r);
                proof.put("id",b.id());proof.put("cells",b.cur);proof.put("time",b.cooldown());
            }
            Bundle root=r.checkpoint();root.put("cursedGrowthProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof)throws Exception{
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char e=Actor.findCharById(proof.getInt("enemy"));
            check(h.belongings.getItem(WandOfFireblast.class).curCharges==proof.getInt("charge")
                    &&h.HP==1000&&p.HP==1000&&e.HP==1000,"physical and character state restored");
            if("SummonSheep".equals(scenario)){
                int[] ids=proof.getIntArray("ids"),cells=proof.getIntArray("cells");float[] times=proof.getFloatArray("times");
                check(sheep(r).size()==ids.length&&ids.length==22,"complete native flock after JVM restore");
                for(int i=0;i<ids.length;i++){
                    Char sh=Actor.findCharById(ids[i]);
                    check(sh!=null&&sh.pos==cells[i]&&Math.abs(sh.cooldown()-times[i])<0.001f,"identical restored native actor timing and cell");
                }
                for(int i=0;i<1500&&!sheep(r).isEmpty();i++)next(r);
                check(sheep(r).isEmpty(),"native actors all independently expire in restored scheduler");
                for(int id:ids)check(Actor.findById(id)==null,"expired native sheep actor removed");
            }else{
                boolean ff=scenario.endsWith("FF");int c=proof.getInt("c"),grass=proof.getInt("grass");
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth b=growth(r);
                check(b!=null&&b.id()==proof.getInt("id")&&b.volume==30&&Math.abs(b.cooldown()-proof.getFloat("time"))<0.001f
                    &&java.util.Arrays.equals(b.cur,proof.getIntArray("cells"))&&b.provenOwnerAt(c)==h&&r.party.friendlyFire()==ff,
                        "identical seed and native virtual deadline; exact caster preserved in new JVM");
                for(int i=0;i<1000&&b.cur[c]==30;i++)next(r);
                check(b.cur[c]<30&&b.cur[h.pos]>1&&b.cur[p.pos]>1&&b.provenOwnerAt(p.pos)==h
                    &&rooted(h)&&rooted(e)&&rooted(p)==ff&&r.floor.map[grass]==Terrain.GRASS,
                    "new diffusion cells grow native grass and root true caster/hostile; default teammate protected");
                // Mixing explicitly sourced environmental growth with the
                // native cast must never falsely claim one known owner.
                Blob.seed(c,30,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class);
                check(b.provenOwnerAt(c)==null,"environmental mixture drops proof at the mixed cell");
            }
            check(Dungeon.hero==r.party.heroes()[0],"global hero never switched");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-growth-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat,scenario));}
                }else{
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("cursedGrowthProof"));}
                }
            }
            System.out.println("PASS native curse "+scenario+" "+phase+" seat "+seat);
        }
    }

    public static final class CursedExplosionSmoke{
        public static final class Fixture{
            public final CoopGeneratedRun r;
            public final Hero h,p;
            public final Char enemy,witness,outside;
            public final Wand w;
            public final int seat,c,grass,gold,chest,retained,charge;
            public final boolean ff,armored;
            public final long seed,spent,out,other;
            public Fixture(CoopGeneratedRun r,int seat,String scenario)throws Exception{
                this.r=r;this.seat=seat;ff=scenario.endsWith("FF");armored="ArmorFF".equals(scenario);
                c=CursedCastSmoke.fixture(r,seat);h=r.party.heroes()[seat];p=r.party.heroes()[1-seat];
                int width=r.floor.width();
                enemy=Actor.findChar(c);enemy.HP=enemy.HT=1000;
                grass=c+width;witness=rat(r,grass,1000,1000);
                outside=rat(r,c+2,1000,1000);
                h.HP=h.HT=1000;p.HP=p.HT=1000;
                if(armored){
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor plate=
                            new com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor();
                    plate.level(30);plate.identify(false);p.STR=100;
                    check(plate.collect(p.belongings.backpack),"strong native armor fixture");
                    CursedAreaSmoke.align(r,p);CoopEquipmentSmoke.equip(r,p,plate,CoopEquipment.ARMOR);
                    check(p.belongings.armor()==plate&&plate.DRMin()>12+3*Dungeon.scalingDepth(),"real native armor min DR exceeds blast maximum");
                    // Equip recomputes HT from the hero's real level. Reset
                    // the diagnostic HP fixture after the real equip action.
                    h.HP=h.HT=1000;p.HP=p.HT=1000;
                }
                gold=c+1;chest=c+width+1;retained=c-width+1;
                Level.set(grass,Terrain.GRASS);
                // These three volatile open heaps are rejected before any
                // geometry/item/HP changes, rather than silently deleted.
                for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:new com.shatteredpixel.shatteredpixeldungeon.items.Item[]{
                        new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),
                        new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb(),
                        new com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot()}){
                    Heap unsafe=r.floor.drop(item,gold);
                    check(!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopBlastAllowed(c)
                            &&unsafe.items.contains(item)&&r.floor.map[grass]==Terrain.GRASS
                            &&h.HP==1000&&p.HP==1000,"volatile heap blast rejected without mutation");
                    unsafe.destroy();
                }
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold().quantity(13),gold);
                Heap container=r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),chest);
                container.type=Heap.Type.CHEST;
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food(),retained);
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger(),retained);
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb normal=new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();
                check(normal.coopExplosionTypeAllowed()&&normal.quantity(3)==normal&&normal.coopExplosionTypeAllowed()
                        &&!new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.DoubleBomb().coopExplosionTypeAllowed()
                        &&!new com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb().coopExplosionTypeAllowed()
                        &&com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopBlastAllowed(c),"only audited native blast types and geometry");
                check(!normal.explodeForCoop(h,c)&&h.HP==1000&&r.floor.heaps.get(gold)!=null,"no off-turn/multi-unit blast");
                w=collect(h,new WandOfFireblast(),5);w.cursed=w.cursedKnown=true;
                CursedAreaSmoke.align(r,h);w.curCharges=3;w.partialCharge=0;charge=w.curCharges;
                spent=h.actionSpendCount();out=r.party.combatStats().run(seat).dealt;other=r.party.combatStats().run(1-seat).dealt;
                seed=CursedCastSmoke.seed(w,h,c,"Explosion",-1);
                // The exact same native selection cannot admit Explosion if
                // an open volatile heap has appeared before the actual cast.
                Heap unsafe=r.floor.heaps.get(gold);
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb volatileBomb=new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();
                unsafe.items.add(volatileBomb);
                java.lang.reflect.Method selector=CursedWand.class.getDeclaredMethod("randomCoopEffect",
                    com.shatteredpixel.shatteredpixeldungeon.items.Item.class,Hero.class,Ballistica.class);
                selector.setAccessible(true);
                com.watabou.utils.Random.pushGenerator(seed);
                try{
                    check(!"Explosion".equals(selector.invoke(null,w,h,new Ballistica(h.pos,c,Ballistica.MAGIC_BOLT)).getClass().getSimpleName()),
                            "unsafe blast cannot be selected in native cursed table");
                }finally{
                    com.watabou.utils.Random.popGenerator();unsafe.items.remove(volatileBomb);
                }
            }
            public void effects(){
                int max=12+3*Dungeon.scalingDepth(),min=4+Dungeon.scalingDepth();
                check(h.HP<1000&&h.HP>=1000-max&&enemy.HP<=1000-min+1&&enemy.HP>=1000-max
                        &&witness.HP<=1000-min+1&&witness.HP>=1000-max&&outside.HP==1000,
                        "native range-one self/hostile physical blast and DR range");
                check((p.HP<1000)==(ff&&!armored)&&p.HP>=1000-max,"mutual FF, with native DR reducing the physical hit to zero");
                check(r.party.combatStats().run(seat).dealt-out==2000-enemy.HP-witness.HP
                        &&r.party.combatStats().run(1-seat).dealt==other,"exact owner output and not self/peer damage");
                check(r.floor.map[grass]==Terrain.EMBERS&&r.floor.heaps.get(gold)==null
                        &&r.floor.heaps.get(chest).type==Heap.Type.HEAP
                        &&r.floor.heaps.get(chest).peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing,
                        "native grass burn, ordinary gold destroyed and unopened potion chest safely opened");
                Heap saved=r.floor.heaps.get(retained);
                check(saved!=null&&saved.items.size()==1&&saved.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger,
                        "native ordinary food destroyed but equipment preserved");
            }
            public void immediate(){
                check(w.curCharges==charge-1&&h.actionSpendCount()==spent+1,"one real cursed charge and native hero action");
                effects();
            }
        }
        static Bundle write(CoopGeneratedRun r,int seat,String scenario)throws Exception{
            Fixture f=new Fixture(r,seat,scenario);
            int id=handle(r,f.h,f.w);
            act(r,f.h,Kind.ZAP_WAND,id,f.p.pos,false);
            check(f.w.curCharges==f.charge,"default direct peer cannot spend charge");
            if(f.ff)allowFriendlyFire(r);
            com.watabou.utils.Random.pushGenerator(f.seed);
            try{act(r,f.h,Kind.ZAP_WAND,id,f.c,true);}
            finally{com.watabou.utils.Random.popGenerator();}
            f.immediate();
            Bundle proof=new Bundle();
            proof.put("center",f.c);proof.put("charge",f.w.curCharges);proof.put("ownerHP",f.h.HP);proof.put("peerHP",f.p.HP);
            proof.put("enemy",f.enemy.id());proof.put("enemyHP",f.enemy.HP);proof.put("witness",f.witness.id());proof.put("witnessHP",f.witness.HP);
            proof.put("outside",f.outside.id());proof.put("out",r.party.combatStats().run(seat).dealt);proof.put("other",f.other);
            Bundle root=r.checkpoint();root.put("cursedExplosionProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char enemy=(Char)Actor.findById(proof.getInt("enemy")),witness=(Char)Actor.findById(proof.getInt("witness")),outside=(Char)Actor.findById(proof.getInt("outside"));
            int c=proof.getInt("center"),width=r.floor.width();
            check(r.party.friendlyFire()==scenario.endsWith("FF")&&h.belongings.getItem(WandOfFireblast.class).curCharges==proof.getInt("charge")
                    &&h.HP==proof.getInt("ownerHP")&&p.HP==proof.getInt("peerHP")&&enemy.HP==proof.getInt("enemyHP")
                    &&witness.HP==proof.getInt("witnessHP")&&outside.HP==1000
                    &&r.party.combatStats().run(seat).dealt==proof.getLong("out")&&r.party.combatStats().run(1-seat).dealt==proof.getLong("other"),
                    "exact HP, physical charge, actual owner-only output and friendly consent after separate JVM");
            check(r.floor.map[c+width]==Terrain.EMBERS&&r.floor.heaps.get(c+1)==null&&r.floor.heaps.get(c+width+1).type==Heap.Type.HEAP
                    &&r.floor.heaps.get(c+width+1).peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing
                    &&r.floor.heaps.get(c-width+1).items.size()==1
                    &&r.floor.heaps.get(c-width+1).peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger,
                    "native map and actual surviving heap records restored without another blast");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-explosion-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat,scenario));}
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("cursedExplosionProof"));}
                }
            }
            System.out.println("PASS native cursed Explosion "+scenario+" "+phase+" seat "+seat);
        }
    }

    public static final class BombFuseSmoke{
        public static final class Fixture{
            public final CoopGeneratedRun r;
            public final Hero h,p;
            public final Char enemy,witness;
            public final com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb stack,foreign;
            public final int seat,c,target,grass,gold;
            public final String scenario;
            public final long spent,out,other;
            public Fixture(CoopGeneratedRun r,int seat,String scenario){
                this.r=r;this.seat=seat;this.scenario=scenario;
                c=CursedCastSmoke.fixture(r,seat);h=r.party.heroes()[seat];p=r.party.heroes()[1-seat];
                enemy=Actor.findChar(c);enemy.HP=enemy.HT=1000;
                int width=r.floor.width();grass=c+width;gold=c+1;
                witness=rat(r,grass,1000,1000);
                h.HP=h.HT=1000;p.HP=p.HT=1000;
                target="Defuse".equals(scenario)?p.pos:c;
                Level.set(grass,Terrain.GRASS);
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold().quantity(13),gold);
                stack=new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();stack.quantity(2);
                foreign=new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();
                check(stack.collect(h.belongings.backpack)&&foreign.collect(p.belongings.backpack)
                        &&stack.coopThrowAllowed(h)&&foreign.coopThrowAllowed(p),"actual two private bomb stacks");
                if("LateUnsafe".equals(scenario)){
                    com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
                    potion.identify(false);check(potion.collect(p.belongings.backpack),"late volatile drop fixture");
                }
                CursedAreaSmoke.align(r,h);
                spent=h.actionSpendCount();out=r.party.combatStats().run(seat).dealt;other=r.party.combatStats().run(1-seat).dealt;
            }
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb lit(){
                return BombFuseSmoke.lit(r,target);
            }
            public void immediate(){
                com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=lit();
                check(bomb!=null&&bomb!=stack&&bomb.quantity()==1&&stack.quantity()==1
                        &&h.actionSpendCount()==spent+1&&bomb.fuse instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse
                        &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse)bomb.fuse).ownerId()==h.id()
                        &&Actor.findById(bomb.fuse.id())==bomb.fuse&&Math.abs(bomb.fuse.cooldown()-2f)<.0001f,
                        "one detached physical bomb exactly two virtual units on native actor; one throw time");
                check(h.HP==1000&&p.HP==1000&&enemy.HP==1000&&witness.HP==1000
                        &&r.floor.map[grass]==Terrain.GRASS&&r.floor.heaps.get(gold)!=null,"no immediate or premature explosion");
                check(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(r.floor)
                        &&r.party.hasThreat()&&hasHazard(r.driver.journal().snapshot(seat),target,1024)
                        &&hasHazard(r.driver.journal().snapshot(1-seat),target,1024),"native pending hazard prevents skipping floor and visible to both seats");
            }
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb lit(CoopGeneratedRun r,int target){
            Heap heap=r.floor.heaps.get(target);
            if(heap!=null)for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:heap.items)
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
                        &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).fuse!=null)
                    return (com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item;
            return null;
        }
        static Bundle write(CoopGeneratedRun r,int seat,String scenario){
            Fixture f=new Fixture(r,seat,scenario);
            int id=handle(r,f.h,f.stack),peer=handle(r,f.p,f.foreign);
            act(r,f.h,Kind.THROW_BOMB,peer,f.target,false);
            check(f.stack.quantity()==2&&f.foreign.quantity()==1,"foreign handle no consumption");
            // The initial unsafe heap must reject the real native throw.
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing unsafe=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            Heap heap=r.floor.drop(unsafe,f.gold);
            act(r,f.h,Kind.THROW_BOMB,id,f.target,false);
            check(f.stack.quantity()==2&&heap.items.contains(unsafe)&&f.lit()==null,"unsafe initial aim rejects without mutation");
            heap.remove(unsafe);
            if("ExplosionFF".equals(scenario))allowFriendlyFire(r);
            act(r,f.h,Kind.THROW_BOMB,id,f.target,true);f.immediate();
            if("DownedOwner".equals(scenario)){
                // A low-HP burning fixture, but the actual scheduled native
                // damage event downs the thrower and cancels their recovery
                // before this saved boundary. No direct state/life mutation.
                f.h.HP=1;Buff.affect(f.h,Burning.class).reignite(f.h);
                for(int i=0;i<100&&r.party.life(seat)==CoopParty.Life.ACTIVE;i++)next(r);
                check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.driver.recovery(seat)==null&&f.lit()!=null,
                        "actual scheduled burn downed thrower before bomb fuse");
            }
            Bundle proof=new Bundle();proof.put("center",f.c);proof.put("target",f.target);
            proof.put("fuse",f.lit().fuse.id());proof.put("debt",f.lit().fuse.cooldown());
            proof.put("time",Actor.absoluteTime());proof.put("enemy",f.enemy.id());proof.put("witness",f.witness.id());
            proof.put("out",f.out);proof.put("other",f.other);
            Bundle root=r.checkpoint();root.put("bombFuseProof",proof);return root;
        }
        static void read(CoopGeneratedRun r,int seat,String scenario,Bundle proof){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=proof.getInt("center"),target=proof.getInt("target"),width=r.floor.width();
            Char enemy=(Char)Actor.findById(proof.getInt("enemy")),witness=(Char)Actor.findById(proof.getInt("witness"));
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=lit(r,target);
            check(bomb!=null&&bomb.fuse.id()==proof.getInt("fuse")&&Actor.findById(bomb.fuse.id())==bomb.fuse
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse)bomb.fuse).ownerId()==h.id()
                    &&Math.abs(bomb.fuse.cooldown()-proof.getFloat("debt"))<.0001f
                    &&Math.abs(Actor.absoluteTime()-proof.getFloat("time"))<.0001f
                    &&count(h,com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class)==1
                    &&count(p,com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class)==1,
                    "native lit unit, original actor ID/owner/deadline and exact private physical inventory restored");
            int fuseId=bomb.fuse.id();float deadline=Actor.absoluteTime()+bomb.fuse.cooldown();
            boolean defuse="Defuse".equals(scenario),late="LateUnsafe".equals(scenario),down="DownedOwner".equals(scenario);
            if(defuse){
                r.driver.journal().snapshot(1-seat);
                int item=r.party.itemAccess().groundHandle(bomb,p.pos);
                act(r,p,Kind.PICKUP_ITEM,item,0,true);
                check(bomb.fuse==null&&Actor.findById(fuseId)==null&&r.floor.heaps.get(target)==null
                        &&count(p,com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class)==2,
                        "real teammate pickup stops exact native fuse and transfers one bomb");
            }else if(late){
                com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=p.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class);
                check(potion!=null,"native late drop item restored");
                act(r,p,Kind.DROP_ITEM,handle(r,p,potion),1,true);
                check(lit(r,target)==bomb,"actual other player adds unsafe heap but does not prematurely trigger fuse");
            }
            for(int i=0;i<1000&&(Actor.findById(fuseId)!=null||Actor.absoluteTime()<deadline);i++){
                if(Actor.absoluteTime()<deadline-.0001f)check(enemy.HP==1000&&witness.HP==1000,"no blast before native deadline");
                next(r);
            }
            check(Actor.absoluteTime()+.0001f>=deadline&&Actor.findById(fuseId)==null
                    &&!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(r.floor),"only scheduled native time resolves/removes fuse");
            if(defuse||late){
                check(enemy.HP==1000&&witness.HP==1000&&h.HP==1000&&p.HP==1000
                        &&r.floor.map[c+width]==Terrain.GRASS&&r.floor.heaps.get(c+1)!=null,"no explosion after actual pickup or late unsafe defuse");
                if(late)check(r.floor.heaps.get(target).items.contains(bomb)&&bomb.fuse==null&&r.floor.heaps.get(p.pos)!=null,
                        "late unsafe defuse preserves the actual bomb and volatile drop");
            }else{
                check(r.floor.heaps.get(target)==null&&r.floor.heaps.get(c+1)==null&&r.floor.map[c+width]==Terrain.EMBERS
                        &&enemy.HP<1000&&witness.HP<1000&&(p.HP<1000)=="ExplosionFF".equals(scenario)
                        &&(down?h.HP==0&&r.party.life(seat)==CoopParty.Life.DOWNED:h.HP<1000),"actual timed native blast and current FF");
                check(r.party.combatStats().run(seat).dealt-proof.getLong("out")==2000-enemy.HP-witness.HP
                        &&r.party.combatStats().run(1-seat).dealt==proof.getLong("other"),"actual thrower credited even if downed");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-fuse-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                if("write".equals(phase)){
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){store.write(write(r,seat,scenario));}
                }else{
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,scenario,root.getBundle("bombFuseProof"));}
                }
            }
            System.out.println("PASS native physical bomb "+scenario+" "+phase+" seat "+seat);
        }
    }

}
