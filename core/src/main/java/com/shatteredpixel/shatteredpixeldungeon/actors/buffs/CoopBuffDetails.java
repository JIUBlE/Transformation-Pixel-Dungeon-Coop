package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import java.util.*;

/** Read-only owner projection. Never invoke an unaudited polymorphic description,
 * graphical tint callback, action, or time advancement on the authority. */
public final class CoopBuffDetails {
    public static final int MAX_ROWS=64, MAX_NAME=72, MAX_DESC=384, MAX_METRIC=24;
    public static final float MAX_TURNS=1000000f;
    public static final String NATIVE="NATIVE", STATIC="STATIC", UNAVAILABLE="UNAVAILABLE";
    private static final Set<Class<? extends Buff>> TIMED=new HashSet<>(Arrays.asList(
            Haste.class,Stamina.class,Slow.class,Cripple.class,Roots.class,Paralysis.class,
            Invisibility.class,Blindness.class,Weakness.class,Vulnerable.class,Hex.class,
            Vertigo.class,Chill.class,Frost.class,Recharging.class,Bless.class,Drowsy.class,
            MagicImmune.class,com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.OneSword.OKU_OneSword.class,Talent.XiaDef.class,Talent.SlimeMucusCooldown.class,Talent.DarkHookCooldown.class,FocusedCasting.class,ArcaneConfluence.class,Terror.class,Amok.class,Panic.class,com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse.class,MindVision.class,Light.class,
            MagicalSight.class,Levitation.class,Degrade.class,EnhancedRings.class,
            AnkhInvulnerability.class,Invulnerability.class,ChaosNegativeTalent.class,ChaosMagicFury.class,
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Revelation.RevelationBuff.class,
            BlobImmunity.class,Foresight.class,Charm.class,
            FightStance.Stabilize.class,FightStance.Coordination.class,RuneMark.RuneSurge.class,com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade.Disarm.class,com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown.class,Adrenaline.class,com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.HasteSprayCooldown.class,com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar.HolyPrayer.HolyPrayerBlessing.class,Talent.RewindTimeUsed.class,Talent.HeavyWound.class,HolyWeapon.HolyWepBuff.class,HolyWard.HolyArmBuff.class,CapeOfThorns.ThornsEffect.class));
    private static final Set<Class<? extends Buff>> AUDITED=new HashSet<>(Arrays.asList(
            Hunger.class,Burning.class,Poison.class,Ooze.class,Corrosion.class,Bleeding.class,
            Barrier.class,ChaosMagicEnergy.class,ChaosShield.class,Healing.class,Barkskin.class,AdrenalineSurge.class,com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class,
            ArtifactRecharge.class,Preparation.class,Berserk.class,Momentum.class,GreaterHaste.class,PrismaticGuard.class,Talent.AlchemyShield.class,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger.RitualTracker.class,
            Talent.EnchantMeal.class,Talent.ResilientArmor.class,com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class,FightStance.class,RuneMark.class,com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward.Forward.class,
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight.Foresight.class,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye.MomentaryForesight.class,CloakOfShadows.cloakStealth.class,TimekeepersHourglass.timeFreeze.class,TimekeepersHourglass.timeStasis.class,TimeStasis.class,GravityChaosTracker.class,SuperNovaTracker.class));
    public static final class Row {
        public final int icon;
        public final String name, description, type, mode, metric;
        public final float turns,fade,red,green,blue;
        private Row(int icon,String name,String description,String type,String mode,String metric,float turns,float fade,float[] tint){
            this.icon=icon;this.name=name;this.description=description;this.type=type;this.mode=mode;
            this.metric=metric;this.turns=turns;this.fade=fade;red=tint[0];green=tint[1];blue=tint[2];
        }
    }
    public final List<Integer> icons;
    public final List<Row> rows;
    public final boolean truncated;
    private CoopBuffDetails(List<Integer> icons,List<Row> rows,boolean truncated){
        this.icons=Collections.unmodifiableList(icons);this.rows=Collections.unmodifiableList(rows);this.truncated=truncated;
    }
    private static boolean usable(String s){
        return s!=null&&!s.trim().isEmpty()&&!Messages.NO_TEXT_FOUND.equals(s)
                &&!s.matches("(?i)^[a-z0-9_.$]+\\.(name|desc|dmname|dmdesc|desc_paladin)$")
                &&!s.matches("(?s).*%[0-9$.,+\\-]*[a-zA-Z].*");
    }
    private static String bounded(String s,int limit){
        if(s==null)return "";
        String result=s.replaceAll("[\\p{Cc}&&[^\\n\\t]]","").trim();
        if(result.length()<=limit)return result;
        int n=limit-1;
        if(n>0&&Character.isHighSurrogate(result.charAt(n-1)))n--;
        return result.substring(0,n)+"…";
    }
    private static int icon(Buff buff,Hero owner){
        // Original WellFed reads Dungeon.hero. Its icon is a property of this owner.
        if(buff.getClass()==WellFed.class)return owner.heroClass==HeroClass.DM400?BuffIndicator.DMWELL_FED:BuffIndicator.WELL_FED;
        return buff.icon();
    }
    private static float unit(float n){return Float.isFinite(n)?Math.max(0,Math.min(1,n)):0;}
    private static float remaining(float n){return Float.isFinite(n)&&n>=0&&n<=MAX_TURNS?n:-1;}
    private static float[] tint(Buff b){
        Class<?> c=b.getClass();
        if(c==Reason.class){int n=((Reason)b).reason;return n<21?new float[]{1,0,0}:n<41?new float[]{1,.67f,0}:n<61?new float[]{1,1,0}:new float[]{0,1,0};}
        if(c==Preparation.class){
            switch(((Preparation)b).attackLevel()){
                case 1:return new float[]{0,1,0};
                case 2:return new float[]{1,1,0};
                case 3:return new float[]{1,.6f,0};
                default:return new float[]{1,0,0};
            }
        }
        if(c==Haste.class)return new float[]{1,.8f,0};
        if(c==Stamina.class)return new float[]{.5f,1,.5f};
        if(c==Slow.class)return new float[]{1,.33f,.2f};
        if(c==Adrenaline.class)return new float[]{1,0,0};
        if(c==Poison.class)return new float[]{.6f,.2f,.6f};
        if(c==Frost.class)return new float[]{0,.75f,1};
        if(c==Barrier.class)return new float[]{.5f,1,2};
        if(c==ChaosMagicEnergy.class||c==ChaosMagicFury.class)return new float[]{.706f,.498f,.996f};
        if(c==Recharging.class)return new float[]{1,1,0};
        if(c==Talent.ResilientArmor.class)return new float[]{1,1,0};
        if(c==Talent.EnchantMeal.class||c==RuneMark.RuneSurge.class)return new float[]{.537f,0,1};
        if(c==ArtifactRecharge.class||c==MagicImmune.class||c==EnhancedRings.class)return new float[]{0,1,0};
        if(c==Corrosion.class||c==AdrenalineSurge.class||c==TimekeepersHourglass.timeFreeze.class)return new float[]{1,.5f,0};
        if(c==Levitation.class)return new float[]{1,2.1f,2.5f};
        if(c==MagicalSight.class)return new float[]{1,1.67f,1};
        if(c==TimekeepersHourglass.timeStasis.class||c==TimeStasis.class)return new float[]{.45f,.75f,1f};
        if(c==SuperNovaTracker.class)return ((SuperNovaTracker)b).harmsAllies?new float[]{1,0,0}:new float[]{0,1,0};
        if(c==GravityChaosTracker.class)return ((GravityChaosTracker)b).positiveOnly?new float[]{0,1,0}:new float[]{1,0,0};
        if(c==CloakOfShadows.cloakStealth.class)return new float[]{.6f,.6f,.6f};
        if(c==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye.MomentaryForesight.class)return new float[]{.3529f,.8941f,.9020f};
        if(c==Momentum.class)return ((Momentum)b).recovering()?new float[]{.5f,.5f,1}:new float[]{1,1,0};
        if(c==PrismaticGuard.class)return ((PrismaticGuard)b).isEmpowered()?new float[]{3,3,2}:new float[]{1,1,2};
        return new float[]{1,1,1};
    }
    private static Row view(Buff b,Hero owner,int icon){
        Class<?> c=b.getClass();
        boolean timed=TIMED.contains(c),audited=timed||AUDITED.contains(c);
        String name=Messages.get(c,"name"),desc="",metric="",mode=UNAVAILABLE;
        float turns=-1,fade=0;
        if(c==WellFed.class){
            name=Messages.get(c,owner.heroClass==HeroClass.DM400?"dmname":"name");
            // The original duration calculation also consults a global trinket.
            // Show its own underlying resource, not an invented remaining time.
            metric=Integer.toString(Math.max(0,((WellFed)b).left));
        }else if(c==Reason.class){
            name=b.name();desc=b.desc();metric=Integer.toString(((Reason)b).reason)+"/100";mode=NATIVE;
        }else if(audited){
            name=b.name();
            if(timed)turns=remaining(Math.max(0,b.visualcooldown()));
            else if(c==TimekeepersHourglass.timeStasis.class)turns=remaining(((TimekeepersHourglass.timeStasis)b).remainingTurns());
            else if(c==TimeStasis.class)turns=remaining(((TimeStasis)b).remainingTurns());
            else if(c==SuperNovaTracker.class)turns=remaining(((SuperNovaTracker)b).remainingTurns());
            else if(c==TimekeepersHourglass.timeFreeze.class)turns=remaining(((TimekeepersHourglass.timeFreeze)b).remainingTurns());
            if(c==HolyWeapon.HolyWepBuff.class||c==HolyWard.HolyArmBuff.class){
                desc=Messages.get(c,owner.subClass.is(HeroSubClass.PALADIN)?"desc_paladin":"desc",Messages.decimalFormat("#.##",Math.max(0,b.visualcooldown())));
            }else desc=b.desc();
            if(c==ChaosMagicEnergy.class){
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController controller =
                        com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.active();
                if(controller!=null)desc+="\n\n"+controller.coopForecastText();
            }
            if(c==EnhancedRings.class){
                float max=3f*owner.pointsInTalent(Talent.ENHANCED_RINGS);
                fade=max>0?unit((max-b.visualcooldown())/max):0;
            }else fade=unit(b.iconFadePercent());
            if(!timed||c==FocusedCasting.class)metric=b.iconTextDisplay();
            if(usable(desc))mode=NATIVE;
        }
        if(!usable(name))name="状态";
        if(!usable(desc)){
            // A fixed localized description is safe data. Never evaluate the
            // unknown subclass or print untranslated formatting placeholders.
            String staticText=Messages.get(c,"desc");
            if(usable(staticText)){desc=staticText;mode=STATIC;}
            else {desc="此状态由原版权威引擎处理，详细数值暂未适配。";mode=UNAVAILABLE;}
        }
        if(!audited){turns=-1;fade=0;}
        return new Row(icon,bounded(name,MAX_NAME),bounded(desc,MAX_DESC),b.type.name(),mode,
                bounded(metric,MAX_METRIC),turns,fade,tint(b));
    }
    public static CoopBuffDetails capture(Hero owner){
        TreeSet<Integer> icons=new TreeSet<>();
        ArrayList<Row> rows=new ArrayList<>();
        for(Buff buff:owner.buffs()){
            if(buff.target!=owner)continue;
            int i=icon(buff,owner);
            if(i<0||i>=256||i==BuffIndicator.NONE)continue;
            icons.add(i);rows.add(view(buff,owner,i));
        }
        rows.sort(Comparator.comparingInt((Row r)->r.icon).thenComparing(r->r.name).thenComparing(r->r.description)
                .thenComparing(r->r.metric).thenComparingDouble(r->r.turns));
        boolean truncated=rows.size()>MAX_ROWS;
        if(truncated)rows=new ArrayList<>(rows.subList(0,MAX_ROWS));
        return new CoopBuffDetails(new ArrayList<>(icons),rows,truncated);
    }
}
