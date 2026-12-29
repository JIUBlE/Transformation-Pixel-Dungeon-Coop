package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;


import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;


public class DarkHook extends Buff implements ActionIndicator.Action{

    {
        revivePersists = true;
    }
    public boolean usesTargeting;

    public float energy;
    public int cooldown; //currently unused, abilities had cooldowns prior to v2.5


    @Override
    public boolean act() {
        if(CoopParty.active()==null&&target.buff(Talent.DarkHookCooldown.class)!=null){
            ActionIndicator.clearAction(this);
        }else if(CoopParty.active()==null){
            ActionIndicator.setAction(this);
            BuffIndicator.refreshHero();
        }

        spend(TICK);
        return true;
    }

    @Override
    public void detach() {
        super.detach();
        if(CoopParty.active()==null)ActionIndicator.clearAction(this);
    }

    @Override
    public int icon() {
        return BuffIndicator.DARK_HOOK;
    }
    /*
    @Override
    public void tintIcon(Image icon) {
        icon.hardlight(0.33f, 0.33f, 1f);
    }

     */


    @Override
    public String actionName() {
        return Messages.get(this, "action_name");
    }

    @Override
    public int actionIcon() {
        return HeroIcon.DARK_HOOK;
    }

    @Override
    public int indicatorColor() {
        return 0x444444;
    }
    @Override
    public void doAction() {
        if(CoopParty.active()==null)GameScene.selectCell(caster);
    }

    @Override
    public boolean usable() {
        return target != null && target.buff(Talent.DarkHookCooldown.class) == null;
    }

    public static boolean readyForCoop(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&party.mayGroundThrow(owner)&&owner.heroClass==HeroClass.SLIMEGIRL
                &&owner.subClass==HeroSubClass.DARKSLIME&&owner.isAlive()&&!party.incapacitated(owner)
                &&owner.paralysed==0&&Dungeon.branch==0&&!WarCommander.protects(owner)
                &&owner.buff(DarkHook.class)!=null&&owner.buff(Talent.DarkHookCooldown.class)==null;
    }

