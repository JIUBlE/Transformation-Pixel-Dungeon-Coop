package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Authenticated original War commands and ephemeral recipient-private physical custody offers.
 * No entrance gate, synthetic unit, client item instance, or replacement native battle logic. */
public final class CoopWarActions {
    private final CoopParty party;
    private final Map<Integer,Offer> current=new HashMap<>();
    CoopWarActions(CoopParty party){this.party=party;}

    public static final class Unit {
        public final int id,cell,hp,maxHp,slots,occupied,orderCell,orderTarget;
        public final String role,order;
        private Unit(PrimordialHero unit,WarBattleController battle,boolean[] vision){
            id=unit.id();cell=unit.pos;hp=unit.HP;maxHp=unit.HT;role=unit.heroClass().name();order=unit.orderKind().name();
            int available=0,held=0;
            for(WarEquipmentLoans.Slot slot:WarEquipmentLoans.slots(unit.heroClass())){
                available|=1<<slot.ordinal();
                if(battle.loans().loanFor(id,slot)!=null)held|=1<<slot.ordinal();
            }
            slots=available;occupied=held;
            int goal=unit.orderDestination();orderCell=shown(vision,goal)?goal:-1;
            Char target=Actor.findCharById(unit.orderTargetId());
            CoopParty party=CoopParty.active();
            orderTarget=target!=null&&(party!=null&&party.privateVision()?party.nativeActorDisclosed(target,vision)
                    :shown(vision,target.pos)&&target.invisible==0)?target.id():-1;
        }
    }

    public static final class Offer {
        public final int handle,unitId,itemHandle,quantity,image;
        public final String name,slot;
        public final Kind action;
        private final Hero owner;
        private final Item item;
        private final long custodyId,generation;
        private final WarBattleController battle;
        private final WarBattleRules.Phase phase;
        private final int wave;
        private final WarEquipmentLoans.Slot loanSlot;
        private Offer(int handle,Hero owner,Kind action,Item item,int itemHandle,long custodyId,
                      WarBattleController battle,int unitId,WarEquipmentLoans.Slot loanSlot,long generation){
            this.handle=handle;this.owner=owner;this.action=action;this.item=item;this.itemHandle=itemHandle;
            this.custodyId=custodyId;this.battle=battle;this.unitId=unitId;this.loanSlot=loanSlot;this.generation=generation;
            phase=battle==null?null:battle.phase();wave=battle==null?-1:battle.waveIndex();
            quantity=item.quantity();image=item.image();String label=item.name();name=label.length()>256?label.substring(0,256):label;
            slot=loanSlot==null?"":loanSlot.name();
        }
        private boolean same(Offer other){
            return owner==other.owner&&item==other.item&&action==other.action&&itemHandle==other.itemHandle
                    &&custodyId==other.custodyId&&battle==other.battle&&unitId==other.unitId&&loanSlot==other.loanSlot
                    &&quantity==other.quantity&&generation==other.generation&&phase==other.phase&&wave==other.wave;
        }
    }

    public static final class View {
        public final int ownerId,wave,wins;
        public final String phase;
        public final boolean command,start,duel;
        public final List<Unit> units;
        public final List<Offer> offers;
        private View(WarBattleController battle,boolean command,boolean start,boolean duel,List<Unit> units,List<Offer> offers){
            ownerId=battle==null?0:battle.ownerId();wave=battle==null?0:battle.waveIndex();wins=battle==null?0:battle.wins();
            phase=battle==null?"":battle.phase().name();this.command=command;this.start=start;this.duel=duel;
            this.units=Collections.unmodifiableList(units);this.offers=Collections.unmodifiableList(offers);
        }
    }

