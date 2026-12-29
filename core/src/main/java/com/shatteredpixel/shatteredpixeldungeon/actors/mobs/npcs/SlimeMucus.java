package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SlimeMucusSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import java.util.ArrayList;

public class SlimeMucus extends NPC implements CoopParty.OwnedSummon {
    private int coopOwnerId;

    @Override public Char summonOwner(){
        CoopParty party=CoopParty.active();
        Actor owner=coopOwnerId<=0?null:Actor.findById(coopOwnerId);
        return party!=null&&owner instanceof Hero&&party.contains((Hero)owner)
                &&alignment==Alignment.ALLY?(Hero)owner:null;
    }

    private static boolean waterSlime(Hero owner){
        return owner!=null&&owner.heroClass==HeroClass.SLIMEGIRL&&owner.subClass==HeroSubClass.WATERSLIME;
    }

    /** Native defensive split, for the actual defender (not current attacker).
     * A split must have a payable HP cost and one real, safe native cell. */
    public static boolean splitForCoop(Hero owner){
        CoopParty party=CoopParty.active();
        Level level=Dungeon.level;
        if(party==null||level==null||!waterSlime(owner)||!party.contains(owner)||party.incapacitated(owner)
                ||!owner.isAlive()||Actor.findChar(owner.pos)!=owner||Dungeon.branch!=0
                ||owner.buff(Talent.SlimeMucusCooldown.class)!=null)return false;
        int cost=Math.max((int)((owner.pointsInTalent(Talent.WATER_REVIVAL)==3?.05:.1)*owner.HP),1);
        // Original solo code can spawn without paying when HP<=cost. Refuse
        // that cooperative edge so repeated hits cannot generate free mucus.
        if(owner.HP<=cost)return false;
        PathFinder.buildDistanceMap(owner.pos,BArray.not(level.solid,null),4);
        ArrayList<Integer> cells=new ArrayList<>();
        for(int cell=0;cell<level.length();cell++){
            if(PathFinder.distance[cell]==Integer.MAX_VALUE||!level.insideMap(cell)||level.solid[cell]
                    ||!level.passable[cell]||level.pit[cell]||Actor.findChar(cell)!=null
                    ||level.map[cell]==Terrain.EMPTY_SP||level.map[cell]==Terrain.WELL
                    ||level.map[cell]==Terrain.SECRET_TRAP||level.map[cell]==Terrain.TRAP
                    ||level.traps.get(cell)!=null||level.plants.get(cell)!=null||level.getTransition(cell)!=null)continue;
            cells.add(cell);
        }
        // Native reachable radius four and equiprobable valid cell. Do not
        // trigger unrelated unreviewed plants/wells/stairs with a spawn.
        if(cells.isEmpty())return false;
        SlimeMucus mucus=new SlimeMucus();
        mucus.coopOwnerId=owner.id();
        mucus.pos=Random.element(cells);
        Buff.affect(owner,Talent.SlimeMucusCooldown.class,30f);
        owner.HP-=cost; // original direct nonlethal split HP cost, not damage stats
        GameScene.add(mucus,1f);
        level.occupyCell(mucus);
        if(mucus.isAlive())level.pressCell(mucus.pos);
        return true;
    }

    /** Exact visible in-range actor, one owner, one physical removal. */
    public boolean canAbsorbForCoop(Hero owner){
        CoopParty party=CoopParty.active();
        Level level=Dungeon.level;
        return party!=null&&level!=null&&waterSlime(owner)&&summonOwner()==owner
                &&!party.incapacitated(owner)&&owner.isAlive()&&Dungeon.branch==0
                &&owner.paralysed==0&&isAlive()&&level.mobs.contains(this)
                &&Actor.findCharById(id())==this&&level.insideMap(pos)&&level.adjacent(pos,owner.pos)
                &&owner.fieldOfView!=null&&pos<owner.fieldOfView.length&&owner.fieldOfView[pos];
    }

