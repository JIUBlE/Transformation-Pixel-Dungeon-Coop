package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import java.nio.file.*;

public final class CoopBuffDetailsSmoke {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static final class UnknownVisible extends Buff {
        @Override public int icon(){return BuffIndicator.BLINDNESS;}
        @Override public String name(){throw new AssertionError("unaudited name");}
        @Override public String desc(){throw new AssertionError("unaudited description");}
        @Override public float iconFadePercent(){throw new AssertionError("unaudited fade");}
        @Override public void tintIcon(Image image){throw new AssertionError("GL on authority");}
    }
    static int count(CoopBuffDetails details,int icon){
        int count=0;for(CoopBuffDetails.Row r:details.rows)if(r.icon==icon)count++;return count;
    }
    static CoopBuffDetails.Row row(CoopBuffDetails details,int icon){
        for(CoopBuffDetails.Row r:details.rows)if(r.icon==icon)return r;
        throw new AssertionError("missing detail "+icon);
    }
    static JsonValue wire(CoopGeneratedRun run,int slot){
        return new JsonReader().parse(CoopNativeProtocol.frame(run.driver.journal().snapshot(slot),true,-1));
    }
    static void reject(JsonValue frame,int slot){
        boolean bad=false;try{CoopNativeClient.validateFrame(frame,slot);}catch(IllegalArgumentException e){bad=true;}
        check(bad,"invalid detail rejected");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-buff-details-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.CLERIC)){
            Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
            Haste haste=Buff.affect(a,Haste.class,5);
            Stamina stamina=Buff.affect(a,Stamina.class,9);
            Recharging recharge=Buff.affect(b,Recharging.class,20);
            UnknownVisible unknown=Buff.affect(a,UnknownVisible.class);
            long sa=a.actionSpendCount(),sb=b.actionSpendCount();float t=Actor.absoluteTime();
            CoopBuffDetails first=CoopBuffDetails.capture(a),second=CoopBuffDetails.capture(b);
            check(count(first,BuffIndicator.HASTE)==2&&count(second,BuffIndicator.HASTE)==0,"both shared-icon statuses remain separate and personal");
            check(count(first,BuffIndicator.RECHARGING)==0&&count(second,BuffIndicator.RECHARGING)==1,"partner status not in owner's detail list");
            check(row(second,BuffIndicator.RECHARGING).turns==recharge.visualcooldown(),"real native duration");
            for(CoopBuffDetails.Row entry:first.rows)if(entry.icon==BuffIndicator.HASTE){
                check(entry.mode.equals(CoopBuffDetails.NATIVE)&& (entry.turns==haste.visualcooldown()||entry.turns==stamina.visualcooldown()),"native individual duration");
            }
            check(row(first,BuffIndicator.BLINDNESS).turns==-1&&row(first,BuffIndicator.BLINDNESS).mode.equals(CoopBuffDetails.UNAVAILABLE),"unknown callback bypass and honest fallback");
            HeroSubClass before=b.subClass;b.subClass=HeroSubClass.PALADIN;
            HolyWeapon.HolyWepBuff holy=Buff.affect(b,HolyWeapon.HolyWepBuff.class,8);
            String expected=Messages.get(holy,"desc_paladin",Messages.decimalFormat("#.##",Math.max(0,holy.visualcooldown())));
            check(row(CoopBuffDetails.capture(b),BuffIndicator.HOLY_WEAPON).description.equals(expected),"paladin description belongs to secondary hero");
            holy.detach();b.subClass=before;unknown.detach();
            check(Dungeon.hero==a&&sa==a.actionSpendCount()&&sb==b.actionSpendCount()&&t==Actor.absoluteTime(),"capture no primary swap, spend or clock advance");
            JsonValue fa=wire(r,0),fb=wire(r,1);
            CoopNativeClient.validateFrame(fa,0);CoopNativeClient.validateFrame(fb,1);
            fa.get("selfBuffDetails").get(0).get("fade").set(2d,"2");reject(fa,0);
            fb.get("selfBuffDetails").get(0).get("turns").set(-2d,"-2");reject(fb,1);
            haste.detach();check(count(CoopBuffDetails.capture(a),BuffIndicator.HASTE)==1,"removed effect does not remove surviving shared icon");
            stamina.detach();check(count(CoopBuffDetails.capture(a),BuffIndicator.HASTE)==0,"removed effect is not stale");
            System.out.println("PASS native owner buff details, same-icon separation, secondary Paladin description, no unsafe callback or time spend, wire validation and removal");
        }
    }
}
