package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LifeLinkSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

/** Actual native aura buffs and rank on the real heroes; spell selection
 * remains unported. Geometry, link identity, overlap, down and fresh save. */
public final class CoopGlyphAuraSmoke {
    static void multiplier(Char defender,float expected,String why){
        float actual=Armor.Glyph.genericProcChanceMultiplier(defender);
        check(Math.abs(actual-expected)<.001f,why+" "+actual+" expected "+expected);
    }
    static void verify(CoopGeneratedRun r,int seat,Bundle proof){
        Hero caster=r.party.heroes()[seat],target=r.party.heroes()[1-seat];
        int c=proof.getInt("c");
        check(caster.pos==proof.getInt("caster")&&target.pos==c,"actual far saved caster and target");
        multiplier(caster,2f,"actual own live Aura");
        multiplier(target,2f,"actual far linked target receives its own caster");
        Char enemy=Actor.findCharById(proof.getInt("enemy"));check(enemy!=null,"actual enemy");
        multiplier(enemy,1f,"no opposite-alignment aura");
        LifeLink link=target.buff(LifeLink.class);
        check(link!=null&&link.object==caster.id()&&target.buff(LifeLinkSpell.LifeLinkSpellBuff.class)!=null,"actual saved link object");
        link.object=enemy.id();
        multiplier(target,1f,"wrong linked identity cannot borrow unrelated far aura");
        link.object=caster.id();Buff.detach(target,LifeLinkSpell.LifeLinkSpellBuff.class);
        multiplier(target,1f,"LifeLink without spell marker cannot borrow aura");
        Buff.affect(target,LifeLinkSpell.LifeLinkSpellBuff.class,10f);Buff.detach(target,LifeLink.class);
        multiplier(target,1f,"marker without actual matching LifeLink cannot borrow aura");
        CoopFirstShopSmoke.moveFixture(r,caster,c-2);
        multiplier(target,2f,"actual inclusive native distance two");
        CoopFirstShopSmoke.moveFixture(r,caster,c-3);
        multiplier(target,1f,"actual outside native range three");
        CoopFirstShopSmoke.moveFixture(r,caster,c-1);
        CoopOvergrowthSmoke.setTalent(target,1);
        multiplier(target,2f,"overlapping native aura chooses strongest not accidental double stack");
        multiplier(caster,2f,"strongest aura irrespective of seat/victim");
        Buff.detach(caster,AuraOfProtection.AuraBuff.class);
        multiplier(target,1.5f,"own lesser aura remains after strong aura ends");
        multiplier(caster,1.5f,"near lesser caster's aura protects either hero");
        CoopOvergrowthSmoke.setTalent(caster,3);
        // Real downed-body lifecycle must not leave an active invisible
        // aura source. Recipient's own lower aura remains only.
        CoopTransitionSmoke.kill(r,seat);
        check(r.party.incapacitated(caster)&&r.party.life(seat)==CoopParty.Life.DOWNED,"real caster down");
        multiplier(target,1.5f,"downed caster no longer contributes its stronger aura");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String phase=args[1],path=args[2];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("glyph-aura-native-"),"0.3.2fix1",1006);
        if(phase.equals("write")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.CLERIC,HeroClass.CLERIC)){
                CoopTransitionSmoke.clearThreats(r);
                Hero caster=r.party.heroes()[seat],target=r.party.heroes()[1-seat];
                int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                CoopFirstShopSmoke.moveFixture(r,caster,c-3);CoopFirstShopSmoke.moveFixture(r,target,c);
                CoopOvergrowthSmoke.setTalent(caster,3);
                Rat enemy=new Rat();enemy.pos=c+w;enemy.state=enemy.PASSIVE;r.floor.mobs.add(enemy);Actor.addDelayed(enemy,100);
                Buff.affect(target,LifeLink.class,10f).object=caster.id();
                Buff.affect(target,LifeLinkSpell.LifeLinkSpellBuff.class,10f);
                Bundle proof=new Bundle();proof.put("c",c);proof.put("caster",caster.pos);proof.put("enemy",enemy.id());
                r.party.refreshVision();
                multiplier(target,2f,"actual original far linked aura before save");
                Bundle root=r.checkpoint();root.put("auraProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            }
        }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            verify(r,seat,store.read().getBundle("auraProof"));
        }
        System.out.println("PASS actual native glyph aura geometry "+phase+" seat "+seat);
    }
}
