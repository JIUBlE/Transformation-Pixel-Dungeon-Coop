package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.HoneyComb;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AttackDrone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AuxiliaryDrone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EnergyParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;

import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.InventoryScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfLullaby;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DronesSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndNinjaAbilities;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;

public class InstructionTool extends Artifact {
    public static final int MAX_DRONES = 10;

    {
        image = ItemSpriteSheet.ARTIFACT_TOOL;
        defaultAction = AC_MAKE;
        levelCap = 10;
        charge = Math.min(level()+3, 10);
        partialCharge = 0;
        chargeCap = Math.min(level()+3, 10);
        unique = true;
        bones = false;

    }
    private final ArrayList<Class> scrolls = new ArrayList<>();

    /** Silent, one-time initialization of a fresh vault reward. */
    public void initializeVaultMirror(Hero owner) {
        chargeCap = Math.min(level() + 3, 10);
        charge = chargeCap;
        partialCharge = 0;
        scrolls.clear();
        scroll = null;
        if (owner.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.DM400) return;
        Class[] pool;
        if (owner.subClass == HeroSubClass.AT400) {
            pool = new Class[]{ScrollOfRemoveCurse.class, ScrollOfRecharging.class, ScrollOfLullaby.class,
                    ScrollOfRage.class, ScrollOfTerror.class, ScrollOfTransmutation.class};
        } else if (owner.subClass == HeroSubClass.AU400) {
            pool = new Class[]{ScrollOfIdentify.class, ScrollOfMirrorImage.class, ScrollOfMagicMapping.class,
                    ScrollOfRetribution.class, ScrollOfTeleportation.class, ScrollOfTransmutation.class};
        } else return;
        ArrayList<Class> available = new ArrayList<>(java.util.Arrays.asList(pool));
        for (int i = 0; i < 3; i++) scrolls.add(available.remove(Random.Int(available.size())));
    }

    private Class scroll;
    public static final String AC_MAKE = "make";
    public static final String AC_ENTER = "enter";

    public Drone curdrone = null;

    public static final String AC_GUIDE = "guide";
    @Override
    public ArrayList<String> actions(Hero hero ) {
        ArrayList<String> actions = super.actions( hero );
        if ((isEquipped( hero ) || hero.hasTalent(Talent.QUICK_TOOL))
                && !visiblyCursed() && hero.buff(MagicImmune.class) == null) {
            actions.add(AC_MAKE);
            actions.add(AC_ENTER);
            //actions.add(AC_GUIDE);
        }
        return actions;
    }

    @Override
    public void execute( Hero hero, String action ) {

        super.execute(hero, action);

        if (hero.buff(MagicImmune.class) != null) return;


        if (action.equals(AC_MAKE)) {
            if (!isEquipped(hero) && !hero.hasTalent(Talent.QUICK_TOOL)){
                GLog.i( Messages.get(Artifact.class, "need_to_equip") );
                return;
            }else if (cursed) {
                GLog.i( Messages.get(this, "cursed") );
                return;
            }
            ArrayList<Drone> drone = getDroneAlly();
            if (reachedMaxDrones()){
                GLog.w( Messages.get(InstructionTool.class, "max_drone") );
                return;
            }
            int activeCount = drone == null ? 0 : drone.size();
            int chargeUse = Talent.productionDroneChargeCost(activeCount,
                    hero.pointsInTalent(Talent.PRODUCTION_MANUFACTURING));
            if (charge < chargeUse) {
                GLog.w( Messages.get(InstructionTool.class, "more_drone") );
                return;
            } else {
                if(scrolls.isEmpty()){
                    createDrone(chargeUse,null);
                }else{
                    ArrayList<String> Dronestext = new ArrayList<String>();
                    for(Class s:scrolls){
                        Dronestext.add(Messages.titleCase(Messages.get(types.get(s), "name")));
                    }
                    GameScene.show(new WndOptions(Messages.get(InstructionTool.class, "create"),
                            Messages.get(InstructionTool.class, "create2"),
                            Dronestext){
                        @Override
                        protected void onSelect(int index) {
                            ArrayList<Drone> drone = getDroneAlly();
                            int count = drone == null ? 0 : drone.size();
                            createDrone(Talent.productionDroneChargeCost(count,
                                    hero.pointsInTalent(Talent.PRODUCTION_MANUFACTURING)), scrolls.get(index));

                        }
                    });
                }
            }
        }else if(action.equals(AC_ENTER)){
            if (!isEquipped(hero) && !hero.hasTalent(Talent.QUICK_TOOL)){
                GLog.i( Messages.get(Artifact.class, "need_to_equip") );
                return;
            }else if (cursed) {
                GLog.i( Messages.get(this, "cursed") );
                return;
            }
            GameScene.selectItem(itemSelector);
        }
    }

    public CellSelector.Listener selectDrone = new CellSelector.Listener(){

        @Override
        public void onSelect(Integer cell) {
            if (cell == null) return;
            Drone d = getDrone(cell);
            if(d!=null){
                curdrone = d;

            }else{
                GLog.w( Messages.get(InstructionTool.class, "no_drone") );
                return;
            }

        }

        @Override
        public String prompt() {
            return  "\"" + Messages.get(InstructionTool.class, "selectdrone") + "\"";
        }
    };

    public CellSelector.Listener droneDirector = new CellSelector.Listener(){
        @Override
        public void onSelect(Integer cell) {
            if (cell == null) return;
            ArrayList<Drone> drone = getDroneAlly();
            if(drone !=null){
                for(Drone d:drone){
                    d.directTocell(cell);
                }
            }
            Sample.INSTANCE.play( Assets.Sounds.INTERCOM,1f );
            return;
        }
        @Override
        public String prompt() {
            return  Messages.get(InstructionTool.class, "direct_prompt");
        }
    };

    public CellSelector.Listener dronerecharge = new CellSelector.Listener(){
        @Override
        public void onSelect(Integer cell) {
            if (cell == null) return;
            Char drone = Actor.findChar(cell);
            if(drone!=null && drone instanceof InstructionTool.Drone){
                if (hero != null && hero.subClass.is(HeroSubClass.AU400)
                        && hero.hasTalent(Talent.FAST_ESCAPE)
                        && hero.buff(Talent.FastEscapeCooldown.class) == null
                        && tryFastEscape(hero, (Drone) drone)) {
                    Buff.affect(hero, Talent.FastEscapeCooldown.class,
                            Talent.fastEscapeCooldown(hero.pointsInTalent(Talent.FAST_ESCAPE)));
                }
                if(drone.HP>drone.HT*4/5){
                    InstructionTool.this.charging(1);
                    updateQuickslot();
                }
                Sample.INSTANCE.play( Assets.Sounds.RECYCLE,1f );
                hero.sprite.emitter().burst(EnergyParticle.FACTORY, 10);
                drone.destroy();
                drone.sprite.die();
            }else{
                GLog.w( Messages.get(InstructionTool.class, "huishou_cancel") );
            }
            return;
        }
        @Override
        public String prompt() {
            return  Messages.get(InstructionTool.class, "direct_prompt3");
        }
    };