    private static final class Pull {
        final Ballistica path;
        final Char target;
        final int destination;
        Pull(Ballistica path,Char target,int destination){this.path=path;this.target=target;this.destination=destination;}
    }
    private static Pull plan(Hero owner,int cell){
        CoopParty party=CoopParty.active();Level floor=Dungeon.level;
        if(!readyForCoop(owner)||floor==null||!floor.insideMap(cell)||cell==owner.pos
                ||owner.fieldOfView==null||!owner.fieldOfView[cell]
                ||floor.distance(owner.pos,cell)>12)return null;
        Char enemy=Actor.findChar(cell);
        if(enemy==null||!enemy.isAlive()||party.incapacitated(enemy)||enemy.invisible>0
                ||!CoopParty.attackTarget(owner,enemy)||WarCommander.protects(enemy)||enemy.rejectsAttackDelivery(owner)
                ||enemy instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
                    &&!((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)enemy).isVisibleEnemyForHero()
                ||Char.hasProp(enemy,Char.Property.IMMOVABLE))return null;
        Ballistica chain=new Ballistica(owner.pos,cell,Ballistica.STOP_TARGET);
        // Retain the first legal native pull destination, rejecting unilateral
        // floor changes or a teammate landing onto unsafe terrain/traps.
        if(chain.collisionPos!=cell||chain.dist<1||chain.dist>256)return null;
        int best=-1;
        for(int i:chain.subPath(1,chain.dist)){
            if(!floor.solid[i]&&Actor.findChar(i)==null
                    &&(!Char.hasProp(enemy,Char.Property.LARGE)||floor.openSpace[i])){
                best=i;break;
            }
        }
        if(best<0||floor.pit[best])return null;
        // Dangerous landing callbacks must be audited for both victims, not
        // only a party hero. Do not let an enemy pull trigger unported effects.
        if(!floor.passable[best]||floor.getTransition(best)!=null
                ||floor.traps.get(best)!=null||floor.plants.get(best)!=null)return null;
        return new Pull(chain,enemy,best);
    }
    public static boolean canUseForCoop(Hero owner,int cell){return plan(owner,cell)!=null;}
    public static boolean useForCoop(Hero owner,int cell){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner))return false;
        Pull pull=plan(owner,cell);
        if(pull==null)return false;
        CoopParty party=CoopParty.active();
        Char enemy=pull.target;int previous=enemy.pos;
        Buff.affect(owner,Talent.DarkHookCooldown.class,65f);
        int rank=owner.pointsInTalent(Talent.DARK_LIQUID);
        Roots roots=Buff.affect(enemy,Roots.class,rank>=1?4f:2f);
        if(roots.target==enemy&&enemy.buff(Roots.class)==roots){
            // This receipt expires independently of unrelated subsequent roots.
            HookRoot receipt=Buff.affect(enemy,HookRoot.class);
            if(receipt.target==enemy)receipt.mark(owner,roots.cooldown());
        }
        if(rank>=2)Buff.affect(enemy,Ooze.class).setFrom(Ooze.DURATION,owner);
        enemy.pos=pull.destination;
        if(party.contains(enemy)){
            Hero moved=(Hero)enemy;
            party.onMove(moved,previous);moved.interrupt();
            party.noteFriendlyAction(owner,enemy);
        }
        Invisibility.dispelForActor(owner);
        int[] edges=new int[pull.path.dist*2];
        for(int i=0;i<pull.path.dist;i++){
            edges[2*i]=pull.path.path.get(i);edges[2*i+1]=pull.path.path.get(i+1);
        }
        party.recordWandTrace(owner,edges,0xFF55505F,new int[]{enemy.id(),previous,pull.destination});
        Dungeon.level.occupyCell(enemy);
        owner.spendFixedActionTime(0);
        return true;
    }

    public static final class HookRoot extends FlavourBuff {
        private int ownerId;
        void mark(Hero owner,float duration){timeToNow();spend(Math.max(0f,duration));ownerId=owner.id();}
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("hook_owner",ownerId);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);ownerId=b.getInt("hook_owner");}
        Hero owner(CoopParty party){
            for(Hero h:party.heroes())if(h.id()==ownerId)return h;
            return null;
        }
    }
    public static void onCoopRootedDeath(Char enemy,Object cause){
        CoopParty party=CoopParty.active();
        if(party==null||enemy.buff(Roots.class)==null)return;
        HookRoot receipt=enemy.buff(HookRoot.class);
        Hero owner=receipt==null?null:receipt.owner(party);
        if(owner==null){
            Char responsible=party.combatStats().originFor(enemy,cause);
            if(responsible instanceof Hero&&party.contains(responsible))owner=(Hero)responsible;
        }
        if(owner==null||owner.heroClass!=HeroClass.SLIMEGIRL||owner.subClass!=HeroSubClass.DARKSLIME
                ||owner.pointsInTalent(Talent.DARK_LIQUID)!=3||!owner.isAlive()||party.incapacitated(owner))return;
        Buff.affect(owner,Recharging.class,8);
        Buff.affect(owner,ArtifactRecharge.class).extend(5);
        Talent.DarkHookCooldown cd=owner.buff(Talent.DarkHookCooldown.class);
        if(cd!=null&&cause!=Chasm.class)cd.detach();
    }

    public CellSelector.Listener caster = new CellSelector.Listener(){

        @Override
        public void onSelect(Integer target) {
            if(target != null){
                Char ch = Actor.findChar(target);

                if (ch != null && (Dungeon.level.visited[target] || Dungeon.level.mapped[target])){
                    Ballistica chain = new Ballistica(Dungeon.hero.pos, target, Ballistica.STOP_TARGET);
                    final Hero hero = Dungeon.hero;
                    final Char enemy = ch;

                    if (enemy.properties().contains(Char.Property.IMMOVABLE)) {
                        GLog.w( Messages.get(DarkHook.class, "cant_pull") );
                        return;
                    }

                    if(Dungeon.level.distance(target,hero.pos)>12){
                        GLog.w(Messages.get(DarkHook.class, "more_distance"));
                        return;
                    }

                    int bestPos = -1;
                    for (int i : chain.subPath(1, chain.dist)){
                        //prefer to the earliest point on the path
                        if (!Dungeon.level.solid[i]
                                && Actor.findChar(i) == null
                                && (!Char.hasProp(enemy, Char.Property.LARGE) || Dungeon.level.openSpace[i])){
                            bestPos = i;
                            break;
                        }
                    }

                    if (bestPos == -1) {
                        GLog.i(Messages.get(DarkHook.class, "does_nothing"));
                        return;
                    }

                    final int pulledPos = bestPos;


                    hero.busy();
                    Sample.INSTANCE.play( Assets.Sounds.CHAINS );
                    hero.sprite.parent.add(new Chains(hero.sprite.center(),
                            enemy.sprite.center(),
                            Effects.Type.DARK_HOOK,
                            new Callback() {
                                public void call() {
                                    Actor.add(new Pushing(enemy, enemy.pos, pulledPos, new Callback() {
                                        public void call() {
                                            enemy.pos = pulledPos;

                                            Invisibility.dispel(hero);

                                            Dungeon.level.occupyCell(enemy);
                                            Dungeon.observe();
                                            GameScene.updateFog();
                                        }
                                    }));
                                    hero.next();
                                }
                            }));
                    Buff.affect(Dungeon.hero, Talent.DarkHookCooldown.class, 65f);
                    ActionIndicator.clearAction(hero.buff(DarkHook.class));
                    if (Dungeon.hero.pointsInTalent(Talent.DARK_LIQUID) >= 1){
                        Buff.affect(ch, Roots.class, 4f);
                    }else {
                        Buff.affect(ch, Roots.class, 2f);
                    }

                    if (Dungeon.hero.pointsInTalent(Talent.DARK_LIQUID) >= 2){
                        Buff.affect(ch, Ooze.class).set(Ooze.DURATION);
                    }
                }
            }
        }

        @Override
        public String prompt() {
            return Messages.get(EtherealChains.class, "prompt");
        }
    };

}
