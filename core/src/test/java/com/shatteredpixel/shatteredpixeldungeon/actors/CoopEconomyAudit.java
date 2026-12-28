package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.ContentPlan;
import com.shatteredpixel.shatteredpixeldungeon.items.GenerationPlan;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.List;

/** Samples the actual version-6 content plan, not a simulated loot table.
 * Counts unconditional descriptors only; skips exclusive quest choices,
 * conditional rewards, shop stock (reported separately), live mob kills,
 * and starting equipment. Items may require a puzzle, key, or combat to claim. */
public final class CoopEconomyAudit {
    static final String[] NAMES = {"melee","armor","missile_stacks","wand","ring","artifact",
        "uncursed_melee","uncursed_armor","positive_melee","positive_armor","upgrade","strength","healing"};
    static final int W=0,A=1,UW=6,UA=7,UP=10,ST=11;
    static void add(int[] c, List<GenerationPlan.Drop> drops) {
        for (GenerationPlan.Drop d:drops) {
            if(MeleeWeapon.class.isAssignableFrom(d.type)){
                c[W]++;
                if(d.attributes!=null&&!d.attributes.cursed)c[UW]++;
                if(d.attributes!=null&&!d.attributes.cursed&&d.attributes.level>0)c[8]++;
            }
            else if(Armor.class.isAssignableFrom(d.type)){
                c[A]++;
                if(d.attributes!=null&&!d.attributes.cursed)c[UA]++;
                if(d.attributes!=null&&!d.attributes.cursed&&d.attributes.level>0)c[9]++;
            }
            else if(MissileWeapon.class.isAssignableFrom(d.type))c[2]++;
            else if(Wand.class.isAssignableFrom(d.type))c[3]++;
            else if(Ring.class.isAssignableFrom(d.type))c[4]++;
            else if(Artifact.class.isAssignableFrom(d.type))c[5]++;
            else if(d.type==ScrollOfUpgrade.class)c[UP]+=d.quantity;
            else if(d.type==PotionOfStrength.class)c[ST]+=d.quantity;
            else if(d.type==PotionOfHealing.class)c[12]+=d.quantity;
        }
    }
    public static void main(String[] args)throws Exception{
        int seeds=args.length==0?100:Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-economy-audit-"),"0.3.2fix1",1006);
        long[][] sum=new long[5][NAMES.length], shops=new long[5][NAMES.length];
        int[][] min=new int[5][NAMES.length],max=new int[5][NAMES.length];
        int[] pair=new int[5], uncursedPair=new int[5], cumulativePair=new int[5];
        for(int[] x:min)java.util.Arrays.fill(x,Integer.MAX_VALUE);
        for(long seed=1;seed<=seeds;seed++){
            ContentPlan.Run run=new ContentPlan.Run(seed,0,HeroClass.WARRIOR,false);
            int[][] counts=new int[5][NAMES.length],stock=new int[5][NAMES.length];
            for(int d=1;d<=25;d++){
                ContentPlan.Floor floor=run.nextFloor();
                int region=(d-1)/5;
                for(ContentPlan.Source source:floor.sources)
                    add(source.kind==ContentPlan.Kind.SHOP?stock[region]:counts[region],source.guaranteed);
            }
            int cw=0,ca=0;
            for(int r=0;r<5;r++){
                for(int k=0;k<NAMES.length;k++){
                    int x=counts[r][k];sum[r][k]+=x;shops[r][k]+=stock[r][k];
                    min[r][k]=Math.min(min[r][k],x);max[r][k]=Math.max(max[r][k],x);
                }
                if(counts[r][W]>=2&&counts[r][A]>=2)pair[r]++;
                if(counts[r][UW]>=2&&counts[r][UA]>=2)uncursedPair[r]++;
                cw+=counts[r][W];ca+=counts[r][A];if(cw>=2&&ca>=2)cumulativePair[r]++;
            }
        }
        System.out.printf("seeds=%d (1..%d), Warrior, no challenges, ordinary mode. Unconditional planned descriptors; not obtained loot.%n",seeds,seeds);
        for(int r=0;r<5;r++){
            System.out.printf("REGION %d pairs melee>=2&armor>=2: %d/%d; uncursed pairs: %d/%d; cumulative pairs: %d/%d%n",r+1,pair[r],seeds,uncursedPair[r],seeds,cumulativePair[r],seeds);
            for(int k=0;k<NAMES.length;k++)System.out.printf(Locale.ROOT,"%s avg=%.2f min=%d max=%d shop_avg=%.2f%n",NAMES[k],sum[r][k]/(double)seeds,min[r][k],max[r][k],shops[r][k]/(double)seeds);
        }
    }
}
