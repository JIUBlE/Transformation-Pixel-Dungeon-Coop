package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;

public final class CoopWondrousGlyphSmoke {
    static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    static float clock(Char ch){return Actor.absoluteTime()+Math.max(0,ch.cooldown());}
    static void sameTime(Char c,float expected){check(Math.abs(clock(c)-expected)<.003f,"unchanged absolute deadline");}
    public static long seed(String glyph,boolean random){
        if(!random)return 123456789L;
        for(long seed=123456789L;seed<123457789L;seed++)
            for(Class<?> c:Armor.Glyph.qualityPool(true,seed,3))if(c.getSimpleName().equals(glyph))return seed;
        throw new AssertionError("actual native partition did not contain "+glyph);
    }
    public static int fixture(CoopGeneratedRun r,int seat,String glyph,boolean random)throws Exception{
        int target=CoopDuelistSmoke.ElementalWondrousAreaSmoke.fixture(r,seat,"Bubbles");
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        Armor ar=h.belongings.armor();ar.inscribe(null);ar.cursed=ar.cursedKnown=false;
        Weapon w=(Weapon)h.belongings.weapon();w.cursed=w.cursedKnown=false;
        check(r.party.ownerOf(ar)==h&&r.party.ownerOf(w)==h&&ar.isUpgradable(),"real equipped owner armor and caster weapon");
        h.randomMode=random;peer.randomMode=!random;
        choose(h,Actor.findChar(target),glyph);
        return target-1;
    }
    static long choose(Hero h,Char target,String glyph)throws Exception{
        Method select=CursedWand.class.getDeclaredMethod("randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
        select.setAccessible(true);float power=1f+.3f*h.pointsInTalent(Talent.STRIKING_FORCE);
        check(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h)==0f,"peer Resin never changes owner polarity");
        for(int i=0;i<65536;i++){
            long rng=(314159265L*(i+1))&((1L<<48)-1);Random.restoreCoopBase(rng);
            Random.Float();if(Random.Float()>=power/2f)continue;
            Object effect=select.invoke(null,null,h,new Ballistica(h.pos,target.pos,Ballistica.STOP_TARGET),false,h.randomMode);
            if(!effect.getClass().getSimpleName().equals("CurseEquipment"))continue;
            if(Armor.Glyph.randomClass(h.randomMode,Dungeon.seed,null,3).getSimpleName().equals(glyph)){
                Random.restoreCoopBase(rng);return rng;
            }
        }
        throw new AssertionError("exact original equipment curse roll unavailable "+glyph);
    }
    public static void verify(CoopGeneratedRun r,int seat,String glyph){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Armor a=h.belongings.armor();
        check(a.glyph!=null&&a.glyph.getClass().getSimpleName().equals(glyph)&&a.cursed&&a.cursedKnown
                &&r.party.ownerOf(a)==h&&!h.belongings.weapon().cursed,"actual exact personal cursed armor");
        int handle=r.party.itemAccess().inventoryHandle(a,h,seat);boolean has=false;
        for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(seat).inventory)if(row.handle==handle){
            check(row.cursed&&row.curseKnown&&!row.unequipAllowed,"private known and bound physical armor");has=true;
        }
        check(has&&p.belongings.armor()!=a&&!p.belongings.armor().cursed,"peer not affected by caster curse");
    }
    public static void cast(CoopGeneratedRun r,int seat,int target,String glyph){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];long rng=Random.coopBaseState(),old=h.actionSpendCount(),ps=p.actionSpendCount();
        float due=clock(h),other=clock(p),delay=h.attackDelay();
        check(ElementalStrike.canAimForCoop(h,target)&&Random.coopBaseState()==rng,"pure native exact selected glyph preview");
        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,true);
        sameTime(h,due+delay);sameTime(p,other);
        check(h.actionSpendCount()==old+1&&p.actionSpendCount()==ps,"exact one Crown attack; no other seat debit");
        verify(r,seat,glyph);
    }
    static Bundle affection(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Armor armor=h.belongings.armor();
        Char attacker=null;for(Char ch:Actor.chars())if(ch instanceof Rat){attacker=ch;break;}
        check(attacker!=null,"actual Rat source");
        for(long i=1;i<65536;i++){
            long rng=i*314159265L&((1L<<48)-1);Random.restoreCoopBase(rng);
            if(Random.Float()<.1f){Random.restoreCoopBase(rng);break;}
        }
        armor.proc(attacker,h,5);
        Charm c=attacker.buff(Charm.class);
        check(c!=null&&c.object==h.id()&&p.buff(Charm.class)==null,"effect bound to actual wearer not seat0");
        armor.proc(p,h,5);check(p.buff(Charm.class)==null,"unconsented peer not charmed");
        Bundle proof=new Bundle();proof.put("source",attacker.id());proof.put("owner",h.id());return proof;
    }
    static Mob place(CoopGeneratedRun r,Mob m,int pos){
        m.pos=pos;m.state=m.PASSIVE;r.floor.mobs.add(m);Actor.add(m);return m;
    }
    static int fresh(CoopGeneratedRun r,Hero h){
        for(int c=0;c<r.floor.length();c++){
            if(r.floor.insideMap(c)&&!r.floor.adjacent(c,h.pos)&&r.floor.passable[c]&&Actor.findChar(c)==null
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null)return c;
        }throw new AssertionError("fixture free cell");
    }
    static Mob attacker(CoopGeneratedRun r,int seat,String kind)throws Exception{
        Hero h=r.party.heroes()[seat];
        if(kind.equals("mirror")||kind.equals("copy")){
            for(Mob m:r.floor.mobs)if(m instanceof Rat&&m.isAlive())return m;
        }
        if(kind.equals("transmog")){
            // Build the real wrapper with the native setup of an already
            // registered original, then remove the dormant physical actor
            // as native Ratmogrify does; no fabricated class/serialized state.
            Gnoll original=(Gnoll)place(r,new Gnoll(),fresh(r,h));
            original.HP=original.HT-1;
            ChampionEnemy.Projecting persisted=Buff.affect(original,ChampionEnemy.Projecting.class);
            int oldBuffId=persisted.id();check(persisted.revivePersists&&Actor.findById(oldBuffId)==persisted,"real persistent native champion modifier");
            Ratmogrify.TransmogRat wrapper=new Ratmogrify.TransmogRat();wrapper.setup(original);
            int at=original.pos;r.floor.mobs.remove(original);Actor.remove(original);
            original.add(persisted); // same revive-persistent reattachment as native Ratmogrify
            check(original.buff(ChampionEnemy.Projecting.class)==persisted&&Actor.findById(oldBuffId)==null,"dormant modifier retains reserved identity");
            return place(r,wrapper,at);
        }
        if(kind.equals("fallback"))return place(r,new Statue(),fresh(r,h));
        if(kind.equals("thief")){
            Thief t=new Thief();t.item=new PotionOfHealing();return place(r,t,fresh(r,h));
        }
        if(kind.equals("necro")){
            Necromancer nec=(Necromancer)place(r,new Necromancer(),fresh(r,h));
            Necromancer.NecroSkeleton child=(Necromancer.NecroSkeleton)place(r,new Necromancer.NecroSkeleton(),fresh(r,h));
            Field link=Necromancer.class.getDeclaredField("mySkeleton");link.setAccessible(true);link.set(nec,child);
            nec.summoning=true;nec.summoningPos=fresh(r,h);return nec;
        }
        if(kind.equals("spectral")){
            SpectralNecromancer nec=(SpectralNecromancer)place(r,new SpectralNecromancer(),fresh(r,h));
            Wraith child=(Wraith)place(r,new Wraith(),fresh(r,h));
            Field link=SpectralNecromancer.class.getDeclaredField("wraithIDs");link.setAccessible(true);
            ((ArrayList<Integer>)link.get(nec)).add(child.id());nec.summoning=true;nec.summoningPos=fresh(r,h);return nec;
        }
        throw new AssertionError("missing actual reactive source "+kind);
    }
    static long procSeed(boolean mirror){
        for(long i=1;i<65536;i++){
            long rng=i*314159265L&((1L<<48)-1);Random.restoreCoopBase(rng);Random.Float();
            if((Random.Int(2)==0)==mirror){Random.restoreCoopBase(rng);return rng;}
        }
        throw new AssertionError("live native coin unavailable");
    }
    static Bundle reactive(CoopGeneratedRun r,int seat,String mode)throws Exception{
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Armor ar=h.belongings.armor();
        Mob source=attacker(r,seat,mode);r.party.refreshVision();
        HashSet<Mob> old=new HashSet<>(r.floor.mobs);float ht=clock(h),pt=clock(p),st=clock(source);
        int sourceHp=source.HP,sourceId=source.id();Bundle sourceBefore=new Bundle();source.storeInBundle(sourceBefore);
        Armor.Glyph.forceNextCurseProc(h,ar.glyph);procSeed(mode.equals("mirror"));
        // Real native armor callback (same as Hero.defenseProc); controlled
        // forced proc only witnesses original 1/20 effect and exact coin.
        check(ar.proc(source,h,6)==6,"native Multiplicity leaves direct damage unchanged");
        check(source.HP==sourceHp&&Actor.findById(sourceId)==source,"source remains same actor");
        sameTime(h,ht);sameTime(p,pt);sameTime(source,st);
        ArrayList<Mob> spawned=new ArrayList<>();for(Mob m:r.floor.mobs)if(!old.contains(m))spawned.add(m);
        check(spawned.size()==1,"single actual original spawn, not reroll");
        Mob clone=spawned.get(0);
        check(clone!=source&&clone.id()!=sourceId&&Actor.findById(clone.id())==clone
                &&Actor.findChar(clone.pos)==clone&&r.floor.adjacent(h.pos,clone.pos),"new registered actor at selected native adjacent cell");
        if(mode.equals("mirror"))check(clone instanceof MirrorImage&&((MirrorImage)clone).summonOwner()==h,"real bound owner image");
        else if(mode.equals("fallback"))check(!(clone instanceof Statue)&&clone.alignment==Char.Alignment.ENEMY,"original fallback floor rotation");
        else{
            Mob original=mode.equals("transmog")?((Ratmogrify.TransmogRat)source).getOriginal():source;
            check(clone.getClass()==original.getClass()&&clone.HP==clone.HT&&clone.HT==original.HT,"actual native serialized mob copy at full HP");
            if(mode.equals("transmog")){
                check(clone.id()!=original.id()&&Actor.findById(original.id())==null,"new actor not dormant original identity");
                check(r.floor.mobs.contains(source)&&Actor.findById(source.id())==source,"native wrapper remains live");
                ChampionEnemy.Projecting oldMod=original.buff(ChampionEnemy.Projecting.class),mod=clone.buff(ChampionEnemy.Projecting.class);
                check(oldMod!=null&&mod!=null&&oldMod.id()!=mod.id()&&Actor.findById(oldMod.id())==null
                        &&Actor.findById(mod.id())==mod,"native persistent copied buff gets an independent globally registered ID");
            }
            if(mode.equals("thief"))check(((Thief)source).item!=null&&((Thief)clone).item==null,"native physical loot never duplicated");
            if(source instanceof Necromancer){
                Bundle copy=new Bundle();clone.storeInBundle(copy);
                check(!copy.getBoolean("summoning")&&!copy.contains("my_skeleton")&&(!copy.contains("wraith_ids")||copy.getIntArray("wraith_ids").length==0)
                        &&((Necromancer)source).summoning,"copied necromancer cannot control source children/telegraph");
            }
        }
        r.party.refreshVision();
        Bundle proof=new Bundle();proof.put("spawn",clone.id());proof.put("type",clone.getClass());proof.put("source",source.id());
        proof.put("owner",h.id());proof.put("pos",clone.pos);proof.put("hp",clone.HP);
        return proof;
    }
    static void verifyReactive(CoopGeneratedRun r,int seat,String mode,Bundle proof){
        Char spawned=Actor.findCharById(proof.getInt("spawn"));
        check(spawned instanceof Mob&&spawned!=Actor.findCharById(proof.getInt("source"))&&r.floor.mobs.contains(spawned)
                &&spawned.pos==proof.getInt("pos")&&spawned.HP==proof.getInt("hp"),"real native spawn persisted");
        if(mode.equals("mirror"))check(spawned instanceof MirrorImage&&((MirrorImage)spawned).summonOwner()==r.party.heroes()[seat],"actual owner survives JVM");
        if(mode.equals("transmog")){
            Char wrapper=Actor.findCharById(proof.getInt("source"));
            check(spawned instanceof Gnoll&&wrapper instanceof Ratmogrify.TransmogRat,"native wrapper and original-type clone persist separately");
            Mob original=((Ratmogrify.TransmogRat)wrapper).getOriginal();
            ChampionEnemy.Projecting oldMod=original.buff(ChampionEnemy.Projecting.class),mod=spawned.buff(ChampionEnemy.Projecting.class);
            check(oldMod!=null&&mod!=null&&oldMod.id()!=mod.id()&&Actor.findById(oldMod.id())==null
                    &&Actor.findById(mod.id())==mod,"dormant and active native modifier IDs remain distinct after fresh JVM");
        }
        if(mode.equals("thief"))check(((Thief)spawned).item==null,"persisted physical copy has no stolen item");
        if(mode.equals("necro")||mode.equals("spectral"))check(!((Necromancer)spawned).summoning,"persisted independent controller");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String glyph=args[1],mode=args[2],path=args[3],phase=args[4];
        boolean random=!glyph.equals("Multiplicity")||mode.equals("random");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-glyph-native-"),"0.3.2fix1",1006);
        if(phase.equals("write")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(glyph,random),seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                int target=fixture(r,seat,glyph,random);cast(r,seat,target,glyph);
                Bundle proof=new Bundle();
                if(glyph.equals("Affection"))proof=affection(r,seat);
                if(glyph.equals("Multiplicity")&&!mode.equals("random")&&!mode.equals("inscribe"))proof=reactive(r,seat,mode);
                Bundle root=r.checkpoint();root.put("glyphProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            }
        }else{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                verify(r,seat,glyph);
                if(glyph.equals("Affection")){
                    Bundle proof=store.read().getBundle("glyphProof");Char source=Actor.findCharById(proof.getInt("source"));
                    check(source!=null&&source.buff(Charm.class)!=null&&source.buff(Charm.class).object==r.party.heroes()[seat].id()
                            &&r.party.heroes()[1-seat].buff(Charm.class)==null,"actual owner Charm survives independent JVM");
                }
                if(glyph.equals("Multiplicity")&&!mode.equals("random")&&!mode.equals("inscribe"))verifyReactive(r,seat,mode,store.read().getBundle("glyphProof"));
            }
        }
        System.out.println("PASS actual native Wondrous glyph seat="+seat+" "+glyph+" "+mode+" "+phase);
    }
}