    private static boolean shown(boolean[] vision,int cell){return vision!=null&&cell>=0&&cell<vision.length&&vision[cell];}
    private boolean eligible(Hero owner){return party.canTrade(owner)&&!party.hasPendingRead(owner);}
    private WarBattleController battle(Hero owner){
        if(CoopParty.active()!=party||!(Dungeon.level instanceof TowerBossLevel))return null;
        WarBattleController command=WarCommander.source(owner);
        if(command!=null&&command.liveOwner()!=null)return command;
        // A formal duel has released the lease. Do not disclose a not-yet-seen boss.
        for(Mob mob:Dungeon.level.mobs)if(mob instanceof WarKnight&&shown(owner.fieldOfView,mob.pos)
                &&(!party.privateVision()||party.nativeActorDisclosed(mob,owner.fieldOfView))){
            WarBattleController b=((WarKnight)mob).controller();
            if(b!=null&&b.liveOwner()==mob)return b;
        }
        return null;
    }
    private PrimordialHero unit(WarBattleController battle,int id){
        Char ch=Actor.findCharById(id);
        return ch instanceof PrimordialHero&&battle!=null&&battle.controls((PrimordialHero)ch)?(PrimordialHero)ch:null;
    }
    private boolean visibleUnit(Hero h,PrimordialHero u){
        return u!=null&&shown(h.fieldOfView,u.pos)&&(!party.privateVision()
                ||party.nativeActorDisclosed(u,h.fieldOfView));
    }
    private boolean start(WarBattleController b){return b.phase()==WarBattleRules.Phase.PREPARATION||b.phase()==WarBattleRules.Phase.WAVE_BREAK;}
    private boolean duel(Hero h,WarBattleController b){
        WarKnight boss=b==null?null:b.liveOwner();
        return eligible(h)&&boss!=null&&b.phase()==WarBattleRules.Phase.DUEL_READY
                &&shown(h.fieldOfView,boss.pos)&&(!party.privateVision()||party.nativeActorDisclosed(boss,h.fieldOfView))
                &&Dungeon.level.adjacent(h.pos,boss.pos)&&boss.canInteract(h);
    }
    private boolean orderCell(Hero h,WarBattleController b,int id,int cell){
        PrimordialHero u=unit(b,id);
        return visibleUnit(h,u)&&shown(h.fieldOfView,cell)&&Dungeon.level.insideMap(cell);
    }
    private Offer offer(Hero owner,Kind action,Item item,int itemHandle,long custody,
                        WarBattleController battle,int unit,WarEquipmentLoans.Slot slot){
        Offer next=party.withKnowledgeView(owner,()->new Offer(0,owner,action,item,itemHandle,custody,battle,unit,slot,party.floorGeneration()));
        int id=0;for(Offer old:current.values())if(old.same(next)){id=old.handle;break;}
        if(id==0)id=party.itemAccess().allocatePrivateHandle();
        final int capability=id;
        return party.withKnowledgeView(owner,()->new Offer(capability,owner,action,item,itemHandle,custody,battle,unit,slot,party.floorGeneration()));
    }

    /** Builds current capabilities using only this seat's actual physical objects.
     * Other seats get occupancy bits, never its loan identity/name/handle. */
    View view(Hero owner){
        WarBattleController b=battle(owner);boolean active=eligible(owner);
        boolean command=active&&b!=null&&b.canCommand(owner);
        boolean canStart=command&&start(b);
        ArrayList<Unit> units=new ArrayList<>();
        ArrayList<Offer> offers=new ArrayList<>();
        if(b!=null&&b.protectsHero()){
            for(Mob mob:Dungeon.level.mobs)if(mob instanceof PrimordialHero&&b.controls((PrimordialHero)mob)){
                PrimordialHero u=(PrimordialHero)mob;
                // Commanders own the shared native army. Only currently disclosed cells/targets enter the menu.
                if(!visibleUnit(owner,u))continue;
                units.add(new Unit(u,b,owner.fieldOfView));
                if(command&&b.loans().canConfigure(owner,u.id())){
                    for(WarEquipmentLoans.Slot slot:WarEquipmentLoans.slots(u.heroClass())){
                        WarEquipmentLoans.Loan loan=b.loans().loanFor(u.id(),slot);
                        if(loan!=null){
                            if(loan.lenderSeat()==party.slotOf(owner)&&loan.lenderId()==owner.id()
                                    &&loan.state()==WarEquipmentLoans.State.HELD&&loan.item()!=null)
                                offers.add(offer(owner,Kind.WAR_RETURN_LOAN,loan.item(),0,loan.id(),b,u.id(),slot));
                        }else for(Item item:owner.belongings){
                            if(!item.isIdentified()||!item.cursedKnown||item.cursed||item.quantity()<=0)continue;
                            int handle=party.itemAccess().inventoryHandle(item,owner,party.slotOf(owner));
                            if(handle>0&&b.loans().rejection(owner,u.id(),slot,item,item.quantity())==null)
                                offers.add(offer(owner,Kind.WAR_LEND,item,handle,0,b,u.id(),slot));
                        }
                    }
                }
            }
        }
        units.sort(java.util.Comparator.comparingInt(x->x.id));
        if(active&&!WarCommander.protects(owner)&&!owner.belongings.lostInventory())
            for(Long id:party.warReturnIds(owner)){
                Item item=party.warReturnItem(owner,id);
                if(item!=null)offers.add(offer(owner,Kind.WAR_CLAIM_RETURN,item,0,id,null,0,null));
            }
        offers.sort(java.util.Comparator.comparingInt(x->x.handle));
        current.entrySet().removeIf(x->x.getValue().owner==owner);
        for(Offer o:offers)current.put(o.handle,o);
        return new View(b,command,canStart,duel(owner,b),units,offers);
    }