    public boolean absorbForCoop(Hero owner){
        if(!Actor.isCurrentActor(owner)||!canAbsorbForCoop(owner))return false;
        int amount=(int)(owner.HT*Math.min(.1+.025*owner.pointsInTalent(Talent.WATER_REVIVAL),.15));
        dieWithoutRewards(null);
        owner.heal(amount);
        owner.commitCoopInstantAction();
        return true;
    }

    @Override public void storeInBundle(Bundle b){
        super.storeInBundle(b);
        if(coopOwnerId>0)b.put("coop_mucus_owner",coopOwnerId);
    }
    @Override public void restoreFromBundle(Bundle b){
        super.restoreFromBundle(b);
        coopOwnerId=b.getInt("coop_mucus_owner");
    }

    @Override public void die(Object cause){
        if(CoopParty.active()!=null)dieWithoutRewards(cause);
        else super.die(cause);
    }

    {

        HP = HT = 10;
        spriteClass = SlimeMucusSprite.class;

        alignment = Alignment.ALLY;

        properties.add(Property.IMMOVABLE);

        viewDistance = 2;
        immunities.add( Sleep.class );
        immunities.add( Terror.class );
        immunities.add( Dread.class );
        immunities.add( Vertigo.class );
        immunities.add( AllyBuff.class );
    }
    @Override
    public int drRoll() {
        int dr = super.drRoll();
        Char owner=CoopParty.active()==null?hero:summonOwner();
        if (owner != null){
            return dr + owner.drRoll()/2;
        } else {
            return dr;
        }
    }
    @Override
    protected boolean act() {
        damage(1,this);

        if(HP<1){
            if(CoopParty.active()!=null)return true; // damage already removed this native actor
            die(null);
            sprite.die();
        }
        return super.act();
    }

    @Override
    public int defenseSkill(Char enemy) {
        return 0;
    }

    @Override
    protected boolean canAttack( Char enemy ) {
        return false;
    }
    /*
    @Override
    public CharSprite sprite() {
        SlimeMucusSprite sprite = (SlimeMucusSprite) super.sprite();
        sprite.linkVisuals(this);
        return sprite;
    }
    @Override
    public void updateSpriteState() {
        super.updateSpriteState();
        sprite.place(pos);
    }

     */

    @Override
    public boolean canInteract(Char ch) {
        return CoopParty.active()==null||ch instanceof Hero&&canAbsorbForCoop((Hero)ch);
    }

    @Override
    public boolean interact( Char ch ) {
        if(CoopParty.active()!=null)return false; // private explicit SLIME_ABSORB, not generic swap
        if (ch != hero){
            return super.interact(ch);
        }
        Hero visitor = hero;
        Level level = Dungeon.level;
        if (!canAbsorb(visitor, level)) return false;
        GameScene.showOnRenderThread(() -> {
            if (!canAbsorb(visitor, level)) return null;
            return new WndOptions(sprite(),
                    Messages.get(SlimeMucus.class, "absorb_title"),
                    Messages.get(SlimeMucus.class, "absorb_body"),
                    Messages.get(SlimeMucus.class, "absorb_confirm"),
                    Messages.get(SlimeMucus.class, "absorb_cancel")) {
                {
                    optionControlId(0, "quest.slime-mucus.absorb");
                    optionControlId(1, "quest.slime-mucus.decline");
                }

                @Override protected boolean optionCurrent(int index) {
                    return index != 0 || canAbsorb(visitor, level);
                }

                @Override protected void onSelect(int index) {
                    if (index != 0) return;
                    die(null);
                    sprite.die();
                    visitor.heal((int)(visitor.HT * Math.min(0.1 + 0.025 * visitor.pointsInTalent(Talent.WATER_REVIVAL), 0.15)));
                }
            };
        });
        return true;
    }
    private boolean canAbsorb(Hero visitor, Level level) {
        return Dungeon.level == level && hero == visitor && visitor.isAlive()
                && isAlive() && level.mobs.contains(this) && level.distance(pos, visitor.pos) <= 1;
    }

}