    private boolean tryFastEscape(Hero owner, Drone drone) {
        int targetPos = drone.pos;
        if (!(drone instanceof AuxiliaryDrone) || Dungeon.level == null
                || !Dungeon.level.insideMap(targetPos) || targetPos == owner.pos
                || (!Dungeon.level.passable[targetPos] && !Dungeon.level.avoid[targetPos])
                || Actor.findChar(targetPos) != drone) {
            return false;
        }
        int oldPos = owner.pos;
        drone.pos = oldPos;
        ScrollOfTeleportation.appear(owner, targetPos);
        Dungeon.observe();
        GameScene.updateFog();
        return owner.pos == targetPos;
    }

    // Stable private blueprint ids; unreviewed Bomb/Chaos models stay unavailable.
    // Stable protocol model IDs: the existing attack models are 1..5.
    private static final Class<?>[] COOP_BLUEPRINTS={ScrollOfRemoveCurse.class,ScrollOfRecharging.class,
            ScrollOfLullaby.class,ScrollOfRage.class,ScrollOfTerror.class,
            ScrollOfIdentify.class,ScrollOfMirrorImage.class,ScrollOfTeleportation.class,ScrollOfMagicMapping.class};
    public static int coopBlueprintId(Class<?> scrollType){
        for(int i=0;i<COOP_BLUEPRINTS.length;i++)if(COOP_BLUEPRINTS[i]==scrollType)return i+1;
        return 0;
    }
    public int coopBlueprintMask(){
        int mask=0;
        for(Class<?> program:scrolls){int id=coopBlueprintId(program);if(id==0)return -1;mask|=1<<(id-1);}
        return mask;
    }
    private static Drone coopModel(int id){
        switch(id){
            case 0:return new Drone();
            case 1:return new AttackDrone.FlashDrone();
            case 2:return new AttackDrone.LaserDrone();
            case 3:return new AttackDrone.AnesthesiaDrone();
            case 4:return new AttackDrone.RaidDrone();
            case 5:return new AttackDrone.ShockDrone();
            case 6:return new AuxiliaryDrone.ScoutDrone();
            case 7:return new AuxiliaryDrone.MirrorDrone();
            case 8:return new AuxiliaryDrone.ProtectDrone();
            case 9:return new AuxiliaryDrone.EscortDrone();
            default:throw new IllegalArgumentException("Unsupported native drone blueprint");
        }
    }
    public static boolean supportedCoopDrone(Char drone){
        Class<?> type=drone.getClass();
        return type==Drone.class||type==AttackDrone.FlashDrone.class||type==AttackDrone.LaserDrone.class
                ||type==AttackDrone.AnesthesiaDrone.class||type==AttackDrone.RaidDrone.class||type==AttackDrone.ShockDrone.class
                ||type==AuxiliaryDrone.ScoutDrone.class||type==AuxiliaryDrone.MirrorDrone.class
                ||type==AuxiliaryDrone.ProtectDrone.class||type==AuxiliaryDrone.EscortDrone.class;
    }
    // Original manufacture/control with only individually reviewed native models.
    public boolean coopToolAllowed(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&Dungeon.branch==0&&Dungeon.level!=null
                &&party.contains(owner)&&!party.incapacitated(owner)&&owner.isAlive()
                &&party.ownerOf(this)==owner&&!owner.belongings.lostInventory()
                &&(isEquipped(owner)||owner.hasTalent(Talent.QUICK_TOOL)&&owner.belongings.backpack.contains(this))
                &&passiveBuff!=null&&passiveBuff.target==owner
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot()&&isIdentified()&&!cursed
                &&owner.paralysed==0&&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                &&owner.buff(MagicImmune.class)==null&&coopBlueprintMask()>=0;
    }

    public int coopCharge(){return charge;}
    public int coopCap(){return chargeCap;}

