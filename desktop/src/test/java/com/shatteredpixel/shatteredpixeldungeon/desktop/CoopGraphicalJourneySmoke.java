package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.ETERNAL_FIRE_WALL;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.ETERNAL_FIRE_HEAT;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/**
 * Two real graphical seats play a fixed, normally generated D1 using only
 * disclosed projection data and actual user action handlers. No authority
 * fixtures, hidden map, injected items, cleared mobs or direct coordinates.
 * This is a deterministic scripted journey, NOT complete human acceptance.
 */
public final class CoopGraphicalJourneySmoke {
    static int dist(int a,int b,int w){
        return Math.max(Math.abs(a%w-b%w),Math.abs(a/w-b/w));
    }
    static boolean stair(int t){return t==Terrain.ENTRANCE||t==Terrain.ENTRANCE_SP||t==Terrain.EXIT||t==Terrain.UNLOCKED_EXIT;}
    static boolean passable(int t){return t>=0&&t<Terrain.flags.length&&(Terrain.flags[t]&Terrain.PASSABLE)!=0;}
    static long damage(JsonValue f){
        return hero(f,0).get("runCombat").getLong("dealt")+hero(f,1).get("runCombat").getLong("dealt");
    }
    static long edge(int a,int b){return (((long)a)<<32)|(b&0xffffffffL);}
    /** Both clients can independently derive the same rest decision from
     * public hero condition and their disclosed safe local formation.
     * No healing, time, inventory or enemy is modified by the driver. */
    static boolean partyRest(JsonValue f,Routes route){return partyRest(f,route,2,3);}
    static boolean partyRest(JsonValue f,Routes route,int numerator,int denominator){
        if(!"EXPLORATION".equals(f.getString("mode","")))return false;
        JsonValue a=hero(f,0),b=hero(f,1);
        int ca=a.getInt("cell"),cb=b.getInt("cell");
        if(dist(ca,cb,route.w)>1||route.unsafe[ca]||route.unsafe[cb])return false;
        boolean injured=false;
        for(JsonValue h:new JsonValue[]{a,b}){
            if(!"ACTIVE".equals(h.getString("life"))||h.getInt("hunger",999)>=230)return false;
            boolean regen=false;
            for(JsonValue buff:h.get("buffs")){
                String name=buff.asString();
                if("Regeneration".equals(name))regen=true;
                if("Burning".equals(name)||"Ooze".equals(name)||"Poison".equals(name)||"Bleeding".equals(name)
                        ||"LockedFloor".equals(name)||"Corrosion".equals(name))return false;
            }
            if(!regen)return false;
            injured|=h.getInt("hp")*denominator<h.getInt("maxHp")*numerator;
        }
        return injured;
    }
    /** Publicly identified/native legal targets only. Once a real non-cloth
     * armor is equipped, keep its upgrade level within one of the weapon's.
     * Previously every upgrade went to damage, leaving the front line brittle. */
    static int upgradeScore(JsonValue f,JsonValue item){
        int slot=item.getInt("equippedSlot",0),tier=item.getInt("equipmentTier",0);
        if(slot==1)return 200+tier;
        if(slot!=3)return tier;
        int weaponLevel=0;
        for(JsonValue worn:f.get("inventory"))if(worn.getInt("equippedSlot",0)==1)
            weaponLevel=worn.getInt("displayedLevel",0);
        return (tier>=2&&weaponLevel>item.getInt("displayedLevel",0)?250:150)+tier;
    }
    static JsonValue upgradeTarget(JsonValue f){
        JsonValue best=null;
        for(JsonValue item:f.get("inventory"))if(item.getBoolean("upgradeTargetAllowed",false)
                &&(item.getInt("equippedSlot",0)==1||item.getInt("equippedSlot",0)==3)
                &&(best==null||upgradeScore(f,item)>upgradeScore(f,best)))best=item;
        return best;
    }
    static int knownHealingStock(JsonValue f){
        int stock=0;
        JsonValue inventory=f.get("inventory");
        if(inventory!=null)for(JsonValue i:inventory)
            if("PotionOfHealing".equals(i.getString("knownType","")))stock+=i.getInt("quantity",0);
        return stock;
    }
    /** Drop only on an empty safe square with a disclosed way to step
     * aside. Never hand a potion over in combat or consume the last reserve. */
    static int donationStep(JsonValue f,Routes route,int slot,int mateStock){
        JsonValue me=hero(f,slot),mate=hero(f,1-slot);
        int pos=me.getInt("cell"),other=mate.getInt("cell");
        if(mateStock!=0||knownHealingStock(f)<2||!"EXPLORATION".equals(f.getString("mode"))
                ||!"ACTIVE".equals(me.getString("life"))||!"ACTIVE".equals(mate.getString("life"))
                ||me.getInt("hp")*4<me.getInt("maxHp")*3||dist(pos,other,route.w)!=1
                ||route.unsafe[pos]||route.unsafe[other]||stair(route.terrain[pos])||heapAt(f,pos)!=null)return -1;
        for(int c=0;c<route.distance.length;c++)if(route.distance[c]==1&&!route.unsafe[c]
                &&!stair(route.terrain[c])&&heapAt(f,c)==null&&dist(c,other,route.w)<=2)return c;
        return -1;
    }
    static class Routes {
        final int w,h,src;
        final int[] terrain,distance,first;
        final boolean[] occupied,unsafe,aquaticRisk;
        final int[] hazardMask,aquaticDistance;
        Routes(JsonValue f,int slot,Set<Long> reject,boolean ignorePartner){
            this(f,slot,reject,ignorePartner,false);
        }
        // Relax only explicitly disclosed active trap terrain. A committed
        // adjacent click still hits the real authority and triggers the trap.
        // Never relax unknown terrain, pits, moving actors or active blobs.
        Routes(JsonValue f,int slot,Set<Long> reject,boolean ignorePartner,boolean allowTrap){
            this(f,slot,reject,ignorePartner,allowTrap,false);
        }
        // Confusion gas can disrupt a step but does not itself damage HP.
        // Permit it only for an explicit escape route; all other active
        // hazard bits remain impassable to this route calculation.
        Routes(JsonValue f,int slot,Set<Long> reject,boolean ignorePartner,boolean allowTrap,boolean allowConfusion){
            this(f,slot,reject,ignorePartner,allowTrap,allowConfusion,false);
        }
        Routes(JsonValue f,int slot,Set<Long> reject,boolean ignorePartner,boolean allowTrap,boolean allowConfusion,boolean escapeAquatic){
            w=f.getInt("width");h=f.getInt("height");src=hero(f,slot).getInt("cell");
            terrain=f.get("terrain").asIntArray();distance=new int[terrain.length];first=new int[terrain.length];
            Arrays.fill(distance,-1);Arrays.fill(first,-1);
            occupied=new boolean[terrain.length];unsafe=new boolean[terrain.length];aquaticRisk=new boolean[terrain.length];hazardMask=new int[terrain.length];aquaticDistance=new int[terrain.length];Arrays.fill(aquaticDistance,Integer.MAX_VALUE);
            for(JsonValue e:f.get("entities")){
                int at=e.getInt("cell");
                if(at!=src&&at>=0&&at<terrain.length&&!"LOST".equals(e.getString("life",""))
                        &&!(ignorePartner&&e.getInt("slot",-1)==1-slot))occupied[at]=true;
            }
            JsonValue hazards=f.get("hazards");
            for(int i=0;i<hazards.size;i+=2){
                int c=hazards.getInt(i),mask=hazards.getInt(i+1);
                hazardMask[c]=mask;unsafe[c]=mask!=0;
            }
            // A piranha has native speed 2. Model its next two *water*
            // steps and the adjoining bank, using only visible actors and
            // disclosed water. Avoid trading melee beside an optional pool.
            for(JsonValue e:f.get("entities"))if(e.getBoolean("hostile",false)
                    &&"Piranha".equals(e.getString("type",""))&&e.getInt("hp")>0&&visible(f,e.getInt("cell"))){
                int at=e.getInt("cell");
                ArrayDeque<Integer> fish=new ArrayDeque<>();fish.add(at);
                int[] reach=new int[terrain.length];Arrays.fill(reach,-1);reach[at]=0;
                while(!fish.isEmpty()){
                    int p=fish.remove(),n=reach[p];
                    for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                        int x=p%w+dx,y=p/w+dy;
                        if(x<=0||x>=w-1||y<=0||y>=h-1)continue;
                        int c=x+y*w;
                        aquaticDistance[c]=Math.min(aquaticDistance[c],n);
                        if(n<2&&reach[c]<0&&terrain[c]==Terrain.WATER){
                            reach[c]=n+1;fish.add(c);
                        }
                    }
                }
            }
            for(int c=0;c<terrain.length;c++)if(aquaticDistance[c]!=Integer.MAX_VALUE)unsafe[c]=aquaticRisk[c]=true;
            ArrayDeque<Integer> q=new ArrayDeque<>();q.add(src);distance[src]=0;first[src]=src;
            while(!q.isEmpty()){
                int p=q.remove();
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                    int x=p%w+dx,y=p/w+dy,c=x+y*w;
                    if(x<=0||x>=w-1||y<=0||y>=h-1||distance[c]>=0||occupied[c]||(!escapeAquatic&&aquaticRisk[c])||(hazardMask[c]!=0&&!(allowConfusion&&hazardMask[c]==2097152))
                            ||!(passable(terrain[c])||(allowTrap&&terrain[c]==Terrain.TRAP))
                            ||reject.contains(edge(p,c)))continue;
                    // No unknown cells. Ordinary route search excludes active
                    // traps too; an explicit last-resort plan can cross one.
                    distance[c]=distance[p]+1;first[c]=p==src?c:first[p];q.add(c);
                }
            }
        }
        int adjacent(int target){
            int best=-1;
            for(int c=0;c<distance.length;c++)if(distance[c]>=0&&dist(c,target,w)==1
                    &&(best<0||distance[c]<distance[best]))best=c;
            return best<0?-1:first[best];
        }
        // Disclosed-only cooperation: flank a threat pinned on the other
        // player. If the companion blocks the only approach corridor and is
        // injured, free a safe retreat square instead of waiting in its way.
        boolean blockedByHeap(JsonValue frame,int c){
            JsonValue heap=heapAt(frame,c);
            return heap!=null&&!"HEAP".equals(heap.getString("type"));
        }
        int supportStep(int foe,int mate,boolean injuredMate,JsonValue frame){
            if(dist(mate,foe,w)>1||dist(src,foe,w)<=1)return -1;
            int best=adjacent(foe);
            if(best>=0&&best!=src&&!blockedByHeap(frame,best))return best;
            if(!injuredMate||dist(src,mate,w)!=1)return -1;
            best=-1;int score=Integer.MIN_VALUE;
            for(int c=0;c<terrain.length;c++)if(distance[c]==1&&!stair(terrain[c])
                    &&!blockedByHeap(frame,c)&&dist(c,foe,w)>1&&dist(c,mate,w)>=dist(src,mate,w)){
                int value=dist(c,foe,w)*8+dist(c,mate,w)*3;
                if(value>score){score=value;best=c;}
            }
            return best;
        }
        // Find a nearby disclosed firing angle instead of going back into
        // the square a wounded frontline hero needs to retreat through.
        int rangedSupportStep(JsonValue frame,int foe,int mate){
            if(!visible(frame,foe)||dist(src,foe,w)<=1)return -1;
            int best=-1,score=Integer.MAX_VALUE;
            for(int c=0;c<terrain.length;c++){
                if(distance[c]<=0||distance[c]>3||dist(c,foe,w)<=1||dist(c,foe,w)>7
                        ||dist(c,mate,w)>3||stair(terrain[c])||blockedByHeap(frame,c)
                        ||blockedByHeap(frame,first[c])||!clearShot(frame,c,foe))continue;
                boolean threatened=false;
                for(JsonValue enemy:frame.get("entities"))if(enemy.getBoolean("hostile",false)&&enemy.getInt("hp",0)>0
                        &&visible(frame,enemy.getInt("cell"))&&dist(c,enemy.getInt("cell"),w)<=1){threatened=true;break;}
                if(threatened)continue;
                int value=distance[c]*100+dist(c,mate,w)*10+dist(c,foe,w);
                if(value<score){score=value;best=first[c];}
            }
            return best;
        }
        // Known geometry only: a teammate/current entity is not reliable cover.
        int rangedCoverStep(JsonValue frame,int foe,int mate){
            if(!visible(frame,foe)||dist(src,foe,w)<=1||!clearShot(frame,foe,src))return -1;
            int best=-1,score=Integer.MAX_VALUE;
            for(int c=0;c<terrain.length;c++)if(distance[c]==1&&visible(frame,c)&&!stair(terrain[c])
                    &&!blockedByHeap(frame,c)&&dist(c,foe,w)>1&&knownTerrainCover(frame,foe,c)){
                boolean threatened=false;
                for(JsonValue e:frame.get("entities"))if(e.getBoolean("hostile",false)&&e.getInt("hp",0)>0
                        &&visible(frame,e.getInt("cell"))&&dist(c,e.getInt("cell"),w)<=1){threatened=true;break;}
                if(threatened)continue;
                int value=dist(c,mate,w)*10-dist(c,foe,w);
                if(value<score){score=value;best=c;}
            }
            return best;
        }
        // Ordinary melee encounters: advance a healthy front player when
        // an occupied one-tile corridor prevents the rear player's attack.
        // Return src to hold the rendezvous instead of oscillating backward.
        int combatCorridorStep(JsonValue frame,int foe,int mate,boolean ownHealthy,boolean mateHealthy){
            int separation=dist(src,mate,w);
            if(!ownHealthy||!mateHealthy||separation<=1)return -1;
            int ownRange=dist(src,foe,w),mateRange=dist(mate,foe,w);
            if(ownRange<mateRange){
                int approach=adjacent(foe);
                if(separation<=2&&approach>=0&&approach!=src&&!blockedByHeap(frame,approach))return approach;
                // Only hold forward if the other seat has a disclosed legal
                // path toward this square; otherwise normal regroup applies.
                int mateSlot=hero(frame,0).getInt("cell")==mate?0:1;
                Routes rear=new Routes(frame,mateSlot,Collections.emptySet(),false);
                if(separation>=3&&rear.adjacent(src)>=0)return src;
            }else if(ownRange>mateRange){
                int regroup=adjacent(mate);
                if(regroup>=0&&regroup!=src&&!blockedByHeap(frame,regroup))return regroup;
            }
            return -1;
        }
        boolean holdRetreatLane(int foe,int mate,boolean wounded){
            return wounded&&dist(mate,foe,w)==1&&dist(src,mate,w)==2&&dist(src,foe,w)>1;
        }
        // Only preserve the opened lane when the front hero is actually
        // retreating at critical health (or in a boss encounter). The D7
        // skeleton regression showed the rear walking out and immediately
        // returning to the only escape cell before the front could move.
        boolean keepCriticalRetreatLane(int foe,int mate,boolean wounded,boolean bossFloor,boolean critical,int support){
            return (bossFloor||critical)&&holdRetreatLane(foe,mate,wounded)
                    &&(support<0||dist(support,mate,w)==1&&dist(support,foe,w)>1);
        }
        // When health is critical, leaving melee takes precedence over
        // holding formation. Never kite into another personally visible
        // hostile or an active hazard; regroup after survival is secured.
        int emergencyRetreat(JsonValue frame,int foe,int mate){return emergencyRetreat(frame,foe,mate,false);}
        int emergencyRetreat(JsonValue frame,int foe,int mate,boolean boss){
            int best=-1,score=Integer.MIN_VALUE;
            for(int c=0;c<terrain.length;c++)if(distance[c]==1&&!stair(terrain[c])
                    &&!blockedByHeap(frame,c)&&dist(c,foe,w)>1){
                int nearest=Integer.MAX_VALUE;
                for(JsonValue e:frame.get("entities"))if(e.getBoolean("hostile",false)
                        &&e.getInt("hp",0)>0&&visible(frame,e.getInt("cell"))){
                    nearest=Math.min(nearest,dist(c,e.getInt("cell"),w));
                }
                if(nearest<=1)continue;
                // Among comparably safe tiles, prefer a retreat toward
                // the companion. Safety comes first: a tile one step
                // from any disclosed hostile is always rejected above.
                int value=Math.min(3,nearest)*1000-dist(c,mate,w)*40+dist(c,foe,w)*8;
                if(value>score){score=value;best=c;}
            }
            return best;
        }
        // A short disclosed rescue approach takes precedence over retreat
        // only when the rescuer actually has a known potion, enough time and
        // a safe next square. Never run blindly into a lethal adjacent enemy.
        int rescueApproach(JsonValue frame,int slot){
            JsonValue mate=hero(frame,1-slot);
            if(!"DOWNED".equals(mate.getString("life",""))||dist(src,mate.getInt("cell"),w)<=1)return -1;
            boolean potion=false;
            for(JsonValue item:frame.get("inventory")){
                if("PotionOfHealing".equals(item.getString("knownType",""))&&item.getInt("quantity",0)>0
                        &&item.getBoolean("drinkAllowed",false)){potion=true;break;}
            }
            if(!potion)return -1;
            float budget=mate.getFloat("bleedoutDeadline",-1)-frame.getFloat("decisionTime",frame.getFloat("time",0))
                    -com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.RESCUE_TIME;
            int best=-1,steps=Integer.MAX_VALUE;
            for(int c=0;c<distance.length;c++)if(distance[c]>0&&distance[c]<=budget+0.0001f
                    &&dist(c,mate.getInt("cell"),w)==1&&distance[c]<steps
                    &&!stair(terrain[first[c]])&&!blockedByHeap(frame,first[c])){
                boolean threatened=false;
                for(JsonValue enemy:frame.get("entities"))if(enemy.getBoolean("hostile",false)&&enemy.getInt("hp",0)>0
                        &&visible(frame,enemy.getInt("cell"))&&dist(first[c],enemy.getInt("cell"),w)<=1){threatened=true;break;}
                if(threatened)continue;
                steps=distance[c];best=first[c];
            }
            return best;
        }
        int unknown(int at){
            int count=0;for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int x=at%w+dx,y=at/w+dy;if(x>0&&x<w-1&&y>0&&y<h-1&&terrain[x+y*w]<0)count++;
            }
            return count;
        }
        int frontier(int[] visits){
            // First seek real information. Walking around every already
            // disclosed tile before a doorway wastes food, time and health.
            // Fall back to visiting known floor only when no new-information
            // frontier is reachable, preserving secret room/search coverage.
            for(int pass=0;pass<2;pass++){
                int best=-1,score=Integer.MAX_VALUE;
                for(int c=0;c<distance.length;c++){
                    if(distance[c]<=0||visits[c]>0||stair(terrain[c])||terrain[c]==Terrain.TRAP)continue;
                    int unknown=unknown(c);
                    if(pass==0&&unknown==0)continue;
                    int priority=distance[c]*12-unknown*5;
                    if(terrain[c]==Terrain.DOOR)priority-=18;
                    if(terrain[c]==Terrain.HIGH_GRASS)priority-=4;
                    if(priority<score){score=priority;best=c;}
                }
                if(best>=0)return first[best];
            }
            return -1;
        }
        boolean wallAdjacent(int c){
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int x=c%w+dx,y=c/w+dy;
                if((dx!=0||dy!=0)&&x>0&&x<w-1&&y>0&&y<h-1&&(terrain[x+y*w]==Terrain.WALL||terrain[x+y*w]==Terrain.WALL_DECO))return true;
            }
            return false;
        }
        int searchPosition(boolean[] searched){
            int best=-1;
            for(int c=0;c<distance.length;c++)if(distance[c]>=0&&!searched[c]&&wallAdjacent(c)
                    &&(best<0||distance[c]<distance[best]))best=c;
            return best<0?-1:first[best];
        }
        int sideStep(int leader,int exit){
            int best=-1,score=Integer.MIN_VALUE;
            for(int c=0;c<distance.length;c++)if(distance[c]==1&&c!=exit){
                int s=dist(c,leader,w)*5;
                if(terrain[c]==Terrain.DOOR)s-=15;
                if(unknown(c)>0)s+=2;
                if(s>score){score=s;best=c;}
            }
            return best;
        }
        // This route instance may cross disclosed aquatic danger only to
        // escape it. Prefer a safe boundary; if not known, take one step
        // that improves the current distance from the visible fish.
        int escapeAquatic(int mate){
            int best=-1,score=Integer.MAX_VALUE;
            for(int c=0;c<distance.length;c++)if(distance[c]>0&&!unsafe[c]&&!stair(terrain[c])){
                int next=first[c],danger=aquaticRisk[next]?3-aquaticDistance[next]:0;
                int value=distance[c]*100+danger*30+dist(c,mate,w);
                if(value<score){score=value;best=c;}
            }
            if(best>=0)return first[best];
            for(int c=0;c<distance.length;c++)if(distance[c]==1&&!stair(terrain[c])&&aquaticDistance[c]>aquaticDistance[src]){
                int value=(aquaticRisk[c]?3-aquaticDistance[c]:0)*30+dist(c,mate,w);
                if(value<score){score=value;best=c;}
            }
            return best;
        }
        // A disclosed leap splash can require multiple steps. Traverse only
        // the currently announced boss mask on the way to a known safe cell;
        // prefer the shortest escape even if it initially approaches the boss.
        int escapeBoss(JsonValue frame,Set<Long> rejected,int boss){
            return escapeHazard(frame,rejected,boss,4194304|8388608);
        }
        int escapeEternalHeat(JsonValue frame,Set<Long> rejected){
            return escapeHazard(frame,rejected,-1,ETERNAL_FIRE_HEAT);
        }
        int escapeToxicCloud(JsonValue frame,Set<Long> rejected){
            // Only allow poison/cold overlap when already inside a toxic cloud.
            // Never enter an unrelated damaging blob or an unobserved square.
            return (hazardMask[src]&4)!=0&&(hazardMask[src]&~20)==0
                    ?escapeHazard(frame,rejected,-1,20):-1;
        }
        private int escapeHazard(JsonValue frame,Set<Long> rejected,int boss,int allowedMask){
            int[] steps=new int[terrain.length],next=new int[terrain.length];
            Arrays.fill(steps,-1);Arrays.fill(next,-1);
            ArrayDeque<Integer> open=new ArrayDeque<>();open.add(src);steps[src]=0;
            int best=-1,bestCost=Integer.MAX_VALUE;
            while(!open.isEmpty()){
                int c=open.removeFirst();
                if(steps[c]>0&&hazardMask[c]==0){
                    int cost=steps[c]*1000-(boss<0?0:dist(c,boss,w));
                    if(cost<bestCost){bestCost=cost;best=next[c];}
                    continue;
                }
                if(steps[c]>=6)continue;
                for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
                    if(x==0&&y==0)continue;
                    int nx=c%w+x,ny=c/w+y;
                    if(nx<=0||nx>=w-1||ny<=0||ny>=h-1)continue;
                    int d=ny*w+nx;
                    if(steps[d]>=0||occupied[d]||aquaticRisk[d]||(hazardMask[d]&~allowedMask)!=0
                            ||!passable(terrain[d])||stair(terrain[d])||terrain[d]==Terrain.TRAP
                            ||blockedByHeap(frame,d)||rejected.contains(edge(c,d)))continue;
                    steps[d]=steps[c]+1;next[d]=c==src?d:next[c];open.add(d);
                }
            }
            return best;
        }
        int escapeConfusion(int mate,int[] visits){
            int best=-1,score=Integer.MAX_VALUE;
            for(int c=0;c<distance.length;c++)if(distance[c]>0&&!unsafe[c]&&!stair(terrain[c])){
                int value=distance[c]*100+dist(c,mate,w);
                if(value<score){score=value;best=c;}
            }
            if(best>=0)return first[best];
            // If the safe boundary has not been observed yet, take one
            // genuine known neighbor toward the mate/unobserved frontier.
            for(int c=0;c<distance.length;c++)if(distance[c]==1&&!stair(terrain[c])){
                int value=dist(c,mate,w)*2+visits[c]*6-unknown(c)*3;
                if(value<score){score=value;best=c;}
            }
            return best;
        }
        String localDiagnostic(){
            StringBuilder out=new StringBuilder("neighbors");
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int x=src%w+dx,y=src/w+dy;
                if(x<=0||x>=w-1||y<=0||y>=h-1||(dx==0&&dy==0))continue;
                int at=x+y*w;
                out.append(" ").append(at).append(":t=").append(terrain[at]).append(",hazard=").append(unsafe[at])
                    .append(",occupied=").append(occupied[at]).append(",reach=").append(distance[at]);
            }
            return out.toString();
        }
        int exit(){
            int best=-1;
            for(int c=0;c<terrain.length;c++)if(terrain[c]==Terrain.EXIT||terrain[c]==Terrain.UNLOCKED_EXIT){
                if(best<0||distance[c]>=0&&(distance[best]<0||distance[c]<distance[best]))best=c;
            }
            return best;
        }
    }
    static boolean visible(JsonValue f,int c){
        return c>=0&&c<f.getString("personalFov").length()&&f.getString("personalFov").charAt(c)=='1';
    }
    static boolean clearShot(JsonValue f,int from,int to){
        int w=f.getInt("width"),x=from%w,y=from/w,tx=to%w,ty=to/w;
        int dx=Math.abs(tx-x),dy=-Math.abs(ty-y),sx=x<tx?1:-1,sy=y<ty?1:-1,error=dx+dy;
        while(x!=tx||y!=ty){
            int e=2*error;if(e>=dy){error+=dy;x+=sx;}if(e<=dx){error+=dx;y+=sy;}
            int c=x+y*w;if(c==to)return true;
            int t=f.get("terrain").getInt(c);
            if(t<0||(Terrain.flags[t]&(Terrain.LOS_BLOCKING|Terrain.SOLID))!=0)return false;
            for(JsonValue other:f.get("entities"))if(other.getInt("cell")==c&&!"LOST".equals(other.getString("life","")))return false;
        }
        return false;
    }
    static boolean knownTerrainCover(JsonValue f,int from,int to){
        int w=f.getInt("width"),x=from%w,y=from/w,tx=to%w,ty=to/w;
        int dx=Math.abs(tx-x),dy=-Math.abs(ty-y),sx=x<tx?1:-1,sy=y<ty?1:-1,error=dx+dy;
        while(x!=tx||y!=ty){
            int e=2*error;if(e>=dy){error+=dy;x+=sx;}if(e<=dx){error+=dx;y+=sy;}
            int c=x+y*w;if(c==to)return false;
            int t=f.get("terrain").getInt(c);
            if(t<0)return false;
            if((Terrain.flags[t]&(Terrain.LOS_BLOCKING|Terrain.SOLID))!=0)return true;
        }
        return false;
    }
    static JsonValue enemy(JsonValue f,int slot,boolean adjacent){
        int at=hero(f,slot).getInt("cell"),w=f.getInt("width");
        JsonValue best=null;int score=Integer.MAX_VALUE;
        for(JsonValue e:f.get("entities"))if(e.getBoolean("hostile")&&e.getInt("hp")>0&&visible(f,e.getInt("cell"))){
            int d=dist(at,e.getInt("cell"),w);
            if(adjacent&&d!=1)continue;
            // Original piranhas stay in water. Do not chase an optional fish room.
            if("Piranha".equals(e.getString("type",""))&&d>1)continue;
            int s=d*200+e.getInt("hp");
            if(s<score){score=s;best=e;}
        }
        return best;
    }
    /** The healthy seat can knowingly take a hit to remove a visible threat
     * about to strike a critically wounded ally. No hidden target inference. */
    static JsonValue criticalAllyThreat(JsonValue f,int slot){
        JsonValue own=hero(f,slot),mate=hero(f,1-slot);
        if(!"ACTIVE".equals(mate.getString("life",""))||mate.getInt("hp")*3>mate.getInt("maxHp")
                ||own.getInt("hp")*3<own.getInt("maxHp")*2)return null;
        int src=own.getInt("cell"),other=mate.getInt("cell"),w=f.getInt("width");
        JsonValue best=null;int score=Integer.MAX_VALUE;
        for(JsonValue e:f.get("entities")){
            int c=e.getInt("cell"),d=dist(src,c,w);
            if(!e.getBoolean("hostile",false)||e.getInt("hp",0)<=0||dist(other,c,w)!=1||d>7
                    ||!visible(f,c)||!clearShot(f,src,c))continue;
            int value=e.getInt("hp")*10+d;
            if(value<score){score=value;best=e;}
        }
        return best;
    }
    static String map(JsonValue f){
        int w=f.getInt("width"),h=f.getInt("height");
        StringBuilder out=new StringBuilder();
        boolean[] hazard=new boolean[w*h];
        JsonValue hazards=f.get("hazards");
        for(int i=0;i<hazards.size;i+=2)hazard[hazards.getInt(i)]=true;
        for(int y=0;y<h;y++){
            for(int x=0;x<w;x++){
                int c=x+y*w,t=f.get("terrain").getInt(c);
                char ch=t<0?'?':hazard[c]?'!':t==Terrain.TRAP?'^':t==Terrain.DOOR?'+':t==Terrain.LOCKED_DOOR?'L':
                    t==Terrain.EXIT||t==Terrain.UNLOCKED_EXIT?'>':t==Terrain.ENTRANCE?'<':
                    passable(t)?'.':'#';
                for(JsonValue e:f.get("entities"))if(e.getInt("cell")==c)
                    ch=e.getInt("slot",-1)==0?'A':e.getInt("slot",-1)==1?'B':e.getBoolean("hostile")?'m':ch;
                out.append(ch);
            }
            out.append('\n');
        }
        return out.toString();
    }
    /** Small disclosed-frame route check; separate from real graphical acceptance. */
    static void aquaticPlannerSmoke(){
        int w=11,h=11,src=5*w+4,fish=5*w+7,mate=5*w+2;
        int[] tiles=new int[w*h];Arrays.fill(tiles,Terrain.EMPTY);
        for(int x=4;x<=7;x++)tiles[5*w+x]=Terrain.WATER;
        for(int x=0;x<w;x++){tiles[x]=Terrain.WALL;tiles[(h-1)*w+x]=Terrain.WALL;}
        for(int y=0;y<h;y++){tiles[y*w]=Terrain.WALL;tiles[y*w+w-1]=Terrain.WALL;}
        char[] fov=new char[tiles.length];Arrays.fill(fov,'1');
        String base="{width:"+w+",height:"+h+",terrain:"+Arrays.toString(tiles)
                +",hazards:["+(src-1)+",2],entities:[{slot:0,cell:"+src+",life:ACTIVE},{slot:1,cell:"+mate
                +",life:ACTIVE},{cell:"+fish+",type:Piranha,hp:30,hostile:true}],personalFov:";
        JsonValue frame=new com.badlogic.gdx.utils.JsonReader().parse(base+(char)34+new String(fov)+(char)34+"}");
        Routes strict=new Routes(frame,0,Collections.emptySet(),false);
        check(strict.aquaticRisk[src]&&strict.aquaticDistance[src]==2,"native speed-two water/shore risk");
        check(strict.distance[src+1]<0&&!strict.aquaticRisk[8*w+8],"avoid pool, not unrelated dry floor");
        Routes escape=new Routes(frame,0,Collections.emptySet(),false,false,false,true);
        int step=escape.escapeAquatic(mate);
        check(step>=0&&dist(src,step,w)==1&&!escape.unsafe[step]&&step!=src-1,"escape toward bank, not known fire");
        fov[fish]='0';
        Routes hidden=new Routes(new com.badlogic.gdx.utils.JsonReader().parse(base+(char)34+new String(fov)+(char)34+"}"),0,Collections.emptySet(),false);
        check(!hidden.aquaticRisk[src],"no prediction from personally hidden hostile");
        System.out.println("PASS disclosed aquatic danger/escape route: no hidden intelligence");
        // Entire known room and a corridor to one real fog frontier. Nearer
        // unused known squares must not distract the explorer from that door.
        int[] room=new int[w*h];Arrays.fill(room,Terrain.WALL);
        for(int y=3;y<=7;y++)for(int x=2;x<=6;x++)room[y*w+x]=Terrain.EMPTY;
        room[5*w+7]=Terrain.DOOR;room[5*w+8]=-1;
        int from=5*w+4;int[] visits=new int[room.length];visits[from]=1;
        JsonValue fog=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",terrain:"+Arrays.toString(room)
                +",hazards:[],entities:[{slot:0,cell:"+from+",life:ACTIVE},{slot:1,cell:"+(7*w+2)+",life:ACTIVE}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        Routes route=new Routes(fog,0,Collections.emptySet(),false);
        int next=route.frontier(visits);
        check(next==route.first[5*w+7]&&next%w>from%w,"disclosed frontier takes priority over known-room filler");
        room[5*w+8]=Terrain.WALL;
        fog.get("terrain").get(5*w+8).set((long)Terrain.WALL,null);
        check(new Routes(fog,0,Collections.emptySet(),false).frontier(visits)>=0,"fallback still surveys known floor");
        System.out.println("PASS information-first route, fallback for native secret exploration");
        int[] corridor=new int[w*h];Arrays.fill(corridor,Terrain.WALL);
        int front=5*w+4,back=6*w+4,foe=4*w+4,escapeCell=7*w+4;
        for(int y=4;y<=7;y++)corridor[y*w+4]=Terrain.EMPTY;
        JsonValue corridorFrame=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",terrain:"+Arrays.toString(corridor)
                +",hazards:[],heaps:[],entities:[{slot:0,cell:"+back+",life:ACTIVE},{slot:1,cell:"+front+
                ",life:ACTIVE},{slot:-1,cell:"+foe+",life:ACTIVE,hp:35,hostile:true,type:WarriorBoss}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        Routes blocked=new Routes(corridorFrame,0,Collections.emptySet(),false);
        check(blocked.adjacent(foe)<0&&blocked.supportStep(foe,front,true,corridorFrame)==escapeCell
                &&blocked.supportStep(foe,front,false,corridorFrame)<0,"injured front hero receives actual retreat space");
        corridorFrame.get("terrain").get(5*w+5).set((long)Terrain.EMPTY,null);
        Routes flank=new Routes(corridorFrame,0,Collections.emptySet(),false);
        check(flank.supportStep(foe,front,true,corridorFrame)==5*w+5,"safe flank is preferred to stepping away");
        System.out.println("PASS disclosed corridor support: flank or open retreat space");
        JsonValue assist=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",terrain:"
                +Arrays.toString(room)+",hazards:[],entities:[{slot:0,cell:"+(5*w+3)+",life:ACTIVE,hp:20,maxHp:20},"
                +"{slot:1,cell:"+(4*w+5)+",life:ACTIVE,hp:2,maxHp:20},"
                +"{cell:"+(5*w+2)+",hp:3,hostile:true,type:Rat},"
                +"{cell:"+(5*w+5)+",hp:6,hostile:true,type:Gnoll}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        JsonValue help=criticalAllyThreat(assist,0);
        check(help!=null&&help.getInt("cell")==5*w+5,"healthy ranged ally prioritizes visible lethal threat over own unrelated adjacent rat");
        hero(assist,0).get("hp").set(6L,null);
        check(criticalAllyThreat(assist,0)==null,"do not sacrifice an already wounded helper");
        System.out.println("PASS targeted emergency cover for critically injured ally");

        corridorFrame.get("entities").get(0).get("cell").set((long)escapeCell,null);
        Routes rear=new Routes(corridorFrame,0,Collections.emptySet(),false);
        check(rear.holdRetreatLane(foe,front,true)&&!rear.holdRetreatLane(foe,front,false),"rear holds space two tiles from injured frontline hero");
        check(rear.keepCriticalRetreatLane(foe,front,true,false,true,-1)
                &&rear.keepCriticalRetreatLane(foe,front,true,false,true,back)
                &&!rear.keepCriticalRetreatLane(foe,front,true,false,false,-1)
                &&!rear.keepCriticalRetreatLane(foe,front,true,false,true,foe),
                "ordinary critical encounter preserves freed retreat cell but never blocks a real flank");
        System.out.println("PASS D7 critical ally retreat lane does not oscillate in ordinary combat");
        corridorFrame.get("terrain").get(6*w+5).set((long)Terrain.EMPTY,null);
        corridorFrame.get("terrain").get(6*w+6).set((long)Terrain.EMPTY,null);
        corridorFrame.get("terrain").get(4*w+5).set((long)Terrain.EMPTY,null);
        Routes angle=new Routes(corridorFrame,0,Collections.emptySet(),false);
        int shot=angle.rangedSupportStep(corridorFrame,foe,front);
        check(shot>=0&&angle.distance[shot]==1&&shot!=front,"disclosed firing angle uses actual legal first step");
        corridorFrame.get("entities").get(0).get("cell").set((long)back,null);
        corridorFrame.get("terrain").get(6*w+5).set((long)Terrain.WALL,null);
        corridorFrame.get("terrain").get(6*w+6).set((long)Terrain.WALL,null);
        corridorFrame.get("terrain").get(4*w+5).set((long)Terrain.WALL,null);
        System.out.println("PASS nearby ranged firing angle and wounded ally retreat lane");
        // D7 DM100: a wounded seat standing in a clear firing line must
        // prefer actual wall cover rather than waiting for a distant mate.
        int[] coverMap=new int[w*h];Arrays.fill(coverMap,Terrain.WALL);
        int ranged=3*w+3,exposed=6*w+3,shelter=6*w+4,farMate=7*w+5;
        for(int y=3;y<=7;y++)coverMap[y*w+3]=Terrain.EMPTY;
        coverMap[shelter]=coverMap[farMate]=Terrain.EMPTY;
        JsonValue coverFrame=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",terrain:"+Arrays.toString(coverMap)
                +",hazards:[],heaps:[],entities:[{slot:0,cell:"+exposed+",life:ACTIVE},{slot:1,cell:"+farMate
                +",life:ACTIVE},{slot:-1,cell:"+ranged+",life:ACTIVE,hp:20,hostile:true,type:DM100}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        check(new Routes(coverFrame,0,Collections.emptySet(),false).rangedCoverStep(coverFrame,ranged,farMate)==shelter,
                "wounded ranged target takes disclosed adjacent wall cover");
        coverFrame.get("terrain").get(5*w+4).set(-1L,null);
        check(new Routes(coverFrame,0,Collections.emptySet(),false).rangedCoverStep(coverFrame,ranged,farMate)<0,
                "unknown ray terrain is not reliable cover");
        System.out.println("PASS D7 DM100 emergency cover with only disclosed geometry");
        // Exact healthy single-width corridor pattern that stalled D3:
        // the front oscillated between distances one and two from its mate
        // because neither seat could lead past the blocked attack route.
        int[] lane=new int[w*h];Arrays.fill(lane,Terrain.WALL);
        int trailing=5*w+2,leading=5*w+4,target=5*w+8;
        for(int x=2;x<=8;x++)lane[5*w+x]=Terrain.EMPTY;
        JsonValue laneFrame=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",terrain:"+Arrays.toString(lane)
                +",hazards:[],heaps:[],entities:[{slot:0,cell:"+trailing+",life:ACTIVE},{slot:1,cell:"+leading
                +",life:ACTIVE},{slot:-1,cell:"+target+",life:ACTIVE,hp:10,hostile:true,type:Rat}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        Routes lead=new Routes(laneFrame,1,Collections.emptySet(),false);
        check(lead.combatCorridorStep(laneFrame,target,trailing,true,true)==leading+1,"healthy front advances instead of reversing");
        check(lead.combatCorridorStep(laneFrame,target,trailing,false,true)<0,"wounded front may regroup rather than lead");
        laneFrame.get("entities").get(1).get("cell").set((long)(leading+1),null);
        Routes tail=new Routes(laneFrame,0,Collections.emptySet(),false);
        check(tail.combatCorridorStep(laneFrame,target,leading+1,true,true)==trailing+1,"rear follows the open corridor");
        Routes hold=new Routes(laneFrame,1,Collections.emptySet(),false);
        check(hold.combatCorridorStep(laneFrame,target,trailing,true,true)==leading+1,"front holds while rear closes separation");
        System.out.println("PASS ordinary corridor combat: healthy front advances, rear catches up, bounded rendezvous without oscillation");

        // A wounded hero on the far side of the boss must not be pinned
        // by a formation rule. Make retreat increase separation from mate
        // from two to three tiles, then disclose a second hostile there.
        int[] retreatMap=new int[w*h];Arrays.fill(retreatMap,Terrain.WALL);
        int retreatSrc=4*w+4,retreatFoe=5*w+4,retreatMate=6*w+4,retreatSafe=3*w+4;
        for(int y=3;y<=6;y++)retreatMap[y*w+4]=Terrain.EMPTY;
        JsonValue retreatFrame=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",terrain:"+Arrays.toString(retreatMap)
                +",hazards:[],heaps:[],entities:[{slot:0,cell:"+retreatSrc+",life:ACTIVE},{slot:1,cell:"+retreatMate
                +",life:ACTIVE},{slot:-1,cell:"+retreatFoe+",life:ACTIVE,hp:35,hostile:true,type:WarriorBoss}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        Routes retreat=new Routes(retreatFrame,0,Collections.emptySet(),false);
        check(retreat.emergencyRetreat(retreatFrame,retreatFoe,retreatMate)==retreatSafe,"emergency retreat may temporarily break formation");
        JsonValue second=new com.badlogic.gdx.utils.JsonReader().parse("{slot:-1,cell:"+(2*w+4)+",life:ACTIVE,hp:5,hostile:true,type:Rat}");
        retreatFrame.get("entities").addChild(second);
        check(new Routes(retreatFrame,0,Collections.emptySet(),false).emergencyRetreat(retreatFrame,retreatFoe,retreatMate)<0,
                "never retreat into a second personally visible hostile");
        retreatFrame.get("entities").remove(3);
        int toward=3*w+5,relocatedMate=3*w+7;
        retreatFrame.get("entities").get(1).get("cell").set((long)relocatedMate,null);
        retreatFrame.get("terrain").get(toward).set((long)Terrain.EMPTY,null);
        retreatFrame.get("terrain").get(relocatedMate).set((long)Terrain.EMPTY,null);
        check(new Routes(retreatFrame,0,Collections.emptySet(),false).emergencyRetreat(retreatFrame,retreatFoe,relocatedMate)==toward,
                "equally safe retreat approaches teammate instead of increasing separation");
        System.out.println("PASS critical-health retreat breaks formation only when needed and favors safe regroup");
        int[] rescueMap=new int[w*h];Arrays.fill(rescueMap,Terrain.WALL);
        int rescueSrc=4*w+2,rescueMate=4*w+5;
        for(int x=2;x<=5;x++)rescueMap[4*w+x]=Terrain.EMPTY;
        JsonValue rescueFrame=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",terrain:"
                +Arrays.toString(rescueMap)+",hazards:[],heaps:[],decisionTime:50,inventory:[{knownType:PotionOfHealing,quantity:1,drinkAllowed:true}],entities:[{slot:0,cell:"+rescueSrc
                +",life:ACTIVE},{slot:1,cell:"+rescueMate+",life:DOWNED,bleedoutDeadline:54}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        check(new Routes(rescueFrame,0,Collections.emptySet(),false).rescueApproach(rescueFrame,0)==rescueSrc+1,
                "downed ally with a known healing potion takes the disclosed rescue route");
        hero(rescueFrame,1).get("bleedoutDeadline").set(52L,null);
        check(new Routes(rescueFrame,0,Collections.emptySet(),false).rescueApproach(rescueFrame,0)<0,"no impossible deadline approach");
        hero(rescueFrame,1).get("bleedoutDeadline").set(54L,null);
        rescueFrame.get("inventory").get(0).get("quantity").set(0L,null);
        check(new Routes(rescueFrame,0,Collections.emptySet(),false).rescueApproach(rescueFrame,0)<0,"no rescue without actual known potion");
        rescueFrame.get("inventory").get(0).get("quantity").set(1L,null);
        rescueFrame.get("entities").addChild(new com.badlogic.gdx.utils.JsonReader().parse("{slot:-1,cell:"+(3*w+3)+",hp:5,hostile:true,type:Skeleton}"));
        check(new Routes(rescueFrame,0,Collections.emptySet(),false).rescueApproach(rescueFrame,0)<0,
                "do not enter a known lethal melee square in the name of rescue");
        System.out.println("PASS timed disclosed rescue approach and safe fallback");
        JsonValue restFrame=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",mode:EXPLORATION,terrain:"
                +Arrays.toString(corridor)+",hazards:[],heaps:[],entities:[{slot:0,cell:"+back
                +",life:ACTIVE,hp:24,maxHp:30,hunger:30,buffs:[Regeneration]},{slot:1,cell:"+front
                +",life:ACTIVE,hp:8,maxHp:30,hunger:10,buffs:[Regeneration]}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        check(partyRest(restFrame,new Routes(restFrame,0,Collections.emptySet(),false))
                &&partyRest(restFrame,new Routes(restFrame,1,Collections.emptySet(),false)),"healthy seat waits for wounded teammate using only disclosed state");
        hero(restFrame,1).get("hp").set(20L,null);
        check(!partyRest(restFrame,new Routes(restFrame,0,Collections.emptySet(),false)),"rest ends at two thirds health");
        check(partyRest(restFrame,new Routes(restFrame,0,Collections.emptySet(),false),9,10),"safe pre-boss rest aims for 90% without modifying healing");
        hero(restFrame,0).get("hp").set(27L,null);hero(restFrame,1).get("hp").set(27L,null);
        check(!partyRest(restFrame,new Routes(restFrame,0,Collections.emptySet(),false),9,10),"pre-boss rest has a finite health threshold");
        hero(restFrame,1).get("hp").set(8L,null);
        hero(restFrame,1).get("hunger").set(230L,null);
        check(!partyRest(restFrame,new Routes(restFrame,0,Collections.emptySet(),false)),"rest never spends remaining hunger budget indefinitely");
        hero(restFrame,1).get("hunger").set(10L,null);
        restFrame.get("mode").set("COMBAT");
        check(!partyRest(restFrame,new Routes(restFrame,0,Collections.emptySet(),false)),"combat interrupts rest immediately");
        restFrame.get("mode").set("EXPLORATION");
        restFrame.get("hazards").addChild(new JsonValue((long)front));
        restFrame.get("hazards").addChild(new JsonValue(2L));
        check(!partyRest(restFrame,new Routes(restFrame,0,Collections.emptySet(),false)),"unsafe partner cell interrupts rest");
        System.out.println("PASS disclosed two-seat regeneration policy: common decision, health ceiling, hunger, combat and hazards");
        // Controlled planner inputs use only owner and public projection data.
        JsonValue share=new com.badlogic.gdx.utils.JsonReader().parse("{width:"+w+",height:"+h+",mode:EXPLORATION,terrain:"
                +Arrays.toString(corridor)+",hazards:[],heaps:[],entities:[{slot:0,cell:"+back
                +",life:ACTIVE,hp:30,maxHp:30,buffs:[]},{slot:1,cell:"+front+",life:ACTIVE,hp:30,maxHp:30,buffs:[]}],inventory:[{knownType:PotionOfHealing,quantity:2}],personalFov:"
                +(char)34+new String(fov)+(char)34+"}");
        Routes shareRoute=new Routes(share,0,Collections.emptySet(),false);
        check(donationStep(share,shareRoute,0,0)>=0,"safe donation from two known bottles");
        check(donationStep(share,shareRoute,0,1)<0,"recipient already has rescue stock");
        share.get("inventory").get(0).get("quantity").set(1L,null);
        check(donationStep(share,shareRoute,0,0)<0,"do not donate the last known bottle");
        share.get("inventory").get(0).get("quantity").set(2L,null);
        share.get("mode").set("COMBAT");
        check(donationStep(share,shareRoute,0,0)<0,"no donation during combat");
        System.out.println("PASS disclosed healing gift eligibility, reserve and combat refusal");
        JsonValue gear=new com.badlogic.gdx.utils.JsonReader().parse("{inventory:[{equippedSlot:1,equipmentTier:2,displayedLevel:3,upgradeTargetAllowed:true},{equippedSlot:3,equipmentTier:2,displayedLevel:0,upgradeTargetAllowed:true}]}");
        check(upgradeTarget(gear).getInt("equippedSlot")==3,"native legal armor gets a share when weapon ahead");
        gear.get("inventory").get(1).get("displayedLevel").set(3L,null);
        check(upgradeTarget(gear).getInt("equippedSlot")==1,"balanced armor and weapon continues output progression");
        gear.get("inventory").get(1).get("equipmentTier").set(1L,null);
        gear.get("inventory").get(1).get("displayedLevel").set(0L,null);
        check(upgradeTarget(gear).getInt("equippedSlot")==1,"avoid piling upgrades into starting cloth");
        System.out.println("PASS disclosed native balanced equipment upgrade planning");

        // The only safe tile requires crossing one warning tile alongside a
        // hostile, rather than moving away from the hostile into a dead end.
        corridorFrame.get("terrain").get(5*w+5).set((long)Terrain.WALL,null);
        corridorFrame.get("terrain").get(6*w+5).set((long)Terrain.EMPTY,null);
        corridorFrame.get("terrain").get(6*w+6).set((long)Terrain.EMPTY,null);
        corridorFrame.get("hazards").addChild(new JsonValue((long)back));
        corridorFrame.get("hazards").addChild(new JsonValue(8388608L));
        corridorFrame.get("hazards").addChild(new JsonValue((long)escapeCell));
        corridorFrame.get("hazards").addChild(new JsonValue(2L));
        corridorFrame.get("hazards").addChild(new JsonValue((long)(6*w+5)));
        corridorFrame.get("hazards").addChild(new JsonValue(8388608L));
        Routes leap=new Routes(corridorFrame,0,Collections.emptySet(),false);
        check(leap.escapeBoss(corridorFrame,Collections.emptySet(),foe)==6*w+5,"escape committed splash through warned tile, never fire");
        System.out.println("PASS disclosed two-step boss warning escape");
        corridorFrame.get("hazards").get(1).set((long)ETERNAL_FIRE_HEAT,null);
        corridorFrame.get("hazards").get(5).set((long)ETERNAL_FIRE_WALL,null);
        Routes fireWall=new Routes(corridorFrame,0,Collections.emptySet(),false);
        check(fireWall.distance[6*w+5]<0&&fireWall.escapeEternalHeat(corridorFrame,Collections.emptySet())<0,
                "never cross impassable eternal flame or unrelated fire");
        corridorFrame.get("hazards").get(5).set((long)ETERNAL_FIRE_HEAT,null);
        Routes hotEdge=new Routes(corridorFrame,0,Collections.emptySet(),false);
        check(hotEdge.distance[6*w+5]<0&&hotEdge.escapeEternalHeat(corridorFrame,Collections.emptySet())==6*w+5,
                "only escape through disclosed heat toward safe ground, never normal path");
        System.out.println("PASS permanent fire wall distinct from cardinal heat, safe retreat");
        // Reproduce the disclosed D3 failure: every adjacent step is either
        // poison/cold or blocked, but a known safe cell lies just beyond it.
        corridorFrame.get("hazards").get(1).set(4L,null);
        corridorFrame.get("hazards").get(5).set(20L,null);
        Routes toxic=new Routes(corridorFrame,0,Collections.emptySet(),false);
        check(toxic.distance[6*w+5]<0&&toxic.escapeToxicCloud(corridorFrame,Collections.emptySet())==6*w+5,
                "escape poison/cold overlap to known safe ground without crossing fire");
        corridorFrame.get("hazards").get(5).set(6L,null);
        check(new Routes(corridorFrame,0,Collections.emptySet(),false).escapeToxicCloud(corridorFrame,Collections.emptySet())<0,
                "never add fire exposure to toxic cloud escape");
        System.out.println("PASS disclosed toxic cloud two-step emergency escape");


    }
    public static void main(String[] args)throws Exception{
        if(args.length==1&&"aquatic-planner".equals(args[0])){aquaticPlannerSmoke();return;}
        if(args.length!=3&&args.length!=4)throw new IllegalArgumentException("port slot private-test-directory [destination depth]");
        final int destination=args.length==4?Integer.parseInt(args[3]):2;
        final boolean allowRecall="1".equals(System.getenv("TPD_GRAPHICAL_ALLOW_RECALL"));
        final int resumeDepth=Integer.parseInt(System.getenv().getOrDefault("TPD_GRAPHICAL_RESUME_DEPTH","1"));
        check(destination>=2&&destination<=11&&resumeDepth>=1&&resumeDepth<destination,
                "bounded natural first and second region run (optional explicit real checkpoint)");
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]);
        Path root=Paths.get(args[2]).toAbsolutePath(),profile=root.resolve("profile-"+slot);
        java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");
        check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test seat token");
        String base=profile+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Native graphical journey "+slot);config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(45);
        config.setInitialVisible(true);
        Field shown=field("shown"),drawn=field("drawn"),pending=field("pending"),client=field("client"),notice=field("notice"),zapHandle=field("zapHandle");
        Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
        Method statusTap=CoopNativeScene.class.getDeclaredMethod("partyStatusTap");statusTap.setAccessible(true);
        long deadline=System.nanoTime()+(210L+120L*(destination-2))*1_000_000_000L;
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){
            @Override public void updateSystemUI(){}
        }){
            int[] visits,ids,arrival,searchTerrain;
            boolean[] searched;
            int searches=0,searchDisclosures=0,hazardWaits=0;
            int shownDivinationSerial,ashAtArrival;
            boolean searchRecoveryObserved=false;
            int current=-1,target=-1,attemptFrom=-1,attemptTarget=-1,actions=0,steps=0,attacks=0,loots=0;
            int leaderLast=-1,leaderStill=0;
            int arrivedMove=-1,floorDepth=1,containers=0;
            long floorStartDamage=0;
            long generation=-1,priorSequence=-1,issuedRevision=-1;
            String originalStream,priorInventory="";
            String lastAttempt="",lastLife="";
            JsonValue priorCapturedFrame;
            final ArrayDeque<String> recentFrames=new ArrayDeque<>();
            boolean issuedHazardMove;
            long lastProgress=System.nanoTime(),progressRevision=-1,progressEpoch=-1;
            String progressStream="";
            int disclosedCount=-1,progressLoot=-1,progressContainers=-1,noSubmitStreak=0,loopResets=0;
            long progressDamage=-1;
            // Test seats announce only their OWN identified stock, as two
            // cooperating humans could do. No authority files or other
            // seat's private inventory are inspected.
            int announcedStock=-1,donationCell=-1,donationImage=-1,donationBefore=0,donationAside=-1,donationHandle=-1;
            long announcedGeneration=-1;
            float donationExpiry=-1;
            boolean donationPublished;
            boolean donatedThisFloor;
            final Map<Long,Integer> repeatedEdges=new HashMap<>();
            final Set<Long> loopRejected=new HashSet<>();
            String diagnostic(CoopNativeScene s,JsonValue f)throws Exception{
                return "D"+f.getInt("depth")+" rev="+f.getLong("revision")+" epoch="+f.getLong("inputEpoch")
                        +" due="+f.getInt("dueSlot")+" pending="+pending.getLong(s)+" ready="+((CoopNativeClient)client.get(s)).ready()
                        +" paused="+f.getBoolean("paused")+" life="+hero(f,0).getString("life")+":"+hero(f,1).getString("life")
                        +" time="+f.get("time")+" end="+hero(f,0).get("bleedoutDeadline")+":"+hero(f,1).get("bleedoutDeadline")
                        +" recovery="+hero(f,0).get("recoveryKind")+":"+hero(f,1).get("recoveryKind")
                        +" notice="+notice.get(s)+" last="+lastAttempt+" positions="+cells(f);
            }
            boolean complete=false,arrived=false,bossSeen=false,bossDefeated=false;
            boolean spectatorObserved;
            String lostInventory=null;int lostId=-1;
            int observedGold=-1,observedAsh=-1;
            final Set<Integer> refusedSales=new HashSet<>();
            final Set<Integer> refusedBuys=new HashSet<>();
            Set<Integer> rejectedEquipment=new HashSet<>();
            Set<Long> rejected=new HashSet<>(),refusedSplashes=new HashSet<>();
            Set<Integer> refusedLoot=new HashSet<>(),refusedWand=new HashSet<>(),refusedReads=new HashSet<>();
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
            void mark(String name,String value)throws Exception{marker(root,name+"-"+slot,value);}
            boolean both(String name){return CoopGraphicalSeatSmoke.both(root,name);}
            String cells(JsonValue f){return hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell");}
            boolean actReady(CoopNativeScene s,JsonValue f)throws Exception{
                CoopNativeClient connection=(CoopNativeClient)client.get(s);
                JsonValue latest=connection.latest();
                return connection.ready()&&latest!=null&&latest.getLong("revision")==f.getLong("revision")
                        &&latest.getLong("inputEpoch")==f.getLong("inputEpoch")
                        &&f.getInt("dueSlot")==slot&&pending.getLong(s)<0&&!f.getBoolean("paused");
            }
            void attempt(CoopNativeScene s,JsonValue f,String what,int cell)throws Exception{
                lastAttempt=what;attemptFrom=hero(f,slot).getInt("cell");attemptTarget=cell;
                issuedRevision=f.getLong("revision");actions++;
                issuedHazardMove=false;
                if("move".equals(what)){
                    JsonValue danger=f.get("hazards");
                    for(int i=0;i<danger.size;i+=2)if(danger.getInt(i)==attemptFrom||danger.getInt(i)==cell)
                        issuedHazardMove=true;
                }
                check(actions<550*(destination-1),"journey action budget");
                if(actions%20==0)System.out.println("seat "+slot+" actions="+actions+" cells="+cells(f)+" hp="+hero(f,slot).getInt("hp")+" team dealt="+damage(f)+" mode="+f.getString("mode")+" next="+what+" from="+attemptFrom+" target="+cell+" notice="+notice.get(s));
            }
            void announceStock(JsonValue f)throws Exception{
                if(destination<6)return;
                int stock=knownHealingStock(f);
                long gen=f.getLong("floorGeneration");
                if(stock!=announcedStock||gen!=announcedGeneration){
                    mark("healing-stock",gen+" "+stock);
                    announcedStock=stock;announcedGeneration=gen;
                }
            }
            String[] shareMessage(String name,int from)throws Exception{
                Path path=root.resolve(name+"-"+from);
                if(!java.nio.file.Files.exists(path))return new String[0];
                return java.nio.file.Files.readString(path).trim().split(" ");
            }
            boolean sameGift(JsonValue f,int cell,int image,int handle){
                JsonValue pile=heapAt(f,cell);
                return pile!=null&&"HEAP".equals(pile.getString("type"))&&pile.getInt("image")==image
                        &&pile.getInt("itemQuantity")==1&&pile.getInt("itemHandle")>0
                        &&(handle<0||pile.getInt("itemHandle")==handle);
            }
            boolean shareHealing(CoopNativeScene s,JsonValue f,Routes route)throws Exception{
                if(destination<6)return false;
                announceStock(f);
                float now=f.getFloat("time");
                long gen=f.getLong("floorGeneration");
                int pos=hero(f,slot).getInt("cell"),other=hero(f,1-slot).getInt("cell");
                int stock=knownHealingStock(f);
                // Publish an offer only after the authority confirms the physical
                // one-bottle stack and debits the donor's real inventory.
                if(donationCell>=0&&!donationPublished&&stock==donationBefore-1&&sameGift(f,donationCell,donationImage,-1)){
                    donationHandle=heapAt(f,donationCell).getInt("itemHandle");
                    mark("healing-gift",gen+" "+donationCell+" "+donationImage+" "+donationHandle+" "+donationExpiry);
                    donationPublished=true;
                    System.out.println("seat "+slot+" donated one confirmed known healing potion D"+floorDepth+" cell="+donationCell);
                }
                if(!"EXPLORATION".equals(f.getString("mode"))||!"ACTIVE".equals(hero(f,0).getString("life"))
                        ||!"ACTIVE".equals(hero(f,1).getString("life"))||route.unsafe[pos]||route.unsafe[other]
                        ||f.getInt("pendingScrollToken",0)>0)return false;
                if(donationCell>=0&&now<=donationExpiry&&donationPublished&&sameGift(f,donationCell,donationImage,donationHandle)){
                    if(!actReady(s,f))return true;
                    if(pos==donationCell&&route.distance[donationAside]==1){move(s,f,donationAside);return true;}
                    if(pos!=donationCell&&dist(other,donationCell,route.w)<=2){waitTurn(s,f);return true;}
                    // Don't get stuck if a new obstacle prevents stepping aside.
                    if(pos==donationCell)donationExpiry=now-1;
                }
                if(stock==0){
                    String[] offer=shareMessage("healing-gift",1-slot);
                    if(offer.length==5&&Long.parseLong(offer[0])==gen&&now<=Float.parseFloat(offer[4])){
                        int cell=Integer.parseInt(offer[1]),image=Integer.parseInt(offer[2]);
                        if(cell>=0&&cell<route.distance.length&&!route.unsafe[cell]&&sameGift(f,cell,image,Integer.parseInt(offer[3]))){
                            if(!actReady(s,f))return true;
                            if(pos==cell){
                                JsonValue pile=heapAt(f,cell);
                                if((pile.getInt("pickupSlotMask")&(1<<slot))!=0){
                                    attempt(s,f,"loot",cell);menuAction(s,"拾取");return true;
                                }
                            }else if(route.distance[cell]>0&&route.distance[cell]<=2){move(s,f,route.first[cell]);return true;}
                            else if(other==cell&&dist(pos,cell,route.w)==1){waitTurn(s,f);return true;}
                        }
                    }
                }
                if(donatedThisFloor||stock<2)return false;
                String[] message=shareMessage("healing-stock",1-slot);
                if(message.length!=2||Long.parseLong(message[0])!=gen)return false;
                int aside=donationStep(f,route,slot,Integer.parseInt(message[1]));
                if(aside<0||!actReady(s,f))return false;
                for(JsonValue item:f.get("inventory"))if(item.getBoolean("dropAllowed")&&"PotionOfHealing".equals(item.getString("knownType",""))){
                    donationCell=pos;donationImage=item.getInt("image");donationBefore=stock;donationAside=aside;
                    donationExpiry=now+6;donationPublished=false;donatedThisFloor=true;
                    attempt(s,f,"donate-healing",pos);
                    if(!s.send(Kind.DROP_ITEM,item.getInt("handle"),1)){
                        donationCell=-1;lastAttempt="";
                    }
                    return true;
                }
                return false;
            }
            boolean container(JsonValue heap){
                if(heap==null)return false;
                String type=heap.getString("type");
                return "CHEST".equals(type)||"LOCKED_CHEST".equals(type)||"CRYSTAL_CHEST".equals(type)
                        ||"TOMB".equals(type)||"SKELETON".equals(type)||"REMAINS".equals(type);
            }
            boolean canOpen(JsonValue f,JsonValue heap){
                if(!container(heap))return false;
                String type=heap.getString("type");
                return (!"LOCKED_CHEST".equals(type)||f.getInt("goldenKeys")>0)
                        &&(!"CRYSTAL_CHEST".equals(type)||f.getInt("crystalKeys")>0);
            }
            void open(CoopNativeScene s,JsonValue f,int cell)throws Exception{
                attempt(s,f,"open",cell);tap.invoke(s,cell);
                check(pending.getLong(s)>=0,"native container click submitted");
            }
            void move(CoopNativeScene s,JsonValue f,int cell)throws Exception{
                check(cell>=0&&cell!=hero(f,slot).getInt("cell")&&dist(cell,hero(f,slot).getInt("cell"),f.getInt("width"))==1,"native adjacent move");
                JsonValue heap=heapAt(f,cell);
                if(container(heap)){
                    if(canOpen(f,heap))open(s,f,cell);
                    else{rejected.add(edge(hero(f,slot).getInt("cell"),cell));waitTurn(s,f);}
                    return;
                }
                attempt(s,f,"move",cell);tap.invoke(s,cell);
                if(stair(f.get("terrain").getInt(cell))){
                    WndOptions menu=window(s,WndOptions.class);
                    check(menu.agentMinSelectOption(0),"actual stair move menu");
                }
                if(pending.getLong(s)<0){
                    // A visible UI tap which submits nothing is not a real
                    // movement failure. Log its actual local state instead
                    // of endlessly counting attempted moves.
                    noSubmitStreak++;lastAttempt="";
                    System.out.println("seat "+slot+" UI move did not submit "+attemptFrom+" -> "+cell
                            +" aim="+zapHandle.getInt(s)+" notice="+notice.get(s));
                    if(zapHandle.getInt(s)>=0){
                        menuAction(s,"取消");
                    }
                    check(noSubmitStreak<8,"native UI repeatedly failed to submit movement: "+diagnostic(s,f));
                } else noSubmitStreak=0;
            }
            void waitTurn(CoopNativeScene s,JsonValue f)throws Exception{
                attempt(s,f,"wait",-1);gesture(button(s,"等待"),"onClick");
            }
            void search(CoopNativeScene s,JsonValue f)throws Exception{
                int pos=hero(f,slot).getInt("cell");
                check(!searched[pos],"not repeatedly searching the same location");
                attempt(s,f,"search",pos);searchTerrain=f.get("terrain").asIntArray();
                gesture(button(s,"搜索"),"onClick");
                if(pending.getLong(s)<0){ lastAttempt="";searchTerrain=null;return; }
                searched[pos]=true;
            }
            void inspectAttempt(CoopNativeScene s,JsonValue f)throws Exception{
                if(lastAttempt.isEmpty()||pending.getLong(s)>=0)return;
                int pos=hero(f,slot).getInt("cell");
                if("move".equals(lastAttempt)){
                    if(pos!=attemptFrom){
                        steps++;target=-1;
                        if(destination>=6&&"EXPLORATION".equals(f.getString("mode"))){
                            long used=edge(attemptFrom,attemptTarget);
                            int traversals=repeatedEdges.merge(used,1,Integer::sum);
                            if(traversals>=6&&rejected.add(used)){
                                loopRejected.add(used);
                                System.out.println("seat "+slot+" repeated explored edge temporarily avoided "+attemptFrom+" -> "+attemptTarget+" actual="+pos);
                            }
                        }
                    }else if(pos==attemptFrom){
                        boolean transientControl=false;
                        for(JsonValue buff:hero(f,slot).get("buffs"))if(buff.asString().matches("Vertigo|Roots|Paralysis|Frost"))transientControl=true;
                        if(!transientControl&&!issuedHazardMove)rejected.add(edge(attemptFrom,attemptTarget));
                        System.out.println("seat "+slot+" actual rejected move "+attemptFrom+" -> "+attemptTarget+" (no hidden data read)");
                    }
                }else if("open".equals(lastAttempt)){
                    JsonValue heap=heapAt(f,attemptTarget);
                    if(!container(heap)&&f.getLong("revision")>issuedRevision){
                        containers++;
                        System.out.println("seat "+slot+" opened real container "+attemptTarget+" on D"+floorDepth);
                    }else refusedLoot.add(attemptTarget);
                }else if("search".equals(lastAttempt)){
                    if(pos!=attemptFrom||f.getLong("revision")<=issuedRevision){searched[attemptFrom]=false;lastAttempt="";searchTerrain=null;return;}
                    check(pos==attemptFrom,"search is stationary");
                    searches++;
                    int[] after=f.get("terrain").asIntArray();
                    for(int c=0;c<after.length;c++)if(searchTerrain[c]==Terrain.WALL&&after[c]==Terrain.DOOR){
                        searchDisclosures++;
                        System.out.println("seat "+slot+" discovered native secret door "+c+" after search");
                    }
                    searchTerrain=null;
                }else if("loot".equals(lastAttempt)){
                    JsonValue heap=heapAt(f,attemptFrom);
                    if(heap!=null&&f.getLong("revision")==issuedRevision)refusedLoot.add(attemptFrom);
                    else loots++;
                }else if("zap".equals(lastAttempt)&&f.getLong("revision")==issuedRevision)refusedWand.add(attemptTarget);
                else if("unknown-read".equals(lastAttempt)){
                    for(JsonValue item:f.get("inventory"))if(item.getInt("handle")==attemptTarget&&item.getBoolean("unknownScrollAllowed",false))refusedReads.add(attemptTarget);
                }else if("equip".equals(lastAttempt)&&f.getLong("revision")==issuedRevision)rejectedEquipment.add(attemptTarget);
                else if("buy".equals(lastAttempt)&&f.getLong("revision")==issuedRevision)refusedBuys.add(attemptTarget);
                else if("sell".equals(lastAttempt)&&f.getLong("revision")==issuedRevision)refusedSales.add(attemptTarget);
                else if("attack".equals(lastAttempt)&&f.getLong("revision")>issuedRevision)attacks++;
                lastAttempt="";
            }
            void vote(CoopNativeScene s,JsonValue f,int stair)throws Exception{
                int existing=f.getInt(slot==0?"firstTransitionVote":"secondTransitionVote");
                if(existing==stair||pending.getLong(s)>=0)return;
                priorInventory=inventory(f);priorSequence=f.getLong("lastSequence");
                tap.invoke(s,stair);
                WndOptions menu=window(s,WndOptions.class);
                check(menu.agentMinSelectOption(1),"actual co-op stair confirmation, including occupied teammate stair");
                System.out.println("seat "+slot+" voted native stair "+stair+" positions "+cells(f)+" dealt "+damage(f));
            }
            boolean chooseOption(WndOptions menu,String label){
                Button[] options=menu.agentMinCliOptionButtons();
                for(int i=0;i<options.length;i++)if(label.equals(options[i].agentMinControlText()))return menu.agentMinSelectOption(i);
                return false;
            }
            boolean readUnknown(CoopNativeScene s,JsonValue f)throws Exception{
                int index=0;
                for(JsonValue item:f.get("inventory")){
                    int handle=item.getInt("handle");
                    if(item.getBoolean("unknownScrollAllowed",false)&&!refusedReads.contains(handle)){
                        attempt(s,f,"unknown-read",handle);
                        gesture(button(s,"背包"),"onClick");
                        for(int page=0;page<index/4;page++)gesture(button(window(s,WndCoopNativeItems.class),"下一页"),"onClick");
                        WndCoopNativeItems inventory=window(s,WndCoopNativeItems.class);
                        int left=index%4;RedButton row=null;
                        for(Gizmo g:inventory.members)if(g instanceof RedButton&&"操作".equals(((RedButton)g).text())&&left--==0){row=(RedButton)g;break;}
                        check(row!=null,"actual unknown scroll inventory row");
                        gesture(row,"onClick");
                        check(chooseOption(window(s,WndOptions.class),"阅读未知卷轴"),"actual generic unidentified read button");
                        if(pending.getLong(s)<0){lastAttempt="";refusedReads.add(handle);inventory.hide();}
                        return true;
                    }
                    index++;
                }
                return false;
            }
            boolean hasBuff(JsonValue entity,String name){
                for(JsonValue buff:entity.get("buffs"))if(name.equals(buff.asString()))return true;
                return false;
            }
            boolean douseEternalFire(CoopNativeScene s,JsonValue f,Routes route)throws Exception{
                for(JsonValue item:f.get("inventory"))if("PotionOfFrost".equals(item.getString("knownType",""))&&item.getBoolean("drinkAllowed")){
                    int handle=item.getInt("handle"),best=-1;
                    for(int c=0;c<route.terrain.length;c++)if((route.hazardMask[c]&ETERNAL_FIRE_WALL)!=0
                            &&visible(f,c)&&!route.occupied[c]&&!refusedSplashes.contains(edge(handle,c))&&clearShot(f,route.src,c)
                            &&(best<0||dist(route.src,c,route.w)<dist(route.src,best,route.w)))best=c;
                    if(best>=0){
                        refusedSplashes.add(edge(handle,best));
                        attempt(s,f,"douse-eternal-fire",best);s.beginPotion(handle);tap.invoke(s,best);
                        return pending.getLong(s)>=0;
                    }
                }
                return false;
            }
            boolean emergencySplash(CoopNativeScene s,JsonValue f,JsonValue target)throws Exception{
                if(!"ACTIVE".equals(target.getString("life"))||!hasBuff(target,"Burning")&&!hasBuff(target,"Ooze"))return false;
                int cell=target.getInt("cell"),pos=hero(f,slot).getInt("cell");
                if(!visible(f,cell)||cell!=pos&&!clearShot(f,pos,cell)||f.get("terrain").getInt(cell)==Terrain.WATER)return false;
                String[] preference={"PotionOfMindVision","PotionOfInvisibility","PotionOfHaste","PotionOfPurity",
                        "PotionOfStrength","PotionOfExperience","PotionOfHealing"};
                for(String type:preference)for(JsonValue item:f.get("inventory")){
                    int handle=item.getInt("handle");
                    if(!type.equals(item.getString("knownType",""))||!item.getBoolean("drinkAllowed")
                            ||refusedSplashes.contains(edge(handle,cell)))continue;
                    // Keep permanent progression and healing unless the
                    // recipient is actually in danger of dying.
                    if(("PotionOfStrength".equals(type)||"PotionOfExperience".equals(type)||"PotionOfHealing".equals(type))
                            &&target.getInt("hp")>5)continue;
                    refusedSplashes.add(edge(handle,cell));
                    attempt(s,f,"emergency-splash",cell);s.beginPotion(handle);tap.invoke(s,cell);
                    return pending.getLong(s)>=0;
                }
                return false;
            }
            void resolveUnknown(CoopNativeScene s,JsonValue f)throws Exception{
                String kind=f.getString("pendingScrollType");
                String allowed="ScrollOfUpgrade".equals(kind)?"upgradeTargetAllowed":
                        "ScrollOfIdentify".equals(kind)?"identifyTargetAllowed":
                        "ScrollOfRemoveCurse".equals(kind)?"removeCurseTargetAllowed":"transmutationTargetAllowed";
                int ordinal=0,best=-1,bestScore=Integer.MIN_VALUE,bestHandle=-1;
                for(JsonValue item:f.get("inventory"))if(item.getBoolean(allowed,false)){
                    int score=-1000;
                    if("ScrollOfUpgrade".equals(kind))score=upgradeScore(f,item);
                    else if("ScrollOfIdentify".equals(kind))score=(item.getBoolean("drinkAllowed")?100:0)+item.getInt("quantity");
                    else if("ScrollOfRemoveCurse".equals(kind))score=item.getBoolean("cursed")?100:-1000;
                    else if(!item.getBoolean("equipped")&&!item.getBoolean("eatAllowed",false))score=0;
                    if(score>bestScore){bestScore=score;best=ordinal;bestHandle=item.getInt("handle");}
                    ordinal++;
                }
                // Reopen from the shipping backpack button; the page and all
                // choices come exclusively from the recipient's visible projection.
                gesture(button(s,"背包"),"onClick");
                if(best<0){
                    check(chooseOption(window(s,WndOptions.class),"放弃阅读"),"actual cancel-selector menu");
                    attempt(s,f,"unknown-cancel",-1);
                    check(chooseOption(window(s,WndOptions.class),"确认放弃"),"actual cancel confirmation");
                }else{
                    for(int page=0;page<best/3;page++)check(chooseOption(window(s,WndOptions.class),"下一页"),"actual next target page");
                    attempt(s,f,"unknown-resolve",bestHandle);
                    check(window(s,WndOptions.class).agentMinSelectOption(best%3),"actual private target choice");
                    System.out.println("seat "+slot+" selected native "+kind+" through real menu, target page "+(best/3+1));
                }
                check(pending.getLong(s)>=0,"pending scroll UI submitted an action");
            }
            boolean readKnown(CoopNativeScene s,JsonValue f,String type)throws Exception{
                for(JsonValue i:f.get("inventory")){
                    if(i.getBoolean("directScrollAllowed",false)&&type.equals(i.getString("knownType",""))){
                        int handle=i.getInt("handle");
                        attempt(s,f,"read-"+type,handle);
                        if(!s.send(Kind.READ_SCROLL,handle,0)){lastAttempt="";return false;}
                        return true;
                    }
                }
                return false;
            }
            boolean healthyForTrap(JsonValue a,JsonValue b){
                return "ACTIVE".equals(a.getString("life"))&&"ACTIVE".equals(b.getString("life"))
                        &&a.getInt("hp")*4>=a.getInt("maxHp")*3&&b.getInt("hp")*4>=b.getInt("maxHp")*3;
            }
            boolean hasChargedRanged(JsonValue f){
                for(JsonValue i:f.get("inventory"))if(i.getBoolean("zapAllowed")&&i.getInt("wandCharges",-1)>0
                        &&"ENEMY".equals(i.getString("zapAim","")))return true;
                return false;
            }
            boolean tryStaff(CoopNativeScene s,JsonValue f,int cell)throws Exception{
                for(JsonValue i:f.get("inventory")){
                    if(i.getBoolean("zapAllowed")&&i.getInt("wandCharges",-1)>0
                            &&"MagesStaff".equals(i.getString("knownType",""))&&"ENEMY".equals(i.getString("zapAim",""))
                            &&!refusedWand.contains(cell)){
                        attempt(s,f,"zap",cell);
                        s.beginZap(i.getInt("handle"),"ENEMY");tap.invoke(s,cell);return true;
                    }
                }
                return false;
            }
            void observeBoss(JsonValue f){
                if(floorDepth==5||floorDepth==10){
                    JsonValue nativeBoss=f.get("boss");
                    if(nativeBoss!=null&&!nativeBoss.isNull())bossSeen=true;
                    else if(bossSeen)bossDefeated=true;
                }
            }
            void observeSpectator(CoopNativeScene s,JsonValue f)throws Exception{
                JsonValue me=hero(f,slot),mate=hero(f,1-slot);
                check(allowRecall,"journey lost hero (strict no-loss mode)");
                check(f.getBoolean("spectator")&&f.getInt("cameraTargetId")==mate.getInt("id")
                        &&f.getString("personalFov").indexOf('1')<0&&f.getString("renderFov").equals(f.getString("teamFov"))
                        &&f.getInt("dueSlot")!=slot,"LOST seat has exactly surviving vision and no decision slot");
                check(!s.send(Kind.WAIT,-1,0),"spectator cannot submit native action");
                if(!spectatorObserved){
                    spectatorObserved=true;lostId=me.getInt("id");lostInventory=inventory(f);
                    System.out.println("PASS actual GL spectator uses surviving hero camera with retained identity");
                    capture(root,"game-D"+floorDepth+"-spectator-seat-"+slot);
                }
                priorSequence=f.getLong("lastSequence");priorInventory=inventory(f);lostInventory=priorInventory;
                // Do not read or act on a private authority save; only this seat's
                // projected data and the actual shared boss are observed.
                observeBoss(f);
            }
            boolean tryRecall(CoopNativeScene s,JsonValue f,Routes route)throws Exception{
                if(!allowRecall||!"LOST".equals(hero(f,1-slot).getString("life"))
                        ||f.getInt("depth")<6||f.getInt("ashCredits")<=0||!"EXPLORATION".equals(f.getString("mode")))return false;
                String reason=f.getString("recallEligibility","NOT_ACTIVE");
                if("READY".equals(reason)){
                    attempt(s,f,"recall",f.getInt("recallMerchantId"));statusTap.invoke(s);
                    check(window(s,WndOptions.class).agentMinSelectOption(0),"actual merchant recall confirmation");
                    return true;
                }
                // Preserve gold until recall. Sell only a disclosed unequipped
                // weapon/armour, matched unambiguously to a current legal quote.
                if("NO_GOLD".equals(reason)){
                    JsonValue best=null;
                    for(JsonValue q:f.get("shopSales"))if(q.getBoolean("canSellHere")&&!refusedSales.contains(q.getInt("id"))){
                        int matches=0;
                        for(JsonValue i:f.get("inventory"))if(i.getInt("image")==q.getInt("image")
                                &&i.getString("displayName").equals(q.getString("displayName"))
                                &&!i.getBoolean("equipped")&&i.getInt("equipmentTier",-1)>0
                                &&i.getInt("quantity")==q.getInt("stackQuantity"))matches++;
                        if(matches==1&&(best==null||q.getInt("price")>best.getInt("price")))best=q;
                    }
                    if(best!=null){
                        int id=best.getInt("id");attempt(s,f,"sell",id);
                        if(!s.send(Kind.SELL_OFFER,id,0)){refusedSales.add(id);lastAttempt="";}
                        return true;
                    }
                }
                // Merchants are only disclosed through public entities; no
                // unknown-map or authority-state inspection.
                if("TOO_FAR".equals(reason)||"NO_GOLD".equals(reason)){
                    int next=-1;
                    for(JsonValue e:f.get("entities"))if(e.getString("type","").contains("Shopkeeper")&&visible(f,e.getInt("cell"))){
                        int candidate=route.adjacent(e.getInt("cell"));
                        if(candidate>=0&&candidate!=route.src&&!route.blockedByHeap(f,candidate)){next=candidate;break;}
                    }
                    if(next>=0){move(s,f,next);return true;}
                }
                return false;
            }
            void play(CoopNativeScene s,JsonValue f)throws Exception{
                JsonValue me=hero(f,slot),mate=hero(f,1-slot);
                boolean mateLost="LOST".equals(mate.getString("life"));
                if("LOST".equals(me.getString("life"))){observeSpectator(s,f);return;}
                check(allowRecall||!mateLost,"journey lost hero (strict no-loss mode)");
                int pos=me.getInt("cell"),other=mateLost?pos:mate.getInt("cell"),w=f.getInt("width");
                boolean newTile=pos!=current&&visits[pos]==0;
                if(pos!=current){current=pos;visits[pos]++;hazardWaits=0;}
                int disclosed=0;
                for(int terrain:f.get("terrain").asIntArray())if(terrain>=0)disclosed++;
                if(newTile||disclosed>disclosedCount||damage(f)>progressDamage||loots>progressLoot||containers>progressContainers){
                    rejected.removeAll(loopRejected);loopRejected.clear();repeatedEdges.clear();loopResets=0;
                    disclosedCount=disclosed;progressDamage=damage(f);progressLoot=loots;progressContainers=containers;
                }
                JsonValue recovery=hero(f,0).get("recoveryKind");
                if(recovery!=null&&!recovery.isNull()&&"SEARCH".equals(recovery.asString()))searchRecoveryObserved=true;
                inspectAttempt(s,f);
                Routes route=new Routes(f,slot,rejected,false);
                int exit=route.exit();
                // Only print already disclosed map and route facts. A wait
                // loop can otherwise burn thousands of legitimate turns
                // without identifying which policy is keeping the seats apart.
                if(actions%20==0&&dist(pos,other,w)>2&&"EXPLORATION".equals(f.getString("mode"))&&actReady(s,f)){
                    Routes raw=new Routes(f,slot,Collections.emptySet(),false);
                    Routes reverse=new Routes(f,1-slot,Collections.emptySet(),false);
                    System.out.println("RENDEZVOUS D"+floorDepth+" seat="+slot+" cells="+cells(f)
                            +" exit="+exit+" ownNext="+route.adjacent(other)+" rawNext="+raw.adjacent(other)
                            +" reverseNext="+reverse.adjacent(pos)+" exitNext="+(exit<0?-1:route.first[exit])
                            +" rejected="+rejected.size()+" leaderStill="+leaderStill+" "+route.localDiagnostic());
                    System.out.println(map(f));
                }
                boolean bossFloor=floorDepth==5||floorDepth==10;
                observeBoss(f);
                if(!mateLost&&shareHealing(s,f,route))return;
                if(mateLost&&actReady(s,f)&&tryRecall(s,f,route))return;
                boolean masteryReady=floorDepth!=10||f.getBoolean("masteryUnlocked")&&!"NONE".equals(f.getString("subclass"));
                boolean bossGate=!bossFloor||(bossDefeated&&f.getInt("ashCredits")>ashAtArrival&&masteryReady);
                if(f.getInt("pendingScrollToken",0)==0&&bossGate&&exit>=0&&damage(f)>floorStartDamage&&"EXPLORATION".equals(f.getString("mode"))
                        &&"ACTIVE".equals(me.getString("life"))&&(mateLost?pos==exit:
                            "ACTIVE".equals(mate.getString("life"))&&(pos==exit||other==exit)&&dist(pos,exit,w)<=1&&dist(other,exit,w)<=1)){
                    // Before entering a sealed boss floor, the real native
                    // regeneration buff still works. Rest together, bounded
                    // by the same hunger/safety criteria as ordinary recovery.
                    if(destination>=6&&(floorDepth==4||floorDepth==9)&&partyRest(f,route,9,10)){
                        if(actReady(s,f))waitTurn(s,f);return;
                    }
                    vote(s,f,exit);return;
                }
                int report=f.getInt("divinationSerial",0);
                if(report>0&&report!=shownDivinationSerial&&f.getInt("pendingScrollToken",0)==0){
                    gesture(button(window(s,CoopNativeScene.DivinationWindow.class),"关闭占卜结果"),"onClick");
                    shownDivinationSerial=report;return;
                }
                if(!actReady(s,f))return;
                if(!"ACTIVE".equals(me.getString("life")))return;
                if(f.getInt("pendingScrollToken",0)>0){resolveUnknown(s,f);return;}
                // React only to native disclosed boss warning cells. A pumped Goo
                // may require more than one movement step to leave its radius.
                if(floorDepth==5&&destination>=6){
                    int warn=0;
                    for(int i=0;i<f.get("hazards").size;i+=2)if(f.get("hazards").getInt(i)==pos)warn=f.get("hazards").getInt(i+1);
                    if((warn&(4194304|8388608))!=0){
                        JsonValue foe=enemy(f,slot,false);
                        int chosen=route.escapeBoss(f,rejected,foe==null?-1:foe.getInt("cell"));
                        if(chosen>=0){move(s,f,chosen);return;}
                    }
                }
                // A permanent flame continuously renews Burning on cardinal
                // neighbors. Leave its real heat footprint before healing,
                // spending a talent point or waiting for regeneration.
                if(destination>=6&&(route.hazardMask[pos]&ETERNAL_FIRE_HEAT)!=0){
                    int escape=route.escapeEternalHeat(f,rejected);
                    if(escape>=0){move(s,f,escape);return;}
                    if(douseEternalFire(s,f,route))return;
                }
                if(destination>=6&&!mateLost&&!route.unsafe[pos]&&(route.hazardMask[other]&ETERNAL_FIRE_HEAT)!=0&&dist(pos,other,w)==1){
                    Routes mateRoute=new Routes(f,1-slot,Collections.emptySet(),false);
                    Routes freed=new Routes(f,1-slot,Collections.emptySet(),true);
                    if(mateRoute.escapeEternalHeat(f,Collections.emptySet())<0&&freed.distance[pos]==1){
                        int aside=route.sideStep(other,exit);
                        if(aside>=0&&!route.blockedByHeap(f,aside)){move(s,f,aside);return;}
                    }
                }
                boolean healing=false;for(JsonValue buff:me.get("buffs"))if("Healing".equals(buff.asString()))healing=true;
                if(destination>=6){
                    // Prefer a nearby native water step when it can extinguish
                    // in time; otherwise use an explicitly identified safe
                    // bottle on an endangered party member, never hidden data.
                    int water=-1;
                    for(int c=0;c<route.distance.length;c++)if(route.distance[c]==1&&route.terrain[c]==Terrain.WATER)water=c;
                    if(water<0&&hasBuff(me,"Burning")&&me.getInt("hp")<=10&&emergencySplash(s,f,me))return;
                    if(!mateLost&&hasBuff(mate,"Burning")&&mate.getInt("hp")<=10&&emergencySplash(s,f,mate))return;
                }
                if(!healing&&me.getInt("hp")*4<me.getInt("maxHp")*3
                        &&(destination<6||knownHealingStock(f)>1||!"EXPLORATION".equals(f.getString("mode"))
                        ||me.getInt("hp")*2<me.getInt("maxHp")||route.unsafe[pos])){
                    for(JsonValue i:f.get("inventory"))if(i.getBoolean("drinkAllowed")&&"PotionOfHealing".equals(i.getString("knownType",""))){
                        attempt(s,f,"heal",i.getInt("handle"));check(s.send(Kind.DRINK_POTION,i.getInt("handle"),0),"owned identified healing input");return;
                    }
                }
                // Spend only points that the real authority projects for this seat.
                for(JsonValue talent:f.get("talents"))if(talent.getBoolean("upgradeAllowed")){
                    check(s.send(Kind.UPGRADE_TALENT,talent.getInt("id"),talent.getInt("rank")),"native personal talent input");return;
                }
                // Burning and ooze are native disclosed status effects. Plan
                // toward the closest reachable safe water, not repeatedly into
                // blocked or burning terrain. Native damage is unchanged.
                boolean ooze=false,burning=false;
                for(JsonValue buff:me.get("buffs")){
                    if("Ooze".equals(buff.asString()))ooze=true;
                    if("Burning".equals(buff.asString()))burning=true;
                }
                if(destination>=6&&(burning||ooze)&&route.terrain[pos]!=Terrain.WATER){
                    int water=-1;
                    for(int c=0;c<route.distance.length;c++)if(route.distance[c]>0&&route.terrain[c]==Terrain.WATER
                            &&!container(heapAt(f,route.first[c]))&&(water<0||route.distance[c]<route.distance[water]))water=c;
                    // Don't spend more turns running toward distant water than
                    // the remaining status is likely to last.
                    if(water>=0&&route.distance[water]<=4){
                        move(s,f,route.first[water]);return;
                    }
                }
                if(destination>=6&&burning&&route.terrain[pos]==Terrain.WATER&&!route.unsafe[pos]){
                    waitTurn(s,f);return;
                }
                if(destination>=6&&(ooze||route.unsafe[pos])){
                    int best=-1,score=Integer.MIN_VALUE;
                    for(int c=0;c<route.terrain.length;c++)if(dist(pos,c,w)==1&&!route.occupied[c]&&!route.unsafe[c]&&passable(route.terrain[c])&&!stair(route.terrain[c])&&!container(heapAt(f,c))&&!rejected.contains(edge(pos,c))){
                        int value=(ooze&&route.terrain[c]==Terrain.WATER?100:0)-dist(c,other,w)*3;
                        if((route.unsafe[pos]||value>=90)&&value>score){score=value;best=c;}
                    }
                    if(best>=0){move(s,f,best);return;}
                }
                if(destination>=6&&(route.hazardMask[pos]&4)!=0){
                    int next=route.escapeToxicCloud(f,rejected);
                    if(next>=0&&next!=pos){
                        System.out.println("seat "+slot+" bounded escape from native toxic cloud on D"+floorDepth);
                        move(s,f,next);return;
                    }
                }
                if(destination>=6&&route.aquaticRisk[pos]){
                    Routes escape=new Routes(f,slot,rejected,false,false,false,true);
                    int next=escape.escapeAquatic(other);
                    if(next>=0&&next!=pos&&!container(heapAt(f,next))){
                        move(s,f,next);return;
                    }
                }
                // A wholly gas-covered room has no strict route at all. A
                // normal step through confusion (never fire/poison/etc.) is
                // safer than trapping two real heroes forever. Authority
                // may redirect the step because of the actual Vertigo buff.
                if(destination>=6&&route.hazardMask[pos]==2097152){
                    Routes escape=new Routes(f,slot,rejected,false,false,true);
                    int next=escape.escapeConfusion(other,visits);
                    if(next>=0&&next!=pos&&!container(heapAt(f,next))){
                        move(s,f,next);return;
                    }
                }
                // Never abandon a downed partner when a rescue can begin safely.
                boolean canRescue="READY".equals(f.getString("rescueEligibility","NOT_ACTIVE"));
                if(canRescue&&enemy(f,slot,true)==null&&dist(pos,other,w)==1){
                    attempt(s,f,"rescue",other);tap.invoke(s,other);
                    check(window(s,WndOptions.class).agentMinSelectOption(0),"actual rescue menu");return;
                }
                if(destination>=6&&"DOWNED".equals(mate.getString("life"))){
                    int approach=route.rescueApproach(f,slot);
                    if(approach>=0&&approach!=pos){move(s,f,approach);return;}
                }
                // Unlike a normal nearest-target policy, a healthy player
                // may spend a charged ranged action on the enemy pinning a
                // critically wounded teammate. Use only own clear sight.
                if(destination>=6){
                    JsonValue urgent=criticalAllyThreat(f,slot);
                    if(urgent!=null&&tryStaff(s,f,urgent.getInt("cell")))return;
                }
                JsonValue adjacent=enemy(f,slot,true);
                if(adjacent!=null){
                    // This is an actual known starting staff, not an injected
                    // spell or unobserved wand. Its native cast is available at
                    // melee range too and can avoid trading many weak hits.
                    if(destination>=6&&me.getInt("hp")*3<me.getInt("maxHp")&&readKnown(s,f,"ScrollOfTerror"))return;
                    if(destination>=6&&(me.getInt("hp")*2<me.getInt("maxHp")
                            ||bossFloor&&me.getInt("hp")*3<me.getInt("maxHp")*2)){
                        int best=route.emergencyRetreat(f,adjacent.getInt("cell"),other,bossFloor);
                        if(best>=0){move(s,f,best);return;}
                    }
                    if(destination>=6&&tryStaff(s,f,adjacent.getInt("cell")))return;
                    attempt(s,f,"attack",adjacent.getInt("cell"));tap.invoke(s,adjacent.getInt("cell"));return;
                }
                if("DOWNED".equals(mate.getString("life"))){
                    if(canRescue&&dist(pos,other,w)==1){
                        attempt(s,f,"rescue",other);tap.invoke(s,other);
                        check(window(s,WndOptions.class).agentMinSelectOption(0),"actual rescue menu");return;
                    }
                    int next=route.adjacent(other);if(next>=0&&next!=pos){move(s,f,next);return;}
                }
                JsonValue threat=enemy(f,slot,false);
                if(threat!=null){
                    int cell=threat.getInt("cell");
                    if(destination>=6&&me.getInt("hp")*2<me.getInt("maxHp")){
                        // Consider *all* personally visible DM100s, not just the nearest mob.
                        for(JsonValue ranged:f.get("entities"))if(ranged.getBoolean("hostile",false)
                                &&ranged.getInt("hp",0)>0&&"DM100".equals(ranged.getString("type",""))){
                            int cover=route.rangedCoverStep(f,ranged.getInt("cell"),other);
                            if(cover>=0){move(s,f,cover);return;}
                        }
                    }
                    if(dist(pos,cell,w)<=7&&clearShot(f,pos,cell)&&!refusedWand.contains(cell))
                        for(JsonValue i:f.get("inventory"))if(i.getBoolean("zapAllowed")&&i.getInt("wandCharges",-1)!=0
                                &&!"PARTY".equals(i.getString("zapAim",""))){
                            attempt(s,f,"zap",cell);s.beginZap(i.getInt("handle"),i.getString("zapAim","ENEMY"));tap.invoke(s,cell);return;
                        }
                    if(destination>=6&&"ACTIVE".equals(mate.getString("life"))){
                        boolean wounded=bossFloor?mate.getInt("hp")*3<mate.getInt("maxHp")*2:mate.getInt("hp")*4<mate.getInt("maxHp")*3;
                        if(bossFloor&&hasChargedRanged(f)){
                            int angle=route.rangedSupportStep(f,cell,other);
                            if(angle>=0&&angle!=pos){move(s,f,angle);return;}
                        }
                        // Keep the tile freed by the rear seat open; never
                        // reflexively walk back into a critical ally's escape.
                        int support=route.supportStep(cell,other,wounded,f);
                        if(route.keepCriticalRetreatLane(cell,other,wounded,bossFloor,
                                mate.getInt("hp")*2<mate.getInt("maxHp"),support)){waitTurn(s,f);return;}
                        if(support>=0&&support!=pos){move(s,f,support);return;}
                    }
                    if(destination>=6&&!bossFloor&&!mateLost&&"ACTIVE".equals(mate.getString("life"))){
                        int advance=route.combatCorridorStep(f,cell,other,me.getInt("hp")*2>=me.getInt("maxHp"),
                                mate.getInt("hp")*2>=mate.getInt("maxHp"));
                        if(advance==pos){waitTurn(s,f);return;}
                        if(advance>=0){move(s,f,advance);return;}
                    }
                    int next=route.adjacent(cell);
                    if(next>=0&&next!=pos&&dist(pos,other,w)<=(destination>=6?1:4)){move(s,f,next);return;}
                    // A two-tile separation needs regrouping too. Previously
                    // both clients stalled: attack approach required <=1, but
                    // regroup required >2. Follower first, leader only when
                    // the follower has no disclosed safe route.
                    if(destination>=6&&dist(pos,other,w)>1){
                        Routes follower=new Routes(f,1-slot,Collections.emptySet(),false);
                        if(slot==1||follower.adjacent(pos)<0){
                            int regroup=route.adjacent(other);
                            if(regroup>=0&&regroup!=pos){move(s,f,regroup);return;}
                        }
                    }
                    if(actions%20==0)System.out.println("COMBAT HOLD D"+floorDepth+" seat="+slot+" cells="+cells(f)
                            +" foe="+threat.getString("type")+"@"+cell+" route="+route.adjacent(cell)
                            +" regroup="+route.adjacent(other)+" ranged="+hasChargedRanged(f));
                    // Let mobile opponents approach rather than blindly
                    // repeatedly attacking beyond native melee reach.
                    waitTurn(s,f);return;
                }
                if(destination>=6&&!bossFloor&&!mateLost&&"COMBAT".equals(f.getString("mode"))
                        &&"ACTIVE".equals(mate.getString("life"))&&dist(pos,other,w)>1
                        &&me.getInt("hp")*2>=me.getInt("maxHp")){
                    // No personal target. Follow the visible teammate, never
                    // a hidden enemy; the front can keep advancing when clear.
                    int regroup=route.adjacent(other);
                    if(regroup>=0&&regroup!=pos&&!route.blockedByHeap(f,regroup)){move(s,f,regroup);return;}
                }
                if(floorDepth==10&&destination>=11){
                    // Visible corpse interaction is the native alternate prison
                    // boss entry. Move both real heroes into the disclosed room
                    // before using the normal map-tap interaction.
                    for(JsonValue corpse:f.get("entities"))if("DiedTengu".equals(corpse.getString("type"))&&visible(f,corpse.getInt("cell"))){
                        int cell=corpse.getInt("cell");
                        if(dist(pos,cell,w)>1){
                            int next=route.adjacent(cell);if(next>=0&&next!=pos){move(s,f,next);return;}
                        }else if(dist(other,cell,w)<=1){
                            attempt(s,f,"boss-interact",cell);tap.invoke(s,cell);return;
                        }else{waitTurn(s,f);return;}
                    }
                    if(f.getBoolean("masteryUnlocked")&&"NONE".equals(f.getString("subclass"))&&"EXPLORATION".equals(f.getString("mode"))){
                        int want=("WARRIOR".equals(me.getString("type"))?
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BERSERKER:
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WARLOCK).ordinal()+1;
                        for(JsonValue choice:f.get("availableSubclasses"))if(choice.asInt()==want){
                            attempt(s,f,"mastery",want);check(s.send(Kind.CHOOSE_SUBCLASS,want,0),"native personal mastery selection");return;
                        }
                    }
                }
                if(floorDepth>=6&&destination>=11&&"EXPLORATION".equals(f.getString("mode"))){
                    int healingStock=0;
                    for(JsonValue item:f.get("inventory"))if("PotionOfHealing".equals(item.getString("knownType","")))healingStock+=item.getInt("quantity");
                    for(JsonValue offer:f.get("shopOffers")){
                        String type=offer.getString("knownType","");
                        int cost=offer.getInt("price"),id=offer.getInt("id");
                        boolean healingNeed="PotionOfHealing".equals(type)&&healingStock<2;
                        boolean foodNeed=("Food".equals(type)||"SmallRation".equals(type)||"Pasty".equals(type))&&food(f)==0;
                        if((healingNeed||foodNeed)&&offer.getBoolean("canBuyHere")&&!refusedBuys.contains(id)
                                &&(f.getInt("gold")-cost>=f.getInt("recallPrice",500)||me.getInt("hp")*2<me.getInt("maxHp")||foodNeed)){
                            attempt(s,f,"buy",id);if(!s.send(Kind.BUY_OFFER,id,0)){refusedBuys.add(id);lastAttempt="";}return;
                        }
                    }
                }
                JsonValue pile=heapAt(f,pos);
                if(canOpen(f,pile)&&!refusedLoot.contains(pos)){open(s,f,pos);return;}
                if(pile!=null&&!refusedLoot.contains(pos)&&(pile.getInt("ashQuantity")>0||pile.getInt("goldQuantity")>0||pile.getInt("keyQuantity")>0
                        ||pile.getInt("itemHandle")>0&&(pile.getInt("pickupSlotMask")&(1<<slot))!=0)){
                    attempt(s,f,"loot",pos);menuAction(s,"拾取");return;
                }
                if(me.getInt("hunger",0)>(destination>=6?240:280)&&food(f)>0){
                    attempt(s,f,"eat",-1);menuAction(s,"进食");return;
                }
                if(destination>=6){
                    // Inspect only native disclosed +0 estimates/identified levels, never
                    // read hidden item data. Do not replace the mage's rechargeable staff.
                    for(int gearSlot:new int[]{1,3}){
                        JsonValue equipped=null,better=null;
                        for(JsonValue i:f.get("inventory"))if(i.getInt("equippedSlot")==gearSlot)equipped=i;
                        if(equipped!=null&&"MagesStaff".equals(equipped.getString("knownType","")))continue;
                        int old=equipped==null?0:equipped.getInt("equipmentTier",-1)*4+equipped.getInt("displayedLevel",0);
                        for(JsonValue i:f.get("inventory")){
                            int strength=i.getInt("strengthRequirement",-1),tier=i.getInt("equipmentTier",-1);
                            if(strength<0||tier<1||strength>me.getInt("heroStrength",0)||i.getBoolean("cursed")
                                    ||(i.getInt("equipSlotMask")&(1<<(gearSlot-1)))==0||rejectedEquipment.contains(i.getInt("handle")))continue;
                            int score=tier*4+i.getInt("displayedLevel",0);
                            if(score>old&&(better==null||score>better.getInt("equipmentTier")*4+better.getInt("displayedLevel",0)))better=i;
                        }
                        if(better!=null){
                            attempt(s,f,"equip",better.getInt("handle"));
                            int equipChoice=gearSlot==3&&(better.getInt("equipSlotMask")&(1<<6))!=0?7:gearSlot;
                            if(!s.send(Kind.EQUIP_ITEM,better.getInt("handle"),equipChoice)){rejectedEquipment.add(better.getInt("handle"));lastAttempt="";}
                            return;
                        }
                    }
                    // Use identification on a disclosed unknown potion stack; known
                    // healing/strength and ownership are real information, not fixtures.
                    for(JsonValue i:f.get("inventory"))if(i.getBoolean("targetScrollAllowed")&&"ScrollOfIdentify".equals(i.getString("knownType",""))){
                        JsonValue best=null;
                        for(JsonValue potion:f.get("inventory"))if(potion.getBoolean("drinkAllowed")&&potion.getBoolean("identifyTargetAllowed")
                                &&(best==null||potion.getInt("quantity")>best.getInt("quantity")))best=potion;
                        if(best!=null){attempt(s,f,"identify",best.getInt("handle"));if(!s.send(Kind.READ_TARGET_SCROLL,i.getInt("handle"),best.getInt("handle")))lastAttempt="";return;}
                    }
                    // Use only identified resources and actual legal target handles.
                    for(JsonValue i:f.get("inventory"))if(i.getBoolean("drinkAllowed")&&"PotionOfStrength".equals(i.getString("knownType",""))){
                        attempt(s,f,"strength",i.getInt("handle"));if(!s.send(Kind.DRINK_POTION,i.getInt("handle"),0))lastAttempt="";return;
                    }
                    for(JsonValue i:f.get("inventory"))if(i.getBoolean("targetScrollAllowed")&&"ScrollOfUpgrade".equals(i.getString("knownType",""))){
                        JsonValue equipped=upgradeTarget(f);
                        if(equipped!=null){
                            attempt(s,f,"upgrade",equipped.getInt("handle"));if(!s.send(Kind.READ_TARGET_SCROLL,i.getInt("handle"),equipped.getInt("handle")))lastAttempt="";return;
                        }
                    }
                }
                if(destination>=6&&"EXPLORATION".equals(f.getString("mode"))&&dist(pos,other,w)<=1
                        &&me.getInt("hp")*4>=me.getInt("maxHp")*3&&mate.getInt("hp")*4>=mate.getInt("maxHp")*3
                        &&!route.unsafe[pos]&&!route.unsafe[other]&&!burning&&!ooze&&readUnknown(s,f))return;
                if((destination>=6&&floorDepth==4||destination>=11&&floorDepth>=6&&floorDepth<10)&&partyRest(f,route)){
                    // Don't let one recovered hero explore into a new fight while
                    // the other is still badly wounded. Actual native WAIT only.
                    waitTurn(s,f);return;
                }
                if(destination>=6&&me.getInt("hp")*2<me.getInt("maxHp")&&me.getInt("hunger",0)<230&&food(f)>0
                        &&"EXPLORATION".equals(f.getString("mode"))&&dist(pos,other,w)<=1&&!route.unsafe[pos]){
                    waitTurn(s,f);return;
                }
                if(destination>=6&&me.getInt("hp")*2<me.getInt("maxHp")&&!healing
                        &&"EXPLORATION".equals(f.getString("mode"))&&dist(pos,other,w)<=1&&!route.unsafe[pos]
                        &&readKnown(s,f,"ScrollOfLullaby"))return;
                if(bossDefeated&&(floorDepth==5&&f.getInt("ashCredits")<=ashAtArrival
                        ||floorDepth==10&&destination>=11&&(!f.getBoolean("masteryUnlocked")||f.getInt("ashCredits")<=ashAtArrival))){
                    // Progression drops are mandatory and may be beyond the
                    // ordinary five-cell opportunistic-loot radius.
                    int reward=-1;
                    for(JsonValue heap:f.get("heaps")){
                        int c=heap.getInt("cell");
                        boolean progression=heap.getInt("ashQuantity")>0||(floorDepth==10&&!f.getBoolean("masteryUnlocked")
                                &&heap.getInt("image")==com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.MASK
                                &&(heap.getInt("pickupSlotMask")&(1<<slot))!=0);
                        if(progression&&!refusedLoot.contains(c)&&route.distance[c]>0&&(reward<0||route.distance[c]<route.distance[reward]))reward=c;
                    }
                    if(reward>=0){move(s,f,route.first[reward]);return;}
                }
                if(slot==1&&!mateLost){
                    if(leaderLast==other)leaderStill++;else{leaderStill=0;leaderLast=other;}
                    if(bossGate&&exit>=0&&damage(f)>floorStartDamage&&dist(pos,exit,w)<=1&&other!=exit){
                        if(leaderStill>=3&&dist(other,exit,w)>1){
                            int aside=route.sideStep(other,exit);if(aside>=0){move(s,f,aside);return;}
                        }
                        waitTurn(s,f);return;
                    }
                    if(dist(pos,other,w)>1){
                        int next=route.adjacent(other);if(next>=0&&next!=pos){move(s,f,next);return;}
                        if(destination>=6&&!route.unsafe[pos]&&douseEternalFire(s,f,route))return;
                        if(destination>=6&&healthyForTrap(me,mate)){
                            next=new Routes(f,slot,rejected,false,true).adjacent(other);
                            if(next>=0&&next!=pos){move(s,f,next);return;}
                        }
                    }
                    if(leaderStill>=2){
                        int aside=route.sideStep(other,exit);
                        if(aside>=0){move(s,f,aside);return;}
                    }
                    if(dist(pos,other,w)>1&&!loopRejected.isEmpty()&&loopResets<3){
                        loopResets++;rejected.removeAll(loopRejected);loopRejected.clear();repeatedEdges.clear();
                    }
                    waitTurn(s,f);return;
                }
                // Once the follower has reached the disclosed exit, converge
                // BEFORE opportunistic loot routing at *any* separation.
                // Otherwise the leader repeatedly leaves the rendezvous radius
                // to chase loot, then turns back, while the follower waits.
                if(destination>=6&&!mateLost&&bossGate&&exit>=0&&damage(f)>floorStartDamage
                        &&"EXPLORATION".equals(f.getString("mode"))&&"ACTIVE".equals(mate.getString("life"))
                        &&dist(other,exit,w)<=1&&!route.unsafe[pos]){
                    int toward=other==exit?route.adjacent(exit):route.first[exit];
                    if(toward>=0&&toward!=pos){move(s,f,toward);return;}
                    if(pos==exit||new Routes(f,slot,rejected,true).distance[exit]>=0){waitTurn(s,f);return;}
                }
                if(destination>=6&&"EXPLORATION".equals(f.getString("mode"))
                        &&"ACTIVE".equals(mate.getString("life"))&&dist(pos,other,w)>2&&!route.unsafe[pos]){
                    // Hold a fixed rendezvous while the follower can approach.
                    // Reversing each time separation exceeds two cells can
                    // make both test clients oscillate at a doorway.
                    // If the rear already reached the shared exit, meet it
                    // at the exit instead of making both seats wait for the other.
                    if(bossGate&&exit>=0&&damage(f)>floorStartDamage&&dist(other,exit,w)<=1){
                        int toward=other==exit?route.adjacent(exit):route.first[exit];
                        if(toward>=0&&toward!=pos){move(s,f,toward);return;}
                    }
                    if(new Routes(f,1-slot,Collections.emptySet(),false).adjacent(pos)>=0){waitTurn(s,f);return;}
                    int regroup=route.adjacent(other);
                    if(regroup>=0&&regroup!=pos){move(s,f,regroup);return;}
                }
                // Longer journeys deliberately collect nearby disclosed real
                // resources, rather than beelining through every floor.
                if(destination>2){
                    int best=-1;
                    for(JsonValue loot:f.get("heaps")){
                        int c=loot.getInt("cell");
                        boolean pickup=loot.getInt("ashQuantity")>0||loot.getInt("goldQuantity")>0||loot.getInt("keyQuantity")>0
                                ||loot.getInt("itemHandle")>0&&(loot.getInt("pickupSlotMask")&(1<<slot))!=0;
                        boolean ordinaryChest=container(loot)&&canOpen(f,loot)&&("CHEST".equals(loot.getString("type"))
                                ||"LOCKED_CHEST".equals(loot.getString("type"))||"CRYSTAL_CHEST".equals(loot.getString("type")));
                        if(!refusedLoot.contains(c)&&(pickup||ordinaryChest)&&route.distance[c]>=1&&route.distance[c]<=5
                                &&(best<0||route.distance[c]<route.distance[best]))best=c;
                    }
                    if(best>=0){move(s,f,route.first[best]);return;}
                }
                // Leader moves toward an exit after actually dealing damage.
                // If a teammate blocks the sole route, wait for its side-step.
                if(bossGate&&exit>=0&&damage(f)>floorStartDamage){
                    if(pos==exit){waitTurn(s,f);return;}
                    if(route.distance[exit]>=0){move(s,f,route.first[exit]);return;}
                    Routes ignoringMate=new Routes(f,slot,rejected,true);
                    if(ignoringMate.distance[exit]>=0){waitTurn(s,f);return;}
                }
                // Obtain visible native keys before a locked door.
                int key=-1;
                for(JsonValue h:f.get("heaps"))if(h.getInt("keyQuantity")>0&&route.distance[h.getInt("cell")]>0
                        &&(key<0||route.distance[h.getInt("cell")]<route.distance[key]))key=h.getInt("cell");
                if(key>=0){move(s,f,route.first[key]);return;}
                int door=-1,doorStep=-1;
                if(f.getInt("ironKeys")>0||f.getInt("wornKeys")>0)for(int c=0;c<route.terrain.length;c++)if((route.terrain[c]==Terrain.LOCKED_DOOR&&f.getInt("ironKeys")>0)||(route.terrain[c]==Terrain.LOCKED_EXIT&&f.getInt("wornKeys")>0)){
                    int next=route.adjacent(c);if(next>=0){door=c;doorStep=next;break;}
                }
                if(door>=0){
                    if(doorStep==pos){attempt(s,f,"unlock",door);tap.invoke(s,door);}
                    else move(s,f,doorStep);
                    return;
                }
                // Exercise the real search control before relying on passive
                // observation, and survey unexplored walls when an area has no exit.
                if(searches==0&&route.wallAdjacent(pos)&&!searched[pos]){search(s,f);return;}
                int next=route.frontier(visits);
                if(next>=0){move(s,f,next);return;}
                // Shared map can have an occupied bottleneck; only route
                // computation ignores a teammate, never the submitted move.
                if(new Routes(f,slot,rejected,true).frontier(visits)>=0){waitTurn(s,f);return;}
                // The optional original room puzzle may be solved with a
                // disclosed identified Frost potion, not blind experimentation.
                if(destination>=6&&!route.unsafe[pos]&&douseEternalFire(s,f,route))return;
                if(bossGate&&exit>=0&&route.distance[exit]>=0&&pos!=exit){move(s,f,route.first[exit]);return;}
                int searchStep=route.searchPosition(searched);
                if(searchStep>=0){
                    if(searchStep==pos)search(s,f);else move(s,f,searchStep);
                    return;
                }
                if(new Routes(f,slot,rejected,true).searchPosition(searched)>=0){waitTurn(s,f);return;}
                if(destination>=6&&readKnown(s,f,"ScrollOfMagicMapping"))return;
                if(destination>=6&&healthyForTrap(me,mate)){
                    Routes risk=new Routes(f,slot,rejected,false,true);
                    int riskNext=bossGate&&exit>=0&&damage(f)>floorStartDamage&&risk.distance[exit]>0
                            ?risk.first[exit]:risk.frontier(visits);
                    if(riskNext<0)riskNext=risk.searchPosition(searched);
                    if(riskNext>=0&&riskNext!=pos){
                        System.out.println("seat "+slot+" last-resort disclosed trap route toward "+riskNext+" on D"+floorDepth);
                        move(s,f,riskNext);return;
                    }
                }
                // Hazards are dynamic instead of permanent terrain. An empty
                // route inside visible gas is not definitive proof of a dead
                // end. Briefly hold position if safe; the original blobs age.
                // Native Freezing is finite and does not itself deal HP
                // damage. A full cold pool can temporarily cover every legal
                // neighboring tile. Do not mistake that for an impossible
                // floor, but never hold deliberately in damage-bearing blobs
                // or a visible piranha's immediate reach.
                int localMask=route.hazardMask[pos];
                boolean controlOnly=localMask!=0&&(localMask&~(16|2097152))==0&&!route.aquaticRisk[pos];
                if(destination>=6&&(!route.unsafe[pos]||controlOnly)
                        &&f.get("hazards").size>0&&hazardWaits<24){
                    if(hazardWaits==0&&controlOnly)System.out.println("seat "+slot+" bounded wait for native control blob mask="+localMask+" on D"+floorDepth);
                    hazardWaits++;waitTurn(s,f);return;
                }
                if(!loopRejected.isEmpty()&&loopResets<3){
                    // All currently usable alternatives exhausted. Lift
                    // only the temporary exploration avoidance, never an
                    // authority-rejected edge or an actual hazard.
                    loopResets++;rejected.removeAll(loopRejected);loopRejected.clear();repeatedEdges.clear();
                    waitTurn(s,f);return;
                }
                throw new AssertionError("no disclosed reachable frontier, eligible exit or unsearched wall after "+searches
                        +" searches; "+route.localDiagnostic()+" hazards="+f.get("hazards")+"\n"+map(f));
            }
            void resetFloor(JsonValue f){
                floorDepth=f.getInt("depth");generation=f.getLong("floorGeneration");originalStream=f.getString("stream");
                donationCell=donationImage=donationAside=donationHandle=-1;donationExpiry=-1;donationPublished=donatedThisFloor=false;
                floorStartDamage=damage(f);ashAtArrival=f.getInt("ashCredits");bossSeen=bossDefeated=false;refusedBuys.clear();refusedSales.clear();
                visits=new int[f.getInt("width")*f.getInt("height")];searched=new boolean[visits.length];
                current=target=attemptFrom=attemptTarget=leaderLast=arrivedMove=-1;leaderStill=0;
                searches=searchDisclosures=hazardWaits=0;searchRecoveryObserved=false;
                lastAttempt="";priorSequence=-1;priorInventory="";arrived=false;arrival=null;
                rejected.clear();refusedLoot.clear();refusedWand.clear();refusedSplashes.clear();refusedReads.clear();
                repeatedEdges.clear();loopRejected.clear();loopResets=noSubmitStreak=0;
                disclosedCount=progressLoot=progressContainers=-1;progressDamage=-1;
            }
            void afterArrival(CoopNativeScene s,JsonValue f)throws Exception{
                int depth=f.getInt("depth");
                String arrivalMarker=depth==destination?"arrival":"arrival-D"+depth;
                check(depth==floorDepth+1&&f.getLong("floorGeneration")>generation
                        &&!originalStream.equals(f.getString("stream")),"new native floor generation and stream");
                check(hero(f,0).getInt("id")==ids[0]&&hero(f,1).getInt("id")==ids[1]
                        &&"WARRIOR".equals(hero(f,0).getString("type"))&&"MAGE".equals(hero(f,1).getString("type")),
                        "same two original hero identities after actual transition");
                if(!arrived){
                    boolean lost="LOST".equals(hero(f,slot).getString("life"));
                    boolean eitherLost=lost||"LOST".equals(hero(f,1-slot).getString("life"));
                    check(damage(f)>floorStartDamage&&priorSequence>=0
                            &&(lost?allowRecall&&f.getLong("lastSequence")==priorSequence:f.getLong("lastSequence")>priorSequence),
                            "real combat and native stair sequence (spectator does not vote)");
                    if(slot==0&&floorDepth==1&&!lost)check(searches>0&&searchRecoveryObserved,"real intentional search committed with native recovery");
                    if(floorDepth==5||floorDepth==10)check(bossSeen&&bossDefeated&&f.getInt("ashCredits")>ashAtArrival,"actual native regional boss defeated and new shared ash collected");
                    if(floorDepth==10&&!lost)check(f.getBoolean("masteryUnlocked")&&!"NONE".equals(f.getString("subclass")),"native mastery preserved after D10");
                    check(inventory(f).equals(priorInventory),"own inventory preserved across floor");
                    check(!eitherLost||allowRecall&&depth<destination,"final journey gate requires BOTH original heroes ACTIVE");
                    if(!eitherLost)check("ACTIVE".equals(hero(f,0).getString("life"))&&"ACTIVE".equals(hero(f,1).getString("life")),"both alive on arrival");
                    arrival=new int[]{hero(f,0).getInt("cell"),hero(f,1).getInt("cell")};
                    check(eitherLost||arrival[0]!=arrival[1],"separate active arrival positions");
                    mark(arrivalMarker,f.getString("stream")+" "+f.getLong("floorGeneration")+" "+cells(f)+" "+damage(f));
                    arrived=true;lastAttempt="";
                    System.out.println("PASS native D"+floorDepth+" -> D"+depth+"; seat "+slot+" decisions="+actions+" map moves="+steps+" melee="+attacks+" loot="+loots+" containers="+containers+" searches="+searches+" search doors="+searchDisclosures+" search recovery observed="+searchRecoveryObserved+" team dealt="+damage(f));
                }
                if(!both(arrivalMarker))return;
                check(receipt(root,arrivalMarker+"-0").equals(receipt(root,arrivalMarker+"-1")),"both independently observed same new floor arrival");
                if(depth<destination){resetFloor(f);return;}
                boolean a=hero(f,0).getInt("cell")!=arrival[0],b=hero(f,1).getInt("cell")!=arrival[1];
                if(hero(f,slot).getInt("cell")!=arrival[slot])check(hero(f,slot).getInt("cell")==arrivedMove,"fresh D2 native movement");
                if(a&&b){
                    CoopNativeClient c=(CoopNativeClient)client.get(s);
                    if(c.rttMillis()<0)return;
                    check(((Map<?,?>)drawn.get(s)).containsKey(ids[slot])&&rendered(),"D2 GL sprite and rendered contents");
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+cells(f)+" "+slot+" "+f.getLong("revision")+" "+c.rttMillis());
                    complete=true;return;
                }
                if(actReady(s,f)){
                    if(arrivedMove<0){
                        // The earlier D1 seat helper allowed only four terrain
                        // types; D2 can spawn in water/empty-special rooms.
                        Routes route=new Routes(f,slot,Collections.emptySet(),false);
                        for(int c=0;c<route.distance.length;c++)if(route.distance[c]==1&&visible(f,c)&&!stair(route.terrain[c])&&!container(heapAt(f,c))){
                            arrivedMove=c;break;
                        }
                        check(arrivedMove>=0,"D2 has a visible nonhazardous adjacent native step: "+Arrays.toString(route.terrain));
                        tap.invoke(s,arrivedMove);
                    }
                    else if(hero(f,slot).getInt("cell")!=arrival[slot])gesture(button(s,"等待"),"onClick");
                }
            }
            // Bounded trace of frames actually disclosed to this client. An
            // unexpected downing during a chain of original automatic actors
            // must be diagnosable without seeing a hidden map or inventory.
            void rememberFrame(JsonValue f){
                JsonValue a=hero(f,0),b=hero(f,1),e=f.get("event");
                StringBuilder detail=new StringBuilder();
                for(JsonValue entity:f.get("entities")){
                    int c=entity.getInt("cell");
                    if(entity.getBoolean("hostile",false)&&(dist(c,a.getInt("cell"),f.getInt("width"))<=3
                            ||dist(c,b.getInt("cell"),f.getInt("width"))<=3))
                        detail.append(' ').append(entity.getString("type")).append('@').append(c).append(':').append(entity.getInt("hp"));
                }
                StringBuilder hazards=new StringBuilder();
                for(int i=0;i<f.get("hazards").size;i+=2){
                    int c=f.get("hazards").getInt(i);
                    if(dist(c,a.getInt("cell"),f.getInt("width"))<=1||dist(c,b.getInt("cell"),f.getInt("width"))<=1)
                        hazards.append(' ').append(c).append('=').append(f.get("hazards").getInt(i+1));
                }
                recentFrames.addLast("D"+f.getInt("depth")+" rev="+f.getLong("revision")+" time="+f.getFloat("time")
                        +" due="+f.getInt("dueSlot")+" A="+a.getInt("hp")+"@"+a.getInt("cell")
                        +" B="+b.getInt("hp")+"@"+b.getInt("cell")+" event="+(e==null?"none":
                        e.getString("type","")+" "+e.getString("kind","")+" actor="+e.getInt("actorId",-1)
                                +" from="+e.getInt("from",-1)+" to="+e.getInt("to",-1)+" target="+e.getInt("targetId",-1))
                        +" near="+detail+" hazards="+hazards+" rescue="+f.getString("rescueEligibility","NOT_ACTIVE")+" attempted="+lastAttempt);
                while(recentFrames.size()>40)recentFrames.removeFirst();
            }
            @Override public void render(){
                super.render();
                JsonValue f=null;
                try{
                    if(Game.scene() instanceof CoopNativeScene)f=(JsonValue)shown.get((CoopNativeScene)Game.scene());
                    check(System.nanoTime()<deadline,"journey timeout, seat "+slot+" decisions "+actions
                            +(f==null?"":" "+diagnostic((CoopNativeScene)Game.scene(),f)));
                    if(complete){if(java.nio.file.Files.exists(root.resolve("stop")))finish();return;}
                    if(!(Game.scene() instanceof CoopNativeScene)||f==null)return;
                    CoopNativeScene s=(CoopNativeScene)Game.scene();
                    String terminalNotice=(String)notice.get(s);
                    check(!terminalNotice.contains("NATIVE_FAILURE")&&!terminalNotice.contains("NATIVE_STOPPED"),
                            "native authority terminal failure: "+terminalNotice+" "+diagnostic(s,f));
                    if(progressRevision!=f.getLong("revision")||progressEpoch!=f.getLong("inputEpoch")
                            ||!progressStream.equals(f.getString("stream"))){
                        rememberFrame(f);
                        progressRevision=f.getLong("revision");progressEpoch=f.getLong("inputEpoch");
                        progressStream=f.getString("stream");lastProgress=System.nanoTime();
                    }
                    check(System.nanoTime()-lastProgress<35_000_000_000L,"no native frame/input progress: "+diagnostic(s,f));
                    String n=(String)notice.get(s);
                    check(n==null||!n.matches(".*(NATIVE_STOPPED|NATIVE_FAILURE|SAVE_FAILURE|PARTY_FAILED).*"),"authority terminal: "+diagnostic(s,f));
                    if(f.getBoolean("paused"))return;
                    String life=hero(f,0).getString("life")+":"+hero(f,1).getString("life");
                    if(!life.equals(lastLife)){
                        if(lastLife.contains("LOST")&&!life.contains("LOST")&&life.equals("ACTIVE:ACTIVE")){
                            check(allowRecall,"unexpected recall");
                            check(f.getInt("ashCredits")==observedAsh-1&&f.getInt("gold")==observedGold-f.getInt("recallPrice"),
                                    "actual recall debits exact shared price and one seal");
                            if(spectatorObserved){
                                check(hero(f,slot).getInt("id")==lostId&&inventory(f).equals(lostInventory)
                                        &&!f.getBoolean("spectator")&&f.getInt("cameraTargetId")==lostId,
                                        "original spectator camera, identity and own inventory restored");
                            }
                            spectatorObserved=false;lostInventory=null;
                            capture(root,"game-D"+f.getInt("depth")+"-recalled-seat-"+slot);
                            System.out.println("PASS actual journey merchant recall, same original hero and paid shared cost seat="+slot);
                        }

                        System.out.println("seat "+slot+" D"+f.getInt("depth")+" life="+life+" A="+hero(f,0).getInt("hp")+" hunger="+hero(f,0).getInt("hunger")+" buffs="+hero(f,0).get("buffs")
                            +" B="+hero(f,1).getInt("hp")+" hunger="+hero(f,1).getInt("hunger")+" buffs="+hero(f,1).get("buffs")+" recent="+lastAttempt+" personal food="+food(f)+" "+diagnostic(s,f));
                        if(life.contains("DOWNED")){
                            for(String trace:recentFrames)System.out.println("DOWNING FRAME "+trace);
                            JsonValue downedSelf=hero(f,slot);
                            if("DOWNED".equals(downedSelf.getString("life"))){
                                com.watabou.noosa.Image body=(com.watabou.noosa.Image)((Map<?,?>)drawn.get(s)).get(downedSelf.getInt("id"));
                                check(body!=null&&Math.abs(body.angle)==90f,"local downed body projected even without active vision");
                                check(rendered(),"downed ember-state rendered in live GL window");
                                System.out.println("PASS live GL own downed body, original armor silhouette and ember marker");
                            }
                        }
                        lastLife=life;
                    }
                    observedGold=f.getInt("gold");observedAsh=f.getInt("ashCredits");
                    check(f.getInt("slot")==slot&&!f.getBoolean("partyFailed"),"authenticated live party (native life "+life+")");
                    if(visits==null){
                        check(f.getInt("depth")==resumeDepth,
                                resumeDepth==1?"starts on generated D1":"starts at explicitly requested real checkpoint depth");
                        if(resumeDepth>1)System.out.println("RESUMED REAL CHECKPOINT D"+resumeDepth+" cumulative damage="+damage(f));
                        ids=new int[]{hero(f,0).getInt("id"),hero(f,1).getInt("id")};
                        resetFloor(f);
                        mark("journey-start",originalStream+" "+cells(f));
                    }
                    if(!both("journey-start"))return;
                    if("1".equals(System.getenv("TPD_GRAPHICAL_CAPTURE"))){
                        // The simulation update can precede the next actual GPU draw.
                        // Wait for a second frame on this generation; don't mislabel
                        // an old-floor framebuffer as a new floor.
                        JsonValue prior=priorCapturedFrame;priorCapturedFrame=f;
                        if(prior!=null&&prior.getLong("floorGeneration")==f.getLong("floorGeneration")){
                            capture(root,"game-D"+f.getInt("depth")+"-arrival-seat-"+slot);
                            JsonValue victim=enemy(f,slot,false),previousVictim=enemy(prior,slot,false);
                            if("COMBAT".equals(f.getString("mode"))&&"COMBAT".equals(prior.getString("mode"))
                                    &&victim!=null&&previousVictim!=null
                                    &&dist(hero(f,slot).getInt("cell"),victim.getInt("cell"),f.getInt("width"))<=2)
                                capture(root,"game-D"+f.getInt("depth")+"-combat-seat-"+slot);
                            if("DOWNED".equals(hero(f,slot).getString("life"))&&"DOWNED".equals(hero(prior,slot).getString("life")))
                                capture(root,"game-D"+f.getInt("depth")+"-downed-seat-"+slot);
                        }
                    }
                    if(f.getInt("depth")>floorDepth){afterArrival(s,f);return;}
                    check(f.getInt("depth")==floorDepth&&f.getString("stream").equals(originalStream),"current journey stream");
                    play(s,f);
                }catch(Throwable failure){
                    if(f!=null)System.err.println("Last disclosed map (seat "+slot+"):\n"+map(f));
                    for(String trace:recentFrames)System.err.println("SEEN FRAME "+trace);
                    failure.printStackTrace(System.err);System.exit(1);
                }
            }
        },config);
        check(java.nio.file.Files.exists(root.resolve("seat-"+slot+".done")),"journey exited before destination floor");
    }
}
