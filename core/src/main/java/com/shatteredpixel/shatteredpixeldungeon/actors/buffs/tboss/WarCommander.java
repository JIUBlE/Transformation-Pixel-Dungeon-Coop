package com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController;
import com.watabou.utils.Bundle;

/** Saved identity of the commander's seat, never a cached phase lock. */
public class WarCommander extends Buff {
    private int owner;
    private String token = "";
    public static WarCommander install(Hero hero, WarBattleController battle) {
        if(hero==null||battle==null||!battle.isCommander(hero)||battle.liveOwner()==null
                ||!battle.protectsHero())return null;
        WarCommander marker = hero.buff(WarCommander.class);
        if (marker != null && !marker.matches(battle)) {
            if (source(hero) != null) return null;
            HungerKnightMagicLease.releaseWar(hero, marker.owner, marker.token);
            marker.detach();
            marker = null;
        }
        if (marker == null) {
            marker = new WarCommander();
            marker.owner = battle.ownerId(); marker.token = battle.encounterToken();
            if (!marker.attachTo(hero)) return null;
        }
        if (HungerKnightMagicLease.acquireWar(hero,marker.owner,marker.token) == null) {
            marker.detach(); return null;
        }
        return marker;
    }
    /** Install both actual independent leases, or reject the encounter.
     * A co-op restored actor graph is validated, not refreshed/recreated:
     * that preserves the exact scheduler and original per-owner durations. */
    public static boolean installForEncounter(Hero primary,WarBattleController battle,boolean restored){
        if(primary!=Dungeon.hero||battle==null||!battle.protectsHero())return false;
        Hero companion=battle.companionCommander();
        if(battle.hasCompanionSeat()&&companion==null||restored&&CoopParty.active()!=null&&!battle.hasCompanionSeat())return false;
        if(restored){
            return validStored(primary,battle)&&(companion==null||validStored(companion,battle));
        }
        if(install(primary,battle)==null)return false;
        if(companion!=null&&install(companion,battle)==null){
            release(primary,battle);return false;
        }
        return true;
    }

    private static boolean validStored(Hero hero,WarBattleController battle){
        WarCommander marker=hero==null?null:hero.buff(WarCommander.class);
        return marker!=null&&marker.matches(battle)&&source(hero)==battle
                &&HungerKnightMagicLease.hasWar(hero,battle.ownerId(),battle.encounterToken());
    }

    public static void releaseForEncounter(Hero primary,WarBattleController battle){
        if(battle==null)return;
        release(primary,battle);
        if(battle.hasCompanionSeat()){
            Actor actor=Actor.findById(battle.companionId());
            if(actor instanceof Hero&&actor!=primary)release((Hero)actor,battle);
        }
    }

    private boolean matches(WarBattleController battle) {
        return battle != null && battle.ownerId() == owner && token.equals(battle.encounterToken());
    }
    public static boolean release(Hero hero, WarBattleController battle) {
        WarCommander marker = hero == null ? null : hero.buff(WarCommander.class);
        if (marker == null || !marker.matches(battle)) return false;
        HungerKnightMagicLease.releaseWar(hero,marker.owner,marker.token);
        marker.detach(); return true;
    }
    public static WarBattleController source(Char character) {
        if (character == null) return null;
        if (character instanceof WarKnight) {
            WarBattleController battle = ((WarKnight) character).controller();
            return battle != null && battle.liveOwner() == character && battle.protectsBoss() ? battle : null;
        }
        if (!(character instanceof Hero)) return null;
        WarCommander marker = character.buff(WarCommander.class);
        if (marker == null || Dungeon.level == null || Dungeon.level.mobs == null) return null;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) if (mob instanceof WarKnight) {
            WarBattleController battle = ((WarKnight) mob).controller();
            if(marker.matches(battle)&&battle.isCommander(character)&&battle.protectsHero()&&battle.liveOwner()==mob)return battle;
        }
        return null;
    }
    public static boolean protects(Char character) { return source(character) != null; }
    public static boolean placeAtSavedSeats(Hero hero,WarBattleController battle){
        return settleSeats(hero,battle,false);
    }
    public static boolean verifyRestoredSeats(Hero hero,WarBattleController battle){
        return settleSeats(hero,battle,true);
    }
    private static boolean settleSeats(Hero hero,WarBattleController battle,boolean verifyOnly){
        if(hero!=Dungeon.hero||battle==null||source(hero)!=battle)return false;
        WarKnight boss=battle.liveOwner();
        Hero companion=battle.companionCommander();
        if(boss==null||battle.hasCompanionSeat()&&(companion==null||source(companion)!=battle))return false;
        int[] nativeSeats=battle.spectatorCells();
        if(nativeSeats.length!=2||nativeSeats[0]==nativeSeats[1])return false;
        int extra=battle.companionSeat();
        if(companion!=null&&(!(Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)
                ||!((com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)Dungeon.level).isBossArenaCell(extra)
                ||extra>=nativeSeats[0]&&extra<=nativeSeats[1]))return false;
        int[] positions=companion==null?nativeSeats:new int[]{nativeSeats[0],nativeSeats[1],extra};
        for(int cell:positions){
            if(!Dungeon.level.insideMap(cell)||!Dungeon.level.passable[cell])return false;
            for(Mob mob:Dungeon.level.mobs)if(mob!=boss&&mob.pos==cell)return false;
            if(CoopParty.active()!=null)for(Char ch:Actor.chars())
                if(ch!=hero&&ch!=boss&&ch!=companion&&ch.pos==cell)return false;
        }
        if(companion!=null&&(Dungeon.level.pit[extra]||Dungeon.level.traps.get(extra)!=null&&Dungeon.level.traps.get(extra).active))return false;
        if(verifyOnly)return hero.pos==nativeSeats[0]&&boss.pos==nativeSeats[1]&&(companion==null||companion.pos==extra);
        hero.pos=nativeSeats[0];boss.pos=nativeSeats[1];
        if(companion!=null){companion.pos=extra;if(companion.sprite!=null)companion.sprite.place(extra);}
        if(hero.sprite!=null)hero.sprite.place(hero.pos);
        if(boss.sprite!=null)boss.sprite.place(boss.pos);
        return true;
    }
    @Override public void storeInBundle(Bundle b) {
        super.storeInBundle(b); b.put("war_owner",owner); b.put("war_token",token);
    }
    @Override public void restoreFromBundle(Bundle b) {
        super.restoreFromBundle(b); owner=b.getInt("war_owner"); token=b.getString("war_token");
    }
}