    public static ArrayList<Drone> coopDrones(Hero owner){
        ArrayList<Drone> result=new ArrayList<>();
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||Dungeon.level==null)return result;
        for(Mob mob:Dungeon.level.mobs)
            if(supportedCoopDrone(mob)&&mob.isAlive()&&((Drone)mob).summonOwner()==owner
                    &&Actor.findById(mob.id())==mob)result.add((Drone)mob);
        // The iteration order must not affect random choices or command receipts.
        result.sort(java.util.Comparator.comparingInt(Actor::id));
        return result;
    }
    public int coopProductionCost(Hero owner){
        return Talent.productionDroneChargeCost(coopDrones(owner).size(),owner.pointsInTalent(Talent.PRODUCTION_MANUFACTURING));
    }

    public static boolean safeDroneCell(Level level,int cell){
        return level!=null&&level.insideMap(cell)&&level.passable[cell]&&!level.pit[cell]&&!level.solid[cell]
                &&level.getTransition(cell)==null&&level.traps.get(cell)==null&&level.plants.get(cell)==null
                &&Actor.findChar(cell)==null;
    }

    private ArrayList<Integer> coopSpawnCells(Hero owner){
        ArrayList<Integer> result=new ArrayList<>();
        if(owner==null||Dungeon.level==null)return result;
        for(int offset:PathFinder.NEIGHBOURS8){
            int cell=owner.pos+offset;
            if(safeDroneCell(Dungeon.level,cell)&&owner.fieldOfView!=null&&owner.fieldOfView[cell])
                result.add(cell);
        }
        return result;
    }

    public boolean coopMakeAllowed(Hero owner){
        return coopToolAllowed(owner)&&!reachedMaxDrones()&&charge>=coopProductionCost(owner)
                &&!coopSpawnCells(owner).isEmpty();
    }

    public boolean canMakeForCoop(Hero owner,int model){
        int mask=coopBlueprintMask();
        return coopMakeAllowed(owner)&&(mask==0?model==0:model>=1&&model<=COOP_BLUEPRINTS.length&&(mask&(1<<(model-1)))!=0);
    }
    public boolean makeForCoop(Hero owner){return makeForCoop(owner,0);}
    public boolean makeForCoop(Hero owner,int model){
        if(!Actor.isCurrentActor(owner)||!canMakeForCoop(owner,model))return false;
        int cost=coopProductionCost(owner);
        ArrayList<Integer> cells=coopSpawnCells(owner);
        int destination=Random.element(cells);
        Drone drone=coopModel(model);
        drone.initializeCoopOwner(owner);
        drone.pos=destination;
        drone.followHero();
        Dungeon.level.mobs.add(drone);
        Actor.addDelayed(drone,Actor.TICK);
        charge-=cost;
        Talent.onArtifactUsed(owner);
        Invisibility.dispel(owner);
        updateQuickslot();
        owner.spendAndNext(Actor.TICK);
        return true;
    }

    public boolean coopCommandAllowed(Hero owner){
        return coopToolAllowed(owner)&&!coopDrones(owner).isEmpty();
    }

    public boolean canGuideForCoop(Hero owner,int cell){
        if(!coopCommandAllowed(owner)||!Dungeon.level.insideMap(cell)
                ||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char target=Actor.findChar(cell);
        // No hostile orders against another authenticated player, regardless
        // of the room's optional player-vs-player setting.
        if(target==owner)return true;
        if(target!=null)return target.isAlive()&&target.invisible==0
                &&(target.alignment==Char.Alignment.ENEMY||target.alignment==Char.Alignment.ALLY)
                &&!(target instanceof Hero);
        return Dungeon.level.passable[cell]&&!Dungeon.level.pit[cell]&&!Dungeon.level.solid[cell]
                &&Dungeon.level.getTransition(cell)==null&&Dungeon.level.traps.get(cell)==null;
    }

    public boolean guideForCoop(Hero owner,int cell){
        if(!Actor.isCurrentActor(owner)||!canGuideForCoop(owner,cell))return false;
        for(Drone drone:coopDrones(owner))drone.directTocell(cell);
        owner.commitCoopInstantAction();
        return true;
    }

    private Drone coopRecycleTarget(Hero owner,int actorId){
        if(!coopCommandAllowed(owner)||actorId<=0)return null;
        Actor actor=Actor.findById(actorId);
        if(!(actor instanceof Drone)||!supportedCoopDrone((Drone)actor))return null;
        Drone drone=(Drone)actor;
        return drone.isAlive()&&drone.summonOwner()==owner&&Dungeon.level.mobs.contains(drone)
                &&Actor.findChar(drone.pos)==drone&&drone.invisible==0
                &&owner.fieldOfView!=null&&owner.fieldOfView[drone.pos]?drone:null;
    }
    public boolean canRecycleForCoop(Hero owner,int actorId){return coopRecycleTarget(owner,actorId)!=null;}
    public boolean recycleForCoop(Hero owner,int actorId){
        if(!Actor.isCurrentActor(owner))return false;
        Drone drone=coopRecycleTarget(owner,actorId);
        if(drone==null)return false;
        if(drone.HP>drone.HT*4/5)charging(1);
        // Native recycle does not perform enemy death rewards or trigger a death talent.
        drone.destroy();
        updateQuickslot();
        owner.commitCoopInstantAction();
        return true;
    }

    public boolean coopUpgradeAllowed(Hero owner){return coopToolAllowed(owner)&&trueLevel()<10;}
    private static boolean programOwner(Hero owner){
        return owner!=null&&owner.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.DM400
                &&(owner.subClass==HeroSubClass.AT400||owner.subClass==HeroSubClass.AU400);
    }
    private static boolean programOwner(Hero owner,Class<?> scroll){
        int model=coopBlueprintId(scroll);
        return programOwner(owner)&&(owner.subClass==HeroSubClass.AT400?model>=1&&model<=5:model>=6&&model<=9);
    }
    public boolean coopProgramAllowed(Hero owner){
        if(!coopToolAllowed(owner)||!programOwner(owner))return false;
        Level level=Dungeon.level;
        for(Drone d:coopDrones(owner))if(d.getClass()==Drone.class){
            int pos=d.pos;
            // Both actors fly; the original programming replaces a live base
            // drone at its current cell without stepping onto a new trap.
            if(!level.insideMap(pos)||level.solid[pos]||Actor.findChar(pos)!=d)return false;
        }
        return true;
    }
    public static boolean coopUpgradeScroll(Hero owner,Item item){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&item!=null&&party.ownerOf(item)==owner&&!owner.belongings.lostInventory()
                &&(item.getClass()==ScrollOfUpgrade.class||programOwner(owner,item.getClass()))
                &&item.isIdentified()&&item.quantity()>0
                &&owner.belongings.backpack.contains(item)&&item.whaleOwner()==0&&!item.isExtractionRaidLoot();
    }
    public boolean canUpgradeForCoop(Hero owner,Item item){
        return coopUpgradeScroll(owner,item)&&(item.getClass()==ScrollOfUpgrade.class?coopUpgradeAllowed(owner):coopProgramAllowed(owner));
    }
    public boolean upgradeForCoop(Hero owner,Item item){
        if(!Actor.isCurrentActor(owner)||!canUpgradeForCoop(owner,item))return false;
        if(item.detach(owner.belongings.backpack)==null)return false;
        if(item.getClass()==ScrollOfUpgrade.class){
            // Same physical ScrollOfUpgrade, two original tool upgrades.
            upgrade();upgrade();
            Catalog.countUses(InstructionTool.class,2);
            Talent.onScrollUsed(owner,owner.pos,2,item.getClass());
        }else{
            // Native programming consumes one identified scroll and replaces only
            // existing base drones. No rewards, charge cost, peer replacement or extra turn.
            int model=coopBlueprintId(item.getClass());
            scroll=item.getClass();
            if(!scrolls.contains(scroll))scrolls.add(scroll);
            for(Drone old:coopDrones(owner))if(old.getClass()==Drone.class){
                int cell=old.pos;
                old.destroy();
                Drone next=coopModel(model);next.initializeCoopOwner(owner);next.pos=cell;next.followHero();
                Dungeon.level.mobs.add(next);Actor.addDelayed(next,Actor.TICK);
            }
            Talent.onScrollUsed(owner,owner.pos,1,item.getClass());
        }
        if(owner.hasTalent(Talent.RECOVER_CHARGE))charging(owner.pointsInTalent(Talent.RECOVER_CHARGE));
        owner.spendAndNext(Actor.TICK);
        updateQuickslot();
        return true;
    }

    public static int droneCount(){
        int count = 0;
        for (Char ch : Actor.chars()){
            if (ch instanceof Drone){
                count++;
            }
        }
        return count;
    }

    public static boolean reachedMaxDrones(){
        return droneCount() >= MAX_DRONES;
    }

    public Mob createDrone(int chargeUse,Class s){
        if(CoopParty.active()!=null)return null; // use authenticated owner-specific manufacture only
        if (reachedMaxDrones()){
            GLog.w(Messages.get(InstructionTool.class, "max_drone"));
            return null;
        }
        if (chargeUse > charge) {
            GLog.w(Messages.get(InstructionTool.class, "more_drone"));
            return null;
        }
        ArrayList<Integer> respawnPoints = new ArrayList<>();
        Mob mob1 = null;
        for (int i = 0; i < PathFinder.NEIGHBOURS9.length; i++) {
            int p = hero.pos + PathFinder.NEIGHBOURS9[i];
            if (Actor.findChar( p ) == null && !Dungeon.level.solid[p]) {
                respawnPoints.add( p );
            }
        }
        if(respawnPoints.isEmpty()){
            GLog.w(Messages.get(InstructionTool.class,"less"));
            return mob1;
        }
        charge-=chargeUse;
        Talent.onArtifactUsed(hero);
        //GLog.w(Messages.get(InstructionTool.class,"usecharge",chargeUse-1,chargeUse));
        int spawned = 0;
        int maxSpawned=1;
        while (spawned < maxSpawned && respawnPoints.size() > 0) {
            int index = Random.index( respawnPoints );
            Mob mob = null;
            if(s==null){
                mob = new Drone();
            }else{
                if(types.containsKey(s)){
                    mob = Reflection.newInstance(types.get(s));
                }else{
                    mob = new Drone();
                }
            }
            GameScene.add(mob);
            mob1 =mob;
            Drone.appear( mob, respawnPoints.get( index ) );
            respawnPoints.remove( index );
            spawned++;
        }




        Invisibility.dispel();
        hero.spendAndNext(Actor.TICK);

        return mob1;
    }



    public void createDrone(int chargeUse,int pos){
        if(CoopParty.active()!=null)return;

        Mob mob = null;
        if(scroll==null){

        }else{
            if(types.containsKey(scroll)){
                mob = Reflection.newInstance(types.get(scroll));
            }else{
                mob = new Drone();
            }
        }
        GameScene.add(mob);
        Drone.appear( mob, pos);
    }

    public static ArrayList<Drone> getDroneAlly(){
        ArrayList<Drone> drone = new ArrayList<Drone>();
        for (Char ch : Actor.chars()){
            if(ch instanceof Drone){
                drone.add((Drone) ch);
            }
        }
        if(drone.isEmpty()){
            return null;
        }else{
            return drone;
        }
    }

    public static Drone getDrone(int pos){
        Char c=Actor.findChar(pos);
        if(c!=null && c instanceof Drone){
            return (Drone)c;
        }else{
            return null;
        }
    }

    private static final String SCROLLS =   "scrolls";

    private static final String SCROLL =   "scroll";

    // Keep the native item-bound recharge actor's identity and exact deadline
    // when a co-op room is restored. Char's generic buff decoder cannot create
    // this non-static artifact-bound buff, and a new actor would desync the schedule.
    private transient Bundle coopRechargeState;
    // Detach removes the native item-bound buff from its owner and registry,
    // but does not clear Buff.target. Never save a detached recharge actor.
    private boolean rechargeAttached(){
        return passiveBuff!=null&&passiveBuff.target!=null&&passiveBuff.target.buffs().contains(passiveBuff);
    }

    @Override
    public void activate(Char ch){
        if(CoopParty.active()!=null){
            if(rechargeAttached()&&passiveBuff.target==ch)return;
            if(passiveBuff!=null&&!rechargeAttached())passiveBuff=null;
            // Older checkpoints could contain a detached actor on a lost item.
            // Actual live re-equip/recovery must create its new native actor.
            if(Actor.isCurrentActor(ch))coopRechargeState=null;
        }
        if(coopRechargeState!=null){
            if(passiveBuff!=null)throw new IllegalStateException("Duplicate native recharge actor");
            passiveBuff=passiveBuff();
            // Restore only while decoding detached owners, retaining the
            // saved native deadline after ArtifactBuff's attach delay.
            if(Actor.chars().contains(ch))throw new IllegalStateException("Saved recharge cannot attach to a live registered actor");
            if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore native recharge actor");
            passiveBuff.restoreFromBundle(coopRechargeState);
            coopRechargeState=null;
        }else super.activate(ch);
    }

    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle(bundle);
        if(CoopParty.active()!=null&&rechargeAttached()){
            if(Actor.findById(passiveBuff.id())!=passiveBuff)
                throw new IllegalStateException("Attached native recharge actor is not registered");
            Bundle recharge=new Bundle();passiveBuff.storeInBundle(recharge);bundle.put("coop_recharge",recharge);
        }
        if(CoopParty.active()!=null){
            bundle.put("coop_tool_cooldown",cooldown);
            bundle.put("coop_tool_cap",chargeCap);
        }
        bundle.put( SCROLLS, scrolls.toArray(new Class[scrolls.size()]) );
        bundle.put( SCROLL, scroll );

    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle(bundle);
        if(bundle.contains("coop_recharge"))coopRechargeState=bundle.getBundle("coop_recharge");
        if(bundle.contains("coop_tool_cooldown"))cooldown=bundle.getInt("coop_tool_cooldown");
        if(bundle.contains("coop_tool_cap")){
            // A native vault tool may have a different cap from ordinary
            // upgrades. Keep the exact original capacity and current charge.
            int savedCap=bundle.getInt("coop_tool_cap"),savedCharge=bundle.getInt("charge");
            if(savedCap<3||savedCap>10||savedCharge<0||savedCharge>savedCap
                    ||!Float.isFinite(partialCharge)||partialCharge<0)
                throw new IllegalArgumentException("Invalid native tool meter");
            chargeCap=savedCap;charge=savedCharge;
        }
        scrolls.clear();
        if (bundle.contains(SCROLLS) && bundle.getClassArray(SCROLLS) != null) {
            for (Class<?> scroll : bundle.getClassArray(SCROLLS)) {
                if (scroll != null) scrolls.add(scroll);
            }
        }
        scroll = bundle.getClass(SCROLL);

    }

    public void charging(float amount){
        partialCharge += amount;
        while (partialCharge >= 1f && charge < chargeCap) {
            charge++;
            partialCharge -= 1f;
        }
        if (charge >= chargeCap) {
            partialCharge = 0;
        }
        updateQuickslot();
    }

    public void gainKillCharge(float amount, float overflowMultiplier) {
        Hero beneficiary=CoopParty.active()==null?Dungeon.hero:CoopParty.active().ownerOf(this);
        if (amount <= 0 || beneficiary == null) return;

        float capacity = Math.max(0, chargeCap - charge - partialCharge);
        float applied = Math.min(amount, capacity);
        partialCharge += applied;
        float overflow = amount - applied;
        int oldCharge = charge;
        while (partialCharge >= 1f && charge < chargeCap) {
            charge++;
            partialCharge -= 1f;
        }
        if (charge >= chargeCap) {
            overflow += partialCharge;
            partialCharge = 0;
        }
        if (overflow > 0) {
            beneficiary.heal((int) Math.ceil(overflow * overflowMultiplier));
        }
        if (charge > oldCharge && beneficiary.sprite != null) {
            beneficiary.sprite.centerEmitter().burst(EnergyParticle.FACTORY, 10);
        }
        updateQuickslot();
    }



    @Override
    protected ArtifactBuff passiveBuff() {
        return new toolRecharge();
    }

    @Override
    public void charge(Hero target, float amount) {
        if(CoopParty.active()!=null&&(target==null||CoopParty.active().ownerOf(this)!=target
                ||!isEquipped(target)&&!target.hasTalent(Talent.QUICK_TOOL)
                ||target.belongings.lostInventory()||!Float.isFinite(amount)||amount<=0))return;
        if (cursed || target.buff(MagicImmune.class) != null) return;

        if (charge < chargeCap){
            if (!isEquipped(target)) amount *= 0.75f*target.pointsInTalent(Talent.QUICK_TOOL)/3f;
            partialCharge += 0.2f*amount;
            if (partialCharge >= 1) {
                charge += (int)partialCharge;
                partialCharge -=(int)partialCharge;;
                if(CoopParty.active()!=null&&charge>=chargeCap){charge=chargeCap;partialCharge=0;}
            }
            updateQuickslot();
        }
    }
    private boolean backpackRechargeRank(Hero owner){
        // A temporary talent seal or challenge may suppress effective points,
        // but must not destroy the item-bound native actor's identity.
        return CoopParty.active()==null?owner.hasTalent(Talent.QUICK_TOOL):owner.rawTalentPoints(Talent.QUICK_TOOL)>0;
    }

    @Override
    public boolean doUnequip(Hero hero, boolean collect, boolean single) {
        if (super.doUnequip(hero, collect, single)){
            if (!collect || !backpackRechargeRank(hero)){
                if (activeBuff != null){
                    activeBuff.detach();
                    activeBuff = null;
                }
            } else if(CoopParty.active()==null||hero.belongings.backpack.contains(this)){
                activate(hero);
            }

            return true;
        } else
            return false;
    }
    @Override
    public boolean collect( Bag container ) {
        if (super.collect(container)){
            if (container.owner instanceof Hero
                    && passiveBuff == null
                    && (coopRechargeState!=null||backpackRechargeRank((Hero) container.owner))){
                Hero owner=(Hero)container.owner;
                // Native Bag decoding precedes attaching the cooperative
                // party. An unselected lost artifact must stay dormant.
                boolean cooperativeInventory=CoopParty.active()!=null
                        ||container.isLoading()&&com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime.isAuthorityRuntime();
                if((!cooperativeInventory||!owner.belongings.lostInventory()||keptThroughLostInventory(owner))
                        &&(CoopParty.active()==null||owner.belongings.backpack.contains(this)))activate(owner);
            }
            return true;
        } else{
            return false;
        }
    }



    /** A physical transfer must detach the original owner's recharge actor. */
    @Override protected void onDetach(){
        super.onDetach();
        if(CoopParty.active()!=null&&passiveBuff!=null){
            passiveBuff.detach();passiveBuff=null;
        }
    }

    public class toolRecharge extends ArtifactBuff implements ActionIndicator.Action {
        @Override
        public boolean attachTo(Char target) {
            if (super.attachTo(target)) {
                ActionIndicator.setAction(this);
                return true;
            } else {
                return false;
            }
        }

        @Override
        public boolean act() {
            Hero owner=CoopParty.active()==null?hero:target instanceof Hero?(Hero)target:null;
            if(CoopParty.active()!=null){
                boolean equipped=owner!=null&&(owner.belongings.artifact==InstructionTool.this||owner.belongings.misc==InstructionTool.this);
                if(owner==null||!equipped&&(!owner.belongings.backpack.contains(InstructionTool.this)||!backpackRechargeRank(owner))){
                    if(passiveBuff==this)passiveBuff=null;
                    detach();return true;
                }
                if(owner.belongings.lostInventory()&&!keptThroughLostInventory()||!equipped&&!owner.hasTalent(Talent.QUICK_TOOL)){
                    spend(TICK);return true;
                }
            }
            if (charge < chargeCap && !cursed && target.buff(MagicImmune.class) == null) {
                if (activeBuff == null && owner!=null && Regeneration.regenOn(owner)) {

                    float turnsToCharge = 80-4*level();
                    turnsToCharge /= RingOfEnergy.continuousArtifactChargeMultiplier(target);
                    float chargeToGain = (1f / turnsToCharge);

                    if (!isEquipped(owner)){
                        chargeToGain *= 0.75f* owner.pointsInTalent(Talent.QUICK_TOOL)/3f;
                    }

                    partialCharge += chargeToGain;
                }

                while (partialCharge >= 1 && charge < chargeCap) {
                    charge++;
                    partialCharge -= 1;
                    if (charge == chargeCap){
                        partialCharge = 0;
                    }

                }
            } else {
                partialCharge = 0;
            }

            if (cooldown > 0)
                cooldown --;
            //ActionIndicator.setAction(this);
            updateQuickslot();

            spend( TICK );

            return true;
        }
        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
        }

        @Override
        public void detach() {
            super.detach();
            ActionIndicator.clearAction(this);
        }

        @Override
        public int actionIcon() {
            return HeroIcon.DRONEDIRECT;
        }
        @Override
        public int indicatorColor() {
            return 0x444444;
        }
        @Override
        public String actionName() {
            return Messages.get(InstructionTool.class, "action");
        }

        @Override
        public void doAction() {
            ArrayList<Drone> drone = getDroneAlly();
            if(drone != null ){

                String desc=null;
                if(Dungeon.droneVison){
                    desc = Messages.get(InstructionTool.class, "vison_open");
                }else{
                    desc = Messages.get(InstructionTool.class, "vison_close");
                }
                //GameScene.selectCell(droneDirector);
                GameScene.show(new WndOptions(new ItemSprite(ItemSpriteSheet.ARTIFACT_TOOL),
                        Messages.get(InstructionTool.class, "name"),
                        Messages.get(InstructionTool.class, "prompt2"),
                        Messages.get(InstructionTool.class, "huishou"),
                        Messages.get(InstructionTool.class, "guide"),
                        desc){
                    @Override
                    protected void onSelect(int index) {
                        if (index == 0){
                            GameScene.selectCell(dronerecharge);
                        } else if(index == 1){
                            GameScene.selectCell(droneDirector);
                        }else if(index == 2){
                            Dungeon.droneVison=!Dungeon.droneVison;
                            Dungeon.observe();
                        }
                    }
                });
            }else{
                GLog.w( Messages.get(InstructionTool.class, "no_drone") );
            }
        }
    }


    public static class InstructionMark extends Buff {
        private float left;
        private int coopOwnerId;
        /** A mark belongs to the actual attacker, never the currently selected view. */
        public static InstructionMark forOwner(Char target,Char owner){
            if(target==null)return null;
            CoopParty party=CoopParty.active();
            if(party==null)return target.buff(InstructionMark.class);
            if(!(owner instanceof Hero)||!party.contains(owner))return null;
            for(InstructionMark mark:target.buffs(InstructionMark.class))
                if(mark.coopOwnerId==owner.id())return mark;
            return null;
        }
        public static boolean markedFor(Char target,Char owner){return forOwner(target,owner)!=null;}
        public static void markFor(Hero owner,Char target,int turns){
            CoopParty party=CoopParty.active();
            if(party==null){Buff.affect(target,InstructionMark.class).reset(turns);return;}
            if(owner==null||target==null||!party.contains(owner)||party.incapacitated(owner)
                    ||!target.isAlive()||party.incapacitated(target)||target.alignment==Char.Alignment.ALLY
                    ||target.isImmune(InstructionMark.class)||!CoopParty.attackTarget(owner,target)
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))return;
            InstructionMark mark=forOwner(target,owner);
            if(mark==null){
                mark=new InstructionMark();
                mark.coopOwnerId=owner.id();
                if(!mark.attachTo(target))return;
            }
            mark.reset(turns);
        }
        private Hero markOwner(){
            CoopParty party=CoopParty.active();
            if(party==null)return hero;
            Actor actor=coopOwnerId<=0?null:Actor.findById(coopOwnerId);
            return actor instanceof Hero&&party.contains((Hero)actor)?(Hero)actor:null;
        }
        public int icon() {
            Hero owner=markOwner();
            if(owner!=null&&owner.subClass.is(HeroSubClass.AT400)){
                return BuffIndicator.AT400MARK;
            }else if(owner!=null&&owner.subClass.is(HeroSubClass.AU400)){
                return BuffIndicator.AU400MARK;
            }else{
                return BuffIndicator.DM400MARK;
            }

        }
        @Override
        public boolean attachTo(Char target) {
            if(target.buff(this.getClass())==null && target.sprite != null){
                target.sprite.showStatus(CharSprite.ORANGE, name());
            }

            return super.attachTo(target);
        }
        public void reset(){
            left = 3f;
        }
        public void reset(int turns){
            Hero owner=markOwner();
            if(owner!=null && owner.hasTalent(Talent.SUSTAIN_MARK)){
                turns+=2*owner.pointsInTalent(Talent.SUSTAIN_MARK);
            }
            left = turns + 1; //add 1 as we're spending it on our action
        }

        @Override
        public boolean act(){
            left--;
            if(left<=0){
                detach();
            }
            spend( TICK );

            return true;
        }
        @Override
        public String desc() {
            Hero owner=markOwner();
            if(owner!=null&&owner.subClass.is(HeroSubClass.AT400)){
                return Messages.get(this, "desc_at", left);
            }else if(owner!=null&&owner.subClass.is(HeroSubClass.AU400)){
                return Messages.get(this, "desc_au", left);
            }else{
                return Messages.get(this, "desc", left);
            }

        }

        private static final String LEFT = "left";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put( LEFT, left);
            if(coopOwnerId>0)bundle.put("coop_owner",coopOwnerId);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            left = bundle.getFloat(LEFT);
            coopOwnerId=bundle.getInt("coop_owner");
        }
    }

    private static final String CUR_SEED_EFFECT = "cur_seed_effect";

    public static class Drone extends DirectableAlly implements CoopParty.OwnedSummon {

        {
            spriteClass = DronesSprite.DroneSprite.class;

            HP = HT = 3;

            immunities.add(AllyBuff.class);
            defenseSkill=5;
            flying = true;

            properties.add(Property.INORGANIC);
        }

        private float partHP;
        private int coopOwnerId=-1;
        public void initializeCoopOwner(Hero owner){
            CoopParty party=CoopParty.active();
            if(party==null||!party.contains(owner)||coopOwnerId!=-1||!supportedCoopDrone(this))
                throw new IllegalStateException("Invalid native drone owner");
            coopOwnerId=owner.id();
            HP=HT=3+(int)(owner.HT*0.33f);
            defenseSkill=owner.lvl+5;
        }
        @Override public Char summonOwner(){
            Actor actor=coopOwnerId<0?null:Actor.findById(coopOwnerId);
            CoopParty party=CoopParty.active();
            return party!=null&&actor instanceof Hero&&party.contains((Hero)actor)?(Hero)actor:null;
        }
        @Override protected boolean hasPrivateDirectorVision(){return true;}
        @Override protected Hero directorHero(){
            return CoopParty.active()==null?hero:(Hero)summonOwner();
        }
        private InstructionTool ownedTool(){
            Hero owner=directorHero();
            return owner==null?null:owner.belongings.getItem(InstructionTool.class);
        }
        public int ownedToolLevel(){
            InstructionTool tool=ownedTool();
            return tool==null?0:tool.level()+1;
        }
        public int coopOwnerId(){return coopOwnerId;}


        @Override
        public int attackSkill(Char target) {
            Hero owner=directorHero();
            if(owner!=null){
                return owner.attackSkill(this);
            }else{
                return defenseSkill+5; //equal to base hero attack skill
            }

        }




        @Override
        public int defenseSkill(Char target) {
            Hero owner=directorHero();
            if(owner!=null){
                return owner.defenseSkill(this);
            }else{
                return defenseSkill; //equal to base hero attack skill
            }

        }

        public Drone(){
            super();
            if(CoopParty.active()==null&&hero!=null){
                int hpBonus = (int)(hero.HT*0.33f);
                if (hpBonus > 0){
                    HT += hpBonus;
                    HP += hpBonus;
                }
                defenseSkill = hero.lvl+5;
            }

        }

        @Override
        protected boolean act() {
            if(HP<HT){
                float turn =15f;
                InstructionTool tool = ownedTool();
                if(tool==null){
                    turn =15f;
                }else{
                    turn -=tool.level();
                }
                partHP+=1/turn;
                if(partHP>1){
                    partHP-=1;
                    Drone.this.heal(1);

                }
            }
            int oldPos = pos;
            boolean result = super.act();
            //partially simulates how the hero switches to idle animation
            if (sprite!=null && (pos == target || oldPos == pos) && sprite.looping()){
                sprite.idle();
            }
            return result;
        }

        public static int getTool(){
            InstructionTool tool = Dungeon.hero.belongings.getItem(InstructionTool.class);
            if(tool==null){
                return 0;
            }else{
                return tool.level()+1;
            }
        }




        @Override
        public void defendPos(int cell) {
            yell(Messages.get(this, "direct_defend"));
            super.defendPos(cell);
        }

        @Override
        public void followHero() {
            yell(Messages.get(this, "direct_follow"));
            super.followHero();
        }

        @Override
        public void targetChar(Char ch) {
            yell(Messages.get(this, "direct_attack"));
            super.targetChar(ch);
        }

        @Override
        public void wander(Char ch) {
            yell(Messages.get(this, "direct_wander"));
            super.wander(ch);
        }


        @Override
        public int damageRoll() {
            int lvl = ownedToolLevel();
            int damage = Random.NormalIntRange(1+lvl, lvl*2+1);
            return damage;
        }

        @Override
        public int attackProc( Char enemy, int damage , DamageTag... damageTags) {
            damage = super.attackProc(enemy, damage, damageTags);
            Hero owner=directorHero();
            if(owner!=null && owner.hasTalent(Talent.BATTLE_UPGRADE)){
                damage *= 1.075f+0.075f*owner.pointsInTalent(Talent.BATTLE_UPGRADE);
                damage += (int)(enemy.drRoll()*0.8f/3*owner.pointsInTalent(Talent.BATTLE_UPGRADE));
            }
            return damage;
        }
        @Override
        public int drRoll() {
            int dr = super.drRoll() + Random.NormalIntRange(1, 2);
            Hero owner=directorHero();
            if(owner!=null && owner.hasTalent(Talent.BODY_REINFORCE)){
                dr+= (int)(owner.drRoll()*(0.25f+0.25f*owner.pointsInTalent(Talent.BODY_REINFORCE)));
            }
            return dr;
        }

        @Override
        public boolean isImmune(Class effect) {
            return super.isImmune(effect);
        }

        @Override
        public int defenseProc(Char enemy, int damage, DamageTag... damageTags) {
            damage = super.defenseProc(enemy, damage, damageTags);
            Hero owner=directorHero();
            if(owner!=null&&owner.pointsInTalent(Talent.SHINKAGE)>1){
                Buff.affect(owner, Adrenaline.class,0.5f+0.5f*(int)(owner.pointsInTalent(Talent.SHINKAGE)/2));
            }
            return damage;
        }

        @Override
        public void damage(int dmg, Object src, DamageTag... damageTags) {

            //TODO improve this when I have proper damage source logic


            super.damage(dmg, src, damageTags);
        }
        @Override
        public void die( Object cause ) {
            Hero owner=directorHero();
            if(owner!=null && owner.buff(HoneyComb.HoneyCombBuff.class)!=null){
                owner.heal((int)(owner.HT*(0.04f+0.005f*owner.pointsInTalent(Talent.GLORIOUS_DEAD))));
                if(owner.hasTalent(Talent.PROCESS_EXTEND)){
                    Buff.affect(owner,HoneyComb.HoneyCombBuff.class,0.5f*owner.pointsInTalent(Talent.PROCESS_EXTEND));
                }
                Buff.affect(owner, ArtifactRecharge.class).extend(2+owner.pointsInTalent(Talent.UPON_WAVE));
                Sample.INSTANCE.play( Assets.Sounds.HIVE_CLUSTER_DIED,1f );
            }else{
                Sample.INSTANCE.play( Assets.Sounds.DRONEDIED,1f );
            }
            super.die(cause);
        }

        @Override
        public float speed() {
            float speed = super.speed();
            Hero owner=directorHero();
            if(owner!=null){
                speed*=owner.speed();
            }
            return speed;
        }

        @Override
        public float attackDelay() {
            float delay = super.attackDelay();
            Hero owner=directorHero();
            if(owner!=null){
                delay*=owner.attackDelay();
            }
            return delay;
        }

        @Override
        public boolean canInteract(Char c) {
            return true;
        }

        @Override
        public boolean interact(Char c) {
            if(CoopParty.active()!=null)return false; // explicit authenticated tool commands
            if (c != Dungeon.hero || distance(c) <= 1) return super.interact(c);
            Hero visitor = (Hero) c;
            Level level = Dungeon.level;
            if (canWarp(visitor, level)) {
                showConversation(() -> canDirect(visitor, level) ? new WndOptions(
                        new ItemSprite(ItemSpriteSheet.ARTIFACT_TOOL),
                        Messages.get(InstructionTool.class, "name"),
                        Messages.get(InstructionTool.class, "prompt3"),
                        Messages.get(InstructionTool.class, "huanwei"),
                        Messages.get(InstructionTool.class, "guide2")) {
                    {
                        optionControlId(0, "selection.drone.swap");
                        optionControlId(1, "selection.drone.direct");
                    }

                    @Override
                    protected boolean optionCurrent(int index) {
                        return canDirect(visitor, level) && (index != 0 || canWarp(visitor, level));
                    }

                    @Override
                    protected void onSelect(int index) {
                        if (!optionCurrent(index)) return;
                        if (index == 0) Drone.super.interact(visitor);
                        else GameScene.selectCell(director(visitor, level));
                    }
                } : null);
            } else {
                GameScene.selectCellOnRenderThread(() -> canDirect(visitor, level) ? director(visitor, level) : null);
            }
            return true;
        }

        private boolean canDirect(Hero visitor, Level level) {
            return canContinueConversation(visitor, level) && alignment == Alignment.ALLY && heroShouldInteract()
                    && invisible == 0 && pos >= 0 && pos < level.length() && level.heroFOV[pos]
                    && Actor.findChar(pos) == this;
        }

        private boolean canWarp(Hero visitor, Level level) {
            int points = visitor.pointsInTalent(Talent.ALLY_WARP);
            return points > 0 && level.distance(pos, visitor.pos) <= 2 * points;
        }

        private CellSelector.Listener director(Hero visitor, Level level) {
            return new CellSelector.Listener() {
                @Override
                public void onSelect(Integer cell) {
                    if (cell == null || !canDirect(visitor, level)) return;
                    directTocell(cell);
                    if (Drone.this instanceof AuxiliaryDrone.ChaosDrone) {
                        Sample.INSTANCE.play(Assets.Sounds.CONTROLM, 1f);
                    } else if (Drone.this instanceof AuxiliaryDrone) {
                        Sample.INSTANCE.play(Assets.Sounds.CONTROLU, 1f);
                    } else if (Drone.this instanceof AttackDrone) {
                        Sample.INSTANCE.play(Assets.Sounds.CONTROLA, 1f);
                    } else {
                        Sample.INSTANCE.play(Assets.Sounds.CONTROL, 1f);
                    }
                }

                @Override
                public String prompt() {
                    return Messages.get(InstructionTool.class, "direct_prompt");
                }
            };
        }

        public static void appear( Char ch, int pos ) {

            ch.sprite.interruptMotion();

            if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[ch.pos]){
                Sample.INSTANCE.play( Assets.Sounds.MANUFACTURING ,1f);
            }

            ch.move( pos );
            if (ch.pos == pos) ch.sprite.place( pos );

            if (Dungeon.level.heroFOV[pos] || ch == hero ) {
                ch.sprite.emitter().burst(EnergyParticle.FACTORY, 10);
            }
        }

        private static final String DEF_SKILL = "def_skill";
        private static final String PARTHP = "parthp";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(DEF_SKILL, defenseSkill);
            bundle.put(PARTHP, partHP);
            if(coopOwnerId>=0)bundle.put("coop_drone_owner",coopOwnerId);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            defenseSkill = bundle.getInt(DEF_SKILL);
            partHP = bundle.getFloat(PARTHP);
            coopOwnerId=bundle.contains("coop_drone_owner")?bundle.getInt("coop_drone_owner"):-1;
        }
    }



    protected WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {

        @Override
        public String textPrompt() {
            return Messages.get(UnstableSpellbook.class, "prompt");
        }

        @Override
        public Class<?extends Bag> preferredBag(){
            return ScrollHolder.class;
        }

        @Override
        public boolean itemSelectable(Item item) {
            if(curUser.subClass.is(HeroSubClass.AT400)){
                return ((item instanceof ScrollOfUpgrade) || (item instanceof ScrollOfRemoveCurse)
                        || (item instanceof ScrollOfRecharging) || (item instanceof ScrollOfLullaby)
                        || (item instanceof ScrollOfRage) ||  (item instanceof ScrollOfTerror)
                        ||  (item instanceof ScrollOfTransmutation)) && item.isIdentified();
            }else if(curUser.subClass.is(HeroSubClass.AU400)){
                return ((item instanceof ScrollOfUpgrade) || (item instanceof ScrollOfIdentify)
                        || (item instanceof ScrollOfMirrorImage) || (item instanceof ScrollOfMagicMapping)
                        || (item instanceof ScrollOfRetribution) ||  (item instanceof ScrollOfTeleportation)
                        ||  (item instanceof ScrollOfTransmutation)) && item.isIdentified();
            }else{
                return item instanceof ScrollOfUpgrade && item.isIdentified();
            }

        }

        @Override
        public void onSelect(Item item) {
            if (item != null && item instanceof Scroll && item.isIdentified()){
                Hero hero = Dungeon.hero;
                if(item instanceof ScrollOfUpgrade){
                    if(InstructionTool.this.trueLevel()>=10){
                        GLog.w( Messages.get(InstructionTool.class, "unable_scroll") );
                        return;
                    }
                    hero.sprite.operate( hero.pos );
                    hero.busy();
                    hero.spend( 1f );
                    Sample.INSTANCE.play(Assets.Sounds.ENTRY,1f);
                    hero.sprite.emitter().burst( ElmoParticle.FACTORY, 12 );
                    upgrade();
                    upgrade();
                    Catalog.countUses(InstructionTool.class, 2);
                    Talent.onScrollUsed(hero,hero.pos,2,item.getClass());
                    item.detach(hero.belongings.backpack);
                    if(hero.hasTalent(Talent.RECOVER_CHARGE)){
                        charging(hero.pointsInTalent(Talent.RECOVER_CHARGE));
                    }
                    GLog.p( Messages.get(InstructionTool.class, "levelup") );
                }else{
                    scroll=item.getClass();
                    ArrayList<Drone> drones = getDroneAlly();
                    if(drones!=null){
                        for(Drone drone:drones){
                            if(drone.getClass()==Drone.class){
                                int pos=drone.pos;
                                Actor.remove( drone );
                                drone.sprite.killAndErase();
                                Dungeon.level.mobs.remove(drone);

                                createDrone(0,pos);
                            }
                        }
                    }
                    hero.sprite.operate( hero.pos );
                    hero.busy();
                    hero.spend( 1f );
                    Sample.INSTANCE.play(Assets.Sounds.ENTRY,1f);
                    hero.sprite.emitter().burst( ElmoParticle.FACTORY, 12 );
                    Talent.onScrollUsed(hero,hero.pos,1,item.getClass());
                    if(!scrolls.contains(item.getClass())){
                        scrolls.add(item.getClass());
                    }
                    item.detach(hero.belongings.backpack);
                    if(hero.hasTalent(Talent.RECOVER_CHARGE)){
                        charging(hero.pointsInTalent(Talent.RECOVER_CHARGE));
                    }
                    String desc ="";
                    desc += Messages.get(InstructionTool.class, "desc_enter",Messages.titleCase(Messages.get(scroll, "name")),Messages.titleCase(Messages.get(types.get(scroll), "name")));
                    GLog.i(desc);

                }
            }else if (item instanceof Scroll && !item.isIdentified()) {
                GLog.w( Messages.get(InstructionTool.class, "unknown_scroll") );
            }
        }
    };


    @Override
    public String desc() {
        String desc = super.desc();

        if (hero!=null && (isEquipped( Dungeon.hero ) || hero.hasTalent(Talent.QUICK_TOOL))){
            desc += "\n\n";
            if (visiblyCursed()){
                desc += Messages.get(this, "desc_cursed");
            }else{

                if(levelKnown && level()==levelCap){
                    desc += Messages.get(this, "desc_maxlvl");
                }else{
                    desc += Messages.get(this, "desc_equipped");
                }
                if(scrolls.isEmpty()){
                    desc += Messages.get(this, "desc_noenter");
                }else{
                    String scrolltext="";
                    String dronestext="";
                    for(Class s:scrolls){
                        if(s==scrolls.get(scrolls.size()-1)){
                            scrolltext+="_"+Messages.titleCase(Messages.get(s, "name"))+"_";
                            dronestext+="_"+Messages.titleCase(Messages.get(types.get(s), "name"))+"_";
                        }else{
                            scrolltext+="_"+Messages.titleCase(Messages.get(s, "name"))+"_，";
                            dronestext+="_"+Messages.titleCase(Messages.get(types.get(s), "name"))+"_，";
                        }
                    }
                    //desc += Messages.get(this, "desc_enter","_"+Messages.titleCase(Messages.get(scroll, "name"))+"_","_"+Messages.titleCase(Messages.get(types.get(scroll), "name"))+"_");
                    desc += Messages.get(this, "desc_enter",scrolltext,dronestext);
                }

                ArrayList<Drone> drone = getDroneAlly();
                desc += "\n\n";
                if(drone==null){
                    desc += Messages.get(this, "usecharge2");
                }else if(drone != null && drone.size()>=10) {
                    desc += Messages.get(InstructionTool.class, "usecharge3");
                }else{
                    int activeCount = drone.size();
                    int nextCharge = Talent.productionDroneChargeCost(activeCount,
                            hero.pointsInTalent(Talent.PRODUCTION_MANUFACTURING));
                    desc += Messages.get(this, "usecharge",activeCount,nextCharge);
                }
            }

        }
        return desc;
    }
    @Override
    public int value() {
        return value(quantity);
    }

    public static int value(int quantity) {
        return 0;
    }

    @Override
    public Item upgrade() {
        chargeCap = Math.min(3+level(),10);
        return super.upgrade();
    }

    public static HashMap<Class<?extends Scroll>, Class<?extends Drone>> types = new HashMap<>();
    static {
        types.put(ScrollOfRemoveCurse.class,     AttackDrone.FlashDrone.class);
        types.put(ScrollOfRecharging.class,     AttackDrone.LaserDrone.class);
        types.put(ScrollOfLullaby.class,     AttackDrone.AnesthesiaDrone.class);
        types.put(ScrollOfRage.class,      AttackDrone.RaidDrone.class);
        types.put(ScrollOfTerror.class,     AttackDrone.ShockDrone.class);
        types.put(ScrollOfIdentify.class,        AuxiliaryDrone.ScoutDrone.class);
        types.put(ScrollOfMirrorImage.class,      AuxiliaryDrone.MirrorDrone.class);
        types.put(ScrollOfTeleportation.class,    AuxiliaryDrone.ProtectDrone.class);
        types.put(ScrollOfMagicMapping.class,    AuxiliaryDrone.EscortDrone.class);
        types.put(ScrollOfRetribution.class,     AuxiliaryDrone.BombDrone.class);
        types.put(ScrollOfTransmutation.class,      AuxiliaryDrone.ChaosDrone.class);
    }



}
