package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Foresight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDread;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfAntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMysticalEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfLullaby;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMastery;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration;

/** A committed use of one physical source and, for targeted scrolls, one
 * observed inventory target. No local GUI selectors run in the authority. */
final class CoopConsumables {
    private static boolean portable(Hero h,Item item) {
        return item!=null&&item.quantity()>0&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
                &&h.belongings.contains(item);
    }
    static boolean masteryPotionAllowed(Hero h,Item item){
        return portable(h,item)&&h.belongings.backpack.contains(item)
                &&item.getClass()==PotionOfMastery.class&&((PotionOfMastery)item).masteryKnownForCoop()
                &&!WarCommander.protects(h);
    }
    static boolean masteryTargetAllowed(Hero h,Item item){
        return portable(h,item)&&PotionOfMastery.eligible(item);
    }
    static int inspirationTierMask(Hero h,Item item){
        return portable(h,item)&&h.belongings.backpack.contains(item)
                &&item.getClass()==PotionOfDivineInspiration.class&&!WarCommander.protects(h)
                ?((PotionOfDivineInspiration)item).availableTiersForCoop(h):0;
    }
    static boolean canDrink(Hero h,Item item) {
        return portable(h,item)&&h.belongings.backpack.contains(item)
                &&!WarCommander.protects(h)
                &&(item instanceof Potion&&((Potion)item).drinkableCoopPotion()
                    ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Waterskin.class
                      &&((com.shatteredpixel.shatteredpixeldungeon.items.Waterskin)item).coopDrinkAllowed(h));
    }
    /** Consume only already known original self-effect potions in the
     * admitted mine diagnostic. All unknown regular bottles have the same
     * unavailable state; never classify a label by its undisclosed effect. */
    static boolean miningDrinkAllowed(CoopParty p,Hero h,Item item) {
        if(!p.miningUtilityOwner(h)||!(item instanceof Potion)||!((Potion)item).isKnown()
                ||!canDrink(h,item))return false;
        Class<?> type=item.getClass();
        return type==com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity.class;
    }
    static boolean canThrow(Hero h,Item item) {
        return !h.belongings.lostInventory()&&portable(h,item)&&h.belongings.backpack.contains(item)
                &&item instanceof Potion&&((Potion)item).throwableCoopPotion()&&!WarCommander.protects(h);
    }
    static boolean canBreathe(Hero h,Item item){
        return !h.belongings.lostInventory()&&portable(h,item)&&item instanceof PotionOfDragonsBreath&&((PotionOfDragonsBreath)item).coopAimAllowed(h);
    }
    static boolean canRead(Hero h,Item item) {
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis)return CoopMetamorph.readable(h,item);
        if(!readable(h,item)||!((Scroll)item).knownTargetScrollForCoop())return false;
        if(item instanceof ScrollOfRemoveCurse)
            return adjacentSpirit(h)==null&&item.quantity()>=curseUnits(h);
        return true;
    }
    static boolean canReadDirect(Hero h,Item item) {
        if(!readable(h,item))return false;
        if(item instanceof ScrollOfRemoveCurse)
            return ((Scroll)item).knownTargetScrollForCoop()&&adjacentSpirit(h)!=null;
        return ((Scroll)item).knownDirectScrollForCoop();
    }
    static boolean canReadUnknown(Hero h,Item item) {
        // Never distinguish the target/direct families before reading.
        return readable(h,item)&&((Scroll)item).regularScrollForCoop()&&!((Scroll)item).isKnown();
    }
    // Match the original adjacent selection order, but only a living spirit
    // seen by this reader may enable the private special-use button.
    private static TormentedSpirit adjacentSpirit(Hero h) {
        TormentedSpirit spirit=null;
        CoopParty party=CoopParty.active();
        for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){
            int cell=h.pos+delta;
            if(!Dungeon.level.insideMap(cell)||!Dungeon.level.adjacent(h.pos,cell)
                    ||!h.fieldOfView[cell])continue;
            Char candidate=Actor.findChar(cell);
            if(candidate instanceof TormentedSpirit&&candidate.isAlive()
                    &&(party==null||!party.privateVision()||((TormentedSpirit)candidate).canCleanseForCoop(h)))
                spirit=(TormentedSpirit)candidate;
        }
        return spirit;
    }
    private static int curseUnits(Hero h){return h.pointsNegative(Talent.ETERNAL_CURSE)==2?2:1;}
    static boolean readable(Hero h,Item item) {
        if(!portable(h,item)||!h.belongings.backpack.contains(item)||!(item instanceof Scroll)
                ||WarCommander.protects(h)
                ||h.buff(MagicImmune.class)!=null||h.buff(Blindness.class)!=null)return false;
        // While an inventory is locked, only audited native effects that
        // retain physical target identity are available. Unknown scrolls all
        // share the same unavailable state (no hidden-type side channel).
        if(h.belongings.lostInventory()&&(!((Scroll)item).isKnown()
                ||!(item instanceof ScrollOfRecharging||item instanceof ScrollOfUpgrade
                     ||item instanceof ScrollOfIdentify||item instanceof ScrollOfRemoveCurse)))return false;
        UnstableSpellbook.bookRecharge book=h.buff(UnstableSpellbook.bookRecharge.class);
        return book==null||!book.isCursed();
    }
    static boolean upgradeTarget(Hero h,Item item) {
        return portable(h,item)&&CoopEquipment.upgradeTarget(h,item);
    }
    static boolean identifyTarget(Hero h,Item item) {
        return portable(h,item)&&(!item.isIdentified()
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff
                &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)item).coopUnknownEmbeddedWand(h));
    }
    static boolean removeCurseTarget(Hero h,Item item) {
        return portable(h,item)&&ScrollOfRemoveCurse.uncursable(h,item);
    }
    static boolean transmutationTarget(Hero h,Item item){
        return portable(h,item)&&ScrollOfTransmutation.canTransmuteForCoop(h,item);
    }
    private static Item find(CoopParty p,Hero h,int handle) {
        if(handle<=0)return null;
        for(Item item:h.belongings)if(p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle)return item;
        return null;
    }
    private static boolean targetAllowed(Hero h,Scroll scroll,Item to){
        if(scroll instanceof ScrollOfTransmutation)return transmutationTarget(h,to);
        if(scroll instanceof ScrollOfUpgrade)return upgradeTarget(h,to);
        if(scroll instanceof ScrollOfRemoveCurse)return removeCurseTarget(h,to);
        return scroll instanceof ScrollOfIdentify&&identifyTarget(h,to);
    }
    static boolean canUse(CoopParty p,Hero h,Kind kind,int source,int target) {
        Scroll pending=p.pendingRead(h);
        if(kind.pendingScrollAction()){
            com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection stone=p.pendingStone(h);
            if(stone!=null)return target==p.pendingReadToken(h)&&!p.incapacitated(h)
                    &&(kind==Kind.CANCEL_PENDING_SCROLL?source==-1&&stone.currentTarget(p,h)==null:stone.canChoose(p,h,source));
            if(pending==null||target!=p.pendingReadToken(h)||p.incapacitated(h))return false;
            if(kind==Kind.CANCEL_PENDING_SCROLL)return source==-1;
            if(p.pendingMetamorph(h)!=null)return !WarCommander.protects(h)&&CoopMetamorph.canChoose(p,h,source);
            return !WarCommander.protects(h)&&targetAllowed(h,pending,find(p,h,source));
        }
        if(p.hasPendingRead(h))return false;
        Item from=find(p,h,source);
        if(kind==Kind.USE_MASTERY)return masteryPotionAllowed(h,from)&&masteryTargetAllowed(h,find(p,h,target));
        if(kind==Kind.USE_INSPIRATION)return target>=1&&target<=4&&(inspirationTierMask(h,from)&(1<<(target-1)))!=0;
        if(kind==Kind.DRINK_POTION)return target==0&&canDrink(h,from);
        if(kind==Kind.DRAGON_BREATH)return canBreathe(h,from)&&((PotionOfDragonsBreath)from).canBreatheForCoop(h,target);
        if(kind==Kind.THROW_POTION)return canThrow(h,from)&&((Potion)from).canThrowForCoop(h,target);
        if(kind==Kind.READ_SCROLL){
            if(target!=0)return false;
            if(canReadDirect(h,from))return true;
            // An actual attempt may fail the native Eternal Curse unit requirement;
            // the pre-read inventory projection is still identical for all runes.
            return canReadUnknown(h,from)&&(!(from instanceof ScrollOfRemoveCurse)
                    ||adjacentSpirit(h)!=null||from.quantity()>=curseUnits(h));
        }
        if(kind!=Kind.READ_TARGET_SCROLL||!canRead(h,from))return false;
        if(from instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis)return CoopMetamorph.canBegin(h,from,target);
        Item to=find(p,h,target);
        if(source==target&&(!(from instanceof ScrollOfTransmutation)||from.quantity()<2))return false;
        return targetAllowed(h,(Scroll)from,to);
    }
    static boolean execute(CoopParty p,Hero h,Kind kind,int source,int target) {
        if(!Actor.isCurrentActor(h)||!canUse(p,h,kind,source,target))return false;
        if(kind.pendingScrollAction()){
            com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection stone=p.pendingStone(h);
            if(stone!=null){
                Item changed=kind==Kind.RESOLVE_PENDING_SCROLL?stone.choose(p,h,source):null;
                if(kind==Kind.RESOLVE_PENDING_SCROLL&&changed==null)return false;
                p.clearPendingRead(p.slotOf(h));
                if(changed!=null)p.itemAccess().invalidate(changed);
                // The original stone spent its one turn when opening the
                // mandatory chooser; selecting the native effect is instant.
                h.spendFixedActionTime(0f);return true;
            }
            Scroll used=p.pendingRead(h);
            if(p.pendingMetamorph(h)!=null&&kind==Kind.RESOLVE_PENDING_SCROLL)return CoopMetamorph.choose(p,h,used,source);
            Item to=kind==Kind.RESOLVE_PENDING_SCROLL?find(p,h,source):null;
            p.clearPendingRead(p.slotOf(h));
            if(kind==Kind.CANCEL_PENDING_SCROLL)used.cancelReadForCoop(h);
            else{
                applyTarget(h,used,to);
                p.itemAccess().invalidate(to);
            }
            return true;
        }
        Item from=find(p,h,source);
        if(kind==Kind.READ_TARGET_SCROLL&&from instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis)
            return CoopMetamorph.begin(p,h,from,target);
        if(kind==Kind.USE_MASTERY){
            Item to=find(p,h,target);
            if(!((PotionOfMastery)from).selectForCoop(h,to))return false;
            p.itemAccess().invalidate(to);
        }else if(kind==Kind.USE_INSPIRATION){
            if(!((PotionOfDivineInspiration)from).selectForCoop(h,target))return false;
        }else if(kind==Kind.DRINK_POTION){
            if(from instanceof com.shatteredpixel.shatteredpixeldungeon.items.Waterskin){
                if(!((com.shatteredpixel.shatteredpixeldungeon.items.Waterskin)from).drinkForCoop(h))return false;
            }else if(!((Potion)from).drinkForCoop(h))return false;
        } else if(kind==Kind.DRAGON_BREATH){
            if(!((PotionOfDragonsBreath)from).breatheForCoop(h,target))return false;
        } else if(kind==Kind.THROW_POTION){
            if(!((Potion)from).throwForCoop(h,target))return false;
        } else if(kind==Kind.READ_SCROLL) {
            Scroll used=(Scroll)from.detach(h.belongings.backpack);
            if(used==null)return false;
            boolean unknown=!used.isKnown();
            if(unknown)used.identifyForCoop(h);
            TormentedSpirit spirit=used instanceof ScrollOfRemoveCurse?adjacentSpirit(h):null;
            if(unknown&&used.knownTargetScrollForCoop()&&spirit==null){
                // The native rank-2 curse rule commits both units when opening
                // the selector. They cannot be stolen/reused while it is open.
                if(used instanceof ScrollOfRemoveCurse&&curseUnits(h)==2&&from.detach(h.belongings.backpack)==null)
                    throw new IllegalStateException("Missing verified second curse scroll");
                p.beginPendingRead(h,used);
                h.spendFixedActionTime(0); // native unknown inventory selector opens at zero time
            } else if(used instanceof ScrollOfRemoveCurse){
                if(spirit==null)throw new IllegalStateException("Missing verified adjacent spirit");
                used.readAnimation(h);
                Reason.gainReason(h,10);
                Degrade.detach(h,Degrade.class);
                if(!spirit.cleanseForCoop(h))throw new IllegalStateException("Verified spirit changed in single authority event");
            } else {
                if(applyDirect(p,h,used))used.readAnimation(h);
                else h.spendFixedActionTime(0); // Committed no-turn read (failed teleport or lethal blast); never report consumed source as rejected.
            }
        } else {
            Item to=find(p,h,target);
            Scroll used=(Scroll)from.detach(h.belongings.backpack);
            if(used==null)return false;
            if(used instanceof ScrollOfRemoveCurse&&curseUnits(h)==2&&from.detach(h.belongings.backpack)==null)
                throw new IllegalStateException("Missing verified second curse scroll");
            applyTarget(h,used,to);
            p.itemAccess().invalidate(to);
        }
        p.itemAccess().invalidate(from);
        return true;
    }

    private static void applyTarget(Hero h,Scroll used,Item to){
        if(used instanceof ScrollOfUpgrade){
            used.readAnimation(h);
            if(((ScrollOfUpgrade)used).upgradeItem(h,to)!=to)
                throw new IllegalStateException("Unsupported replacement upgrade");
        } else if(used instanceof ScrollOfRemoveCurse){
            if(!ScrollOfRemoveCurse.cleanseOwnedItemForCoop(h,to))
                throw new IllegalStateException("Verified curse target changed in single authority event");
            used.readAnimation(h);
        } else if(used instanceof ScrollOfTransmutation){
            if(!ScrollOfTransmutation.transmuteForCoop(h,to)&&!used.collect(h.belongings.backpack))
                Dungeon.level.drop(used,h.pos);
            used.readAnimation(h);
        } else if(used instanceof ScrollOfIdentify){
            ScrollOfIdentify.IDItem(h,to);
            used.readAnimation(h);
        } else throw new IllegalStateException("Unsupported targeted scroll");
    }

    /** Original effects, without graphics callbacks or the single-player global
     * curUser. Map discovery is team knowledge, not team line of sight.
     * Effect visibility and self buffs use the actual reader. */
    private static boolean applyDirect(CoopParty party,Hero reader,Scroll scroll) {
        if(scroll instanceof ScrollOfMagicMapping){
            for(int cell=0;cell<Dungeon.level.length();cell++)if(Dungeon.level.discoverable[cell]){
                Dungeon.level.mapped[cell]=true;
                if((Terrain.flags[Dungeon.level.map[cell]]&Terrain.SECRET)!=0||Dungeon.level.hiddenTrapAt(cell))
                    Dungeon.level.discover(cell,reader);
                party.notePersonalMappedCell(reader,cell);
            }
            party.noteCoopMapping();
        }else if(scroll instanceof ScrollOfAntiMagic){
            Buff.affect(reader,MagicImmune.class,MagicImmune.DURATION);
        }else if(scroll instanceof ScrollOfMysticalEnergy){
            Buff.affect(reader,ArtifactRecharge.class).set(30).ignoreHornOfPlenty=false;
        }else if(scroll instanceof ScrollOfForesight){
            Buff.affect(reader,Foresight.class,Foresight.DURATION);
        }else if(scroll instanceof ScrollOfRecharging){
            Buff.affect(reader,Recharging.class,Recharging.DURATION);
        }else if(scroll instanceof ScrollOfLullaby){
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0]))
                if(reader.fieldOfView[mob.pos])Buff.affect(mob,Drowsy.class,Drowsy.DURATION);
            Buff.affect(reader,Drowsy.class,Drowsy.DURATION);
        }else if(scroll instanceof ScrollOfRage){
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0])){
                mob.beckon(reader.pos);
                if(mob.alignment!=Char.Alignment.ALLY&&reader.fieldOfView[mob.pos])
                    Buff.prolong(mob,Amok.class,5f);
                if(reader.hasTalent(Talent.PERSONAL_ATTACK)){
                    Buff.affect(mob,Vulnerable.class,5);
                    if(reader.pointsInTalent(Talent.PERSONAL_ATTACK)==2)Buff.affect(mob,Weakness.class,5);
                }
            }
        }else if(scroll instanceof ScrollOfTerror){
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0]))
                if(mob.alignment!=Char.Alignment.ALLY&&reader.fieldOfView[mob.pos])
                    Buff.affect(mob,Terror.class,Terror.DURATION).object=reader.id();
        }else if(scroll instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPrismaticImage){
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPrismaticImage.readForCoop(reader);
        }else if(scroll instanceof ScrollOfDivination){
            party.recordDivination(reader,ScrollOfDivination.revealForCoop(reader));
        }else if(scroll instanceof ScrollOfChallenge){
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0]))mob.beckon(reader.pos);
            Buff.affect(reader,ScrollOfChallenge.ChallengeArena.class).setup(reader.pos);
        }else if(scroll instanceof ScrollOfDread){
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0])){
                if(mob.alignment!=Char.Alignment.ALLY&&reader.fieldOfView[mob.pos]){
                    if(!mob.isImmune(Dread.class))Buff.affect(mob,Dread.class).object=reader.id();
                    else Buff.affect(mob,Terror.class,Terror.DURATION).object=reader.id();
                }
            }
        }else if(scroll instanceof ScrollOfPsionicBlast){
            java.util.ArrayList<Mob> targets=new java.util.ArrayList<>();
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0]))
                if(reader.fieldOfView[mob.pos])targets.add(mob);
            for(Mob mob:targets){
                mob.damageFromHeroCast(reader,Math.round(mob.HT/2f+mob.HP/2f),scroll,DamageTag.MAGICAL);
                if(mob.isAlive())Buff.prolong(mob,Blindness.class,Blindness.DURATION);
            }
            reader.damage(Math.max(0,Math.round(reader.HT*(0.5f*(float)Math.pow(0.9,targets.size())))),scroll,DamageTag.MAGICAL);
            if(party.incapacitated(reader)||!reader.isAlive())return false;
            Buff.prolong(reader,Blindness.class,Blindness.DURATION);
            Buff.prolong(reader,Weakness.class,Weakness.DURATION*5f);
        }else if(scroll instanceof ScrollOfTeleportation){
            return ScrollOfTeleportation.teleportScrollForCoop(reader);
        }else if(scroll instanceof ScrollOfRetribution){
            float missing=(reader.HT-reader.HP)/(float)reader.HT;
            float power=Math.min(4f,4.45f*missing);
            java.util.ArrayList<Mob> targets=new java.util.ArrayList<>();
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0]))
                if(reader.fieldOfView[mob.pos])targets.add(mob);
            for(Mob mob:targets){
                mob.damageFromHeroCast(reader,Math.round(mob.HT/10f+mob.HP*power*.225f),scroll,DamageTag.MAGICAL);
                if(mob.isAlive())Buff.prolong(mob,Blindness.class,Blindness.DURATION);
            }
            Buff.prolong(reader,Weakness.class,Weakness.DURATION);
            Buff.prolong(reader,Blindness.class,Blindness.DURATION);
        }else if(scroll instanceof ScrollOfMirrorImage){
            ScrollOfMirrorImage.spawnCoopImages(reader);
        }else throw new IllegalStateException("Unsupported direct scroll");
        return true;
    }
}
