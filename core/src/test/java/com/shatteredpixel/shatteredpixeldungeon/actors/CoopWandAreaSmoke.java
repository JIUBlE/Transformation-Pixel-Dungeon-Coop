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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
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
}
