package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.TalentCatalog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;

/** Native weighted replacement selection, restricted to audited owner-safe talents. */
public final class CoopMetamorph {
    private CoopMetamorph(){}
    private static final Talent[] TALENTS=Talent.values();
    private static final Talent.TalentType[] TYPES=Talent.TalentType.values();
    private static Talent talent(int id){return id>0&&id<=TALENTS.length?TALENTS[id-1]:null;}
    public static int encode(int tier,int id,int type){return (id<<8)|(tier<<5)|type;}
    private static int tier(int code){return (code>>5)&7;}
    private static int id(int code){return code>>8;}
    private static Talent.TalentType type(int code){int n=code&31;return n<TYPES.length?TYPES[n]:null;}
    /** No unconditional resource-grant, global alias, or unaudited selector effects. */
    public static boolean safe(Talent t){
        if(t==null||!CoopParty.portedTalent(t))return false;
        switch(t){
            case HEARTY_MEAL: case VETERANS_INTUITION: case IRON_STOMACH: case LIQUID_WILLPOWER:
            case IRON_WILL: case RUNIC_TRANSFERENCE: case EMPOWERING_MEAL: case BACKUP_BARRIER:
            case ENERGIZING_MEAL: case INSCRIBED_POWER: case PROTECTIVE_SHADOWS: case MYSTICAL_MEAL:
            case INSCRIBED_STEALTH: case WIDE_SEARCH: case FOLLOWUP_STRIKE: case INVIGORATING_MEAL:
            case HEIGHTENED_SENSES: case STRENGTHENING_MEAL: case AGGRESSIVE_BARRIER: case FOCUSED_MEAL:
            case LIQUID_AGILITY: case WEAPON_RECHARGING: case SATIATED_SPELLS: case ENLIGHTENING_MEAL:
            case SLIME_GREENHOUSE: case LIQUID_ARMOR: case ENERGY_ABSORPTION: case LIGHT_BOX: case RUNE_EXPERT: case LIGHT_CLOAK: case STR_RUNE:return true;
            default:return false;
        }
    }
    private static boolean source(Hero h,int tier,Talent old){
        if(h==null||old==null||tier<1||tier>Math.min(Talent.MAX_TALENT_TIERS,h.talents.size())
                ||Talent.excludedAsMetamorphSource(old)||Dungeon.isChallenged(Challenges.MAX_WHEAT)&&h.metamorphedTalents.containsValue(old))return false;
        Integer rank=h.talents.get(tier-1).get(old);
        if(rank==null||rank<0||rank>old.maxPoints()||rank>0&&!safe(old))return false;
        // Native simplified original-key mapping is unambiguous only for a
        // unique talent occurrence (including inherited/new-cycle trees).
        for(int i=0;i<h.talents.size();i++)if(i!=tier-1&&h.talents.get(i).containsKey(old))return false;
        return true;
    }
    private static ArrayList<Talent> pool(Hero h,int tier,Talent old,Talent.TalentType type,int weight){
        HashSet<Talent> excluded=new HashSet<>();
        for(LinkedHashMap<Talent,Integer> row:h.talents)excluded.addAll(row.keySet());
        int rank=h.talents.get(tier-1).get(old);
        ArrayList<Talent> pool=Talent.metamorphCandidatePool(tier,type,excluded,weight);
        pool.removeIf(t->!safe(t)||t.maxPoints()<rank);
        return pool;
    }
    static int typeMask(Hero h,int tier,Talent old){
        CoopParty p=CoopParty.active();
        boolean crown=p!=null&&p.pendingWondrousMetamorph(h)&&p.pendingMetamorph(h)==null;
        if(!crown&&h.belongings.getItem(ScrollOfMetamorphosis.class)==null)return 0;
        return sourceTypeMask(h,tier,old);
    }
    private static int sourceTypeMask(Hero h,int tier,Talent old){
        if(!source(h,tier,old))return 0;
        boolean general=!pool(h,tier,old,Talent.TalentType.ATTACK,1).isEmpty();
        boolean spell=!pool(h,tier,old,Talent.TalentType.SPELL,1).isEmpty();
        int mask=0;
        for(Talent.TalentType t:Talent.COMMON_TYPES)if(t==Talent.TalentType.SPELL?spell:general)mask|=1<<t.ordinal();
        return mask;
    }
    static boolean readable(Hero h,Item item){
        CoopParty p=CoopParty.active();
        if(p==null||h==null||!p.canTrade(h)||p.hasPendingRead(h)||Dungeon.branch!=0||h.paralysed>0||!CoopConsumables.readable(h,item)
                ||h.belongings.lostInventory()||item==null||item.getClass()!=ScrollOfMetamorphosis.class||item.quantity()<=0
                ||item.whaleOwner()!=0||item.isExtractionRaidLoot()||p.ownerOf(item)!=h||!h.belongings.backpack.contains(item))return false;
        for(int i=0;i<h.talents.size();i++)for(Talent t:h.talents.get(i).keySet())if(typeMask(h,i+1,t)!=0)return true;
        return false;
    }
    static boolean canBegin(Hero h,Item item,int code){
        Talent old=talent(id(code));Talent.TalentType type=type(code);int tier=tier(code);
        return readable(h,item)&&type!=null&&type.isCommon()&&code==encode(tier,id(code),type.ordinal())
                &&(typeMask(h,tier,old)&(1<<type.ordinal()))!=0;
    }
    /** A real positive null-origin Crown effect starts a source chooser, not a read. */
    public static boolean canOpenWondrous(Hero h){
        CoopParty p=CoopParty.active();
        return p!=null&&h!=null&&p.canTrade(h)&&!p.hasPendingRead(h)&&Dungeon.branch==0
                &&!h.belongings.lostInventory()&&h.paralysed==0&&p.wondrousMetamorphCanOpen()
                &&hasWondrousSources(h);
    }
    static boolean hasWondrousSources(Hero h){
        if(h==null)return false;
        for(int i=0;i<h.talents.size();i++)for(Talent t:h.talents.get(i).keySet())
            if(sourceTypeMask(h,i+1,t)!=0)return true;
        return false;
    }
    public static boolean openWondrous(Hero h){
        if(!Actor.isCurrentActor(h)||!canOpenWondrous(h))return false;
        CoopParty.active().beginPendingWondrousMetamorph(h);return true;
    }
    static boolean canWondrousSource(CoopParty p,Hero h,int code){
        Talent old=talent(id(code));Talent.TalentType t=type(code);int tier=tier(code);
        return p.pendingWondrousMetamorph(h)&&p.pendingMetamorph(h)==null&&p.wondrousMetamorphTokenAvailable()
                &&t!=null&&t.isCommon()&&code==encode(tier,id(code),t.ordinal())
                &&(sourceTypeMask(h,tier,old)&(1<<t.ordinal()))!=0;
    }
    static boolean selectWondrousSource(CoopParty p,Hero h,int code){
        if(!Actor.isCurrentActor(h)||!canWondrousSource(p,h,code))return false;
        Selection selection=drawSelection(h,code,false);
        p.setPendingMetamorph(h,selection);
        h.spendFixedActionTime(0f);return true;
    }
    static final class Selection {
        final int old,tier,rank;
        final boolean preserve;
        final int[] choices;
        Selection(int old,int tier,int rank,boolean preserve,int[] choices){this.old=old;this.tier=tier;this.rank=rank;this.preserve=preserve;this.choices=choices.clone();}
        boolean valid(Hero h){
            Talent source=talent(old);
            if(!source(h,tier,source)||h.talents.get(tier-1).get(source)!=rank||choices.length<1||choices.length>5)return false;
            HashSet<Integer> seen=new HashSet<>();
            for(int id:choices){Talent t=talent(id);if(!safe(t)||Talent.excludedFromMetamorphosis(t)||t.tier()!=tier||t.maxPoints()<rank||!seen.add(id))return false;
                for(LinkedHashMap<Talent,Integer> map:h.talents)if(map.containsKey(t))return false;}
            return true;
        }
        Bundle bundle(){Bundle b=new Bundle();b.put("old",old);b.put("tier",tier);b.put("rank",rank);b.put("preserve",preserve);b.put("choices",choices);return b;}
        static Selection load(Bundle b,Hero h){Selection s=new Selection(b.getInt("old"),b.getInt("tier"),b.getInt("rank"),b.getBoolean("preserve"),b.getIntArray("choices"));if(!s.valid(h))throw new IllegalArgumentException("Invalid saved metamorph selection");return s;}
    }
    static boolean begin(CoopParty p,Hero h,Item item,int code){
        if(!Actor.isCurrentActor(h)||!canBegin(h,item,code))return false;
        // The known physical scroll alone rolls MORE_CHANCE.
        Selection selection=drawSelection(h,code,h.pointsInTalent(Talent.MORE_CHANCE)>Random.Int(10));
        Scroll unit=(Scroll)item.detach(h.belongings.backpack);
        if(unit==null)throw new IllegalStateException("Missing verified metamorph scroll");
        p.beginPendingRead(h,unit);p.setPendingMetamorph(h,selection);
        p.itemAccess().invalidate(item);h.spendFixedActionTime(0);
        return true;
    }
    private static Selection drawSelection(Hero h,int code,boolean preserve){
        Talent old=talent(id(code));int tier=tier(code),rank=h.talents.get(tier-1).get(old);
        int weight=Dungeon.isChallenged(Challenges.HARSH_ENVIRONMENT)&&Dungeon.isChallenged(Challenges.MAX_WHEAT)?3:6;
        Pasty.TranCake cake=h.buff(Pasty.TranCake.class);if(cake!=null){weight*=2;cake.detach();}
        ArrayList<Talent> pool=pool(h,tier,old,type(code),h.randomMode?1:weight);
        int cnt=4+(h.pointsInTalent(Talent.MORE_TALENT)>Random.Int(2)?1:0)-h.pointsNegative(Talent.FATE_DECISION);
        ArrayList<Talent> results=new ArrayList<>();
        while(results.size()<cnt&&!pool.isEmpty()){
            Talent next=Random.element(pool);if(!results.contains(next))results.add(next);pool.remove(next);
        }
        int[] choices=new int[results.size()];for(int i=0;i<choices.length;i++){choices[i]=results.get(i).ordinal()+1;TalentCatalog.countAppearance(results.get(i));}
        return new Selection(id(code),tier,rank,preserve,choices);
    }
    static boolean canChoose(CoopParty p,Hero h,int id){
        Selection s=p.pendingMetamorph(h);if(s==null||!s.valid(h))return false;
        for(int c:s.choices)if(c==id)return true;
        return false;
    }
    static boolean choose(CoopParty p,Hero h,Scroll used,int id){
        if(!Actor.isCurrentActor(h)||!canChoose(p,h,id)||(used==null)!=p.pendingWondrousMetamorph(h))return false;
        Selection s=p.pendingMetamorph(h);Talent old=talent(s.old),replacement=talent(id);
        LinkedHashMap<Talent,Integer> row=new LinkedHashMap<>();
        for(java.util.Map.Entry<Talent,Integer> e:h.talents.get(s.tier-1).entrySet())row.put(e.getKey()==old?replacement:e.getKey(),e.getValue());
        // Preserve the native simplified old->new association for persistence.
        if(!h.metamorphedTalents.containsValue(old))h.metamorphedTalents.put(old,replacement);
        else if(h.metamorphedTalents.get(replacement)==old)h.metamorphedTalents.remove(replacement);
        else for(java.util.Map.Entry<Talent,Talent> e:h.metamorphedTalents.entrySet())if(e.getValue()==old)e.setValue(replacement);
        h.talents.set(s.tier-1,row);
        boolean wondrous=p.pendingWondrousMetamorph(h);
        p.clearPendingRead(p.slotOf(h));
        if(wondrous)h.spendFixedActionTime(0f);
        else used.readAnimation(h);
        TalentCatalog.countUse(replacement);Badges.validateTalent(replacement);
        Catalog.countUse(ScrollOfMetamorphosis.class);Talent.onScrollUsed(h,h.pos,1f,ScrollOfMetamorphosis.class);
        Talent.onTalentUpgraded(h,h.hasTalent(replacement)?replacement:null);
        Statistics.metamorphosis++;Badges.validateFreemanUnlock();
        return true;
    }
}