    boolean can(Hero h,Kind kind,int cell,int q){
        if(!eligible(h)||cell<=0)return false;
        WarBattleController b=battle(h);
        if(kind==Kind.WAR_DUEL)return q==0&&duel(h,b)&&b.ownerId()==cell;
        if(kind==Kind.WAR_START_WAVE)return b!=null&&b.canCommand(h)&&start(b)&&b.ownerId()==cell&&b.waveIndex()==q;
        if(kind==Kind.WAR_ORDER)return b!=null&&b.canCommand(h)&&orderCell(h,b,cell,q);
        Offer o=current.get(cell);
        if(o==null||o.owner!=h||o.action!=kind||o.quantity!=o.item.quantity()||o.generation!=party.floorGeneration())return false;
        if(kind==Kind.WAR_CLAIM_RETURN)return q==0&&!WarCommander.protects(h)&&!h.belongings.lostInventory()
                &&party.warReturnItem(h,o.custodyId)==o.item;
        if(b==null||b!=o.battle||!b.canCommand(h)||b.phase()!=o.phase||b.waveIndex()!=o.wave
                ||unit(b,o.unitId)==null||!b.loans().canConfigure(h,o.unitId)
                ||party.privateVision()&&!visibleUnit(h,unit(b,o.unitId)))return false;
        if(kind==Kind.WAR_LEND)return q>0&&q<=o.quantity&&o.itemHandle>0
                &&o.itemHandle==party.itemAccess().inventoryHandle(o.item,h,party.slotOf(h))
                &&b.loans().rejection(h,o.unitId,o.loanSlot,o.item,q)==null;
        WarEquipmentLoans.Loan loan=b.loans().loanFor(o.unitId,o.loanSlot);
        return kind==Kind.WAR_RETURN_LOAN&&q==0&&loan!=null&&loan.id()==o.custodyId&&loan.item()==o.item
                &&loan.lenderSeat()==party.slotOf(h)&&loan.lenderId()==h.id()&&loan.state()==WarEquipmentLoans.State.HELD;
    }

    boolean execute(Hero h,Kind kind,int cell,int q){
        if(!Actor.isCurrentActor(h)||!can(h,kind,cell,q))return false;
        WarBattleController b=battle(h);
        if(kind==Kind.WAR_START_WAVE)return b.startWave(h);
        if(kind==Kind.WAR_DUEL)return b.liveOwner().interact(h);
        if(kind==Kind.WAR_ORDER){
            PrimordialHero u=unit(b,cell);
            Char target=party.privateVision()?u.disclosedOrderTarget(h,q):Actor.findChar(q);
            // Preserve the ordinary rejection; private unseen occupancy must
            // instead be indistinguishable from the same visible empty cell.
            if(!party.privateVision()&&target!=null&&target.invisible>0&&target!=u&&!WarCommander.protects(target))return false;
            WarBattleRules.OrderKind order=target==b.liveOwner()||WarCommander.protects(target)
                    ?WarBattleRules.OrderKind.WANDER:target==null||target==u?WarBattleRules.OrderKind.HOLD:WarBattleRules.OrderKind.ATTACK;
            return b.issueOrder(h,u.id(),order,q,target==null?-1:target.id());
        }
        Offer o=current.get(cell);
        try {
            if(kind==Kind.WAR_LEND){b.loans().lend(h,o.unitId,o.loanSlot,o.item,q);party.itemAccess().invalidate(o.item);}
            else if(kind==Kind.WAR_RETURN_LOAN){if(!b.loans().takeBack(h,o.custodyId))return false;}
            else if(kind==Kind.WAR_CLAIM_RETURN){if(!party.claimWarReturn(h,o.custodyId))return false;}
            else return false;
        }catch(WarEquipmentLoans.LoanFailure unavailable){return false;}
        current.remove(cell);return true;
    }
}
