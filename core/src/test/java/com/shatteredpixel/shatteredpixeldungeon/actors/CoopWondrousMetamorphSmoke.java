package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public final class CoopWondrousMetamorphSmoke {
    static void check(boolean yes,String reason){if(!yes)throw new AssertionError(reason);}
    static int scrolls(Hero hero){
        int n=0;for(Item item:hero.belongings)if(item instanceof ScrollOfMetamorphosis)n+=item.quantity();return n;
    }
    static float deadline(Hero hero){return Actor.absoluteTime()+Math.max(0,hero.cooldown());}
    static void sameTime(Hero h,float expected){check(Math.abs(deadline(h)-expected)<.002f,"no additional action time");}
    static void connect(CoopGeneratedRun r){
        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
    }
    public static int fixture(CoopGeneratedRun r,int seat)throws Exception{
        int target=CoopDuelistSmoke.ElementalWondrousAreaSmoke.fixture(r,seat,"PositiveRandomTransmogrify");
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        // Controlled real native talent rank, not a fabricated scroll or selected effect.
        Talent owned=null;
        for(Talent t:h.talents.get(0).keySet())if(CoopMetamorph.safe(t)){owned=t;break;}
        check(owned!=null,"duelist has an audited native source");
        h.talents.get(0).put(owned,1);
        check(scrolls(h)==0&&scrolls(peer)==0,"no physical metamorph scroll");
        CursedWand.RandomTransmogrify effect=new CursedWand.RandomTransmogrify();
        Ballistica bolt=new Ballistica(h.pos,target,Ballistica.STOP_TARGET);
        check(effect.valid(null,h,bolt,true)&&!effect.valid(null,h,bolt,false),"native null-origin negative remains invalid");
        check(CoopMetamorph.canOpenWondrous(h),"true positive source available");
        CoopDuelistSmoke.ElementalWondrousAreaSmoke.selectionState(h,Actor.findChar(target),"PositiveRandomTransmogrify");
        return h.pos+1;
    }
    public static int code(JsonValue frame){
        for(JsonValue row:frame.get("talents"))if(row.getInt("tier")==1&&row.getInt("rank")==1&&row.getInt("metamorphTypeMask")!=0)
            for(Talent.TalentType t:Talent.COMMON_TYPES)if((row.getInt("metamorphTypeMask")&(1<<t.ordinal()))!=0)
                return CoopMetamorph.encode(1,row.getInt("id"),t.ordinal());
        throw new AssertionError("no ranked native source in personal selector");
    }
    static JsonValue verify(CoopGeneratedRun r,int seat,String phase){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        check(r.party.pendingReadSource(h)==null&&scrolls(h)==0&&scrolls(peer)==0,"source-only; no detached or created scroll");
        JsonValue own=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(seat),true,-1));
        JsonValue other=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(1-seat),true,-1));
        CoopNativeClient.validateFrame(own,seat);CoopNativeClient.validateFrame(other,1-seat);
        if(phase.equals("none")){
            check(!r.party.hasPendingRead(h)&&own.getInt("pendingScrollToken")==0,"cleared source");
        }else{
            check(r.party.pendingWondrousMetamorph(h)&&r.party.hasPendingRead(h)&&own.getInt("pendingScrollToken")>0
                    &&own.getString("pendingScrollType").equals("WondrousMetamorph"+phase),"real private "+phase+" frame");
            if(phase.equals("Source"))check(own.get("metamorphChoices").size==0&&code(own)>0,"no premade choice; native source mask");
            else check(own.get("metamorphChoices").size>0&&own.getInt("metamorphRank")==1,"native weighted replacement at original rank");
        }
        check(!r.party.hasPendingRead(peer)&&other.getInt("pendingScrollToken")==0&&other.get("metamorphChoices").size==0,
                "peer never receives source/choice metadata");
        return own;
    }
    static void cast(CoopGeneratedRun r,int seat,int target){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        long rng=Random.coopBaseState();float old=deadline(h),delay=h.attackDelay(),p=deadline(peer);
        long count=h.actionSpendCount();
        check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.canAimForCoop(h,target)
                &&Random.coopBaseState()==rng,"live positive original effect preview no RNG spend");
        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,true);
        sameTime(h,old+delay);sameTime(peer,p);
        check(h.actionSpendCount()==count+1,"single actual Crown action");
        verify(r,seat,"Source");
    }
    static void source(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat];
        JsonValue f=verify(r,seat,"Source");int token=f.getInt("pendingScrollToken"),code=code(f);
        // A stolen token from the other seat is rejected by the actual input arbiter.
        check(!r.party.inputs().submit(1-seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.RESOLVE_PENDING_SCROLL,code,token),
                "peer cannot use source token");
        CoopEquipmentSmoke.act(r,h,Kind.RESOLVE_PENDING_SCROLL,code,token+100,false);
        float clock=deadline(h);long rng=Random.coopBaseState();
        CoopEquipmentSmoke.act(r,h,Kind.RESOLVE_PENDING_SCROLL,code,token,true);
        sameTime(h,clock);check(Random.coopBaseState()!=rng,"actual weighted native choice draws once");
        JsonValue choice=verify(r,seat,"Choice");
        check(choice.getInt("pendingScrollToken")!=token,"source epoch rotated");
        CoopEquipmentSmoke.act(r,h,Kind.CANCEL_PENDING_SCROLL,-1,token,false);
    }
    static void complete(CoopGeneratedRun r,int seat,boolean cancel){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        JsonValue f=verify(r,seat,"Choice");int token=f.getInt("pendingScrollToken"),id=f.get("metamorphChoices").getInt(0),old=f.getInt("metamorphOld");
        Talent before=Talent.values()[old-1],after=Talent.values()[id-1];
        int n=Statistics.metamorphosis;float clock=deadline(h);
        check(!r.party.inputs().submit(1-seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.CANCEL_PENDING_SCROLL,-1,token),
                "peer cancellation rejected");
        String peerTalents=peer.talents.toString();
        CoopEquipmentSmoke.act(r,h,cancel?Kind.CANCEL_PENDING_SCROLL:Kind.RESOLVE_PENDING_SCROLL,cancel?-1:id,token,true);
        sameTime(h,clock);verify(r,seat,"none");
        check(peer.talents.toString().equals(peerTalents),"peer talents unchanged");
        check(cancel?h.talents.get(0).get(before)==1&&Statistics.metamorphosis==n:
                !h.talents.get(0).containsKey(before)&&h.talents.get(0).get(after)==1
                        &&h.metamorphedTalents.get(before)==after&&Statistics.metamorphosis==n+1,
                "original private native replacement or no-effect cancellation");
        CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
    }
    static void checkpoint(CoopGeneratedRun r,int seat,String phase,String path)throws Exception{
        JsonValue f=verify(r,seat,phase);
        Bundle root=r.checkpoint(),receipt=new Bundle();
        receipt.put("token",f.getInt("pendingScrollToken"));
        int[] choices=new int[f.get("metamorphChoices").size];for(int i=0;i<choices.length;i++)choices[i]=f.get("metamorphChoices").getInt(i);
        receipt.put("choices",choices);
        root.put("wondrous_metamorph_test",receipt);
        try(CoopRoomStore s=new CoopRoomStore(Paths.get(path))){s.write(root);}
    }
    static void restored(CoopGeneratedRun r,int seat,String phase,Bundle receipt){
        JsonValue f=verify(r,seat,phase);
        check(f.getInt("pendingScrollToken")==receipt.getInt("token"),"exact persistent selector epoch");
        int[] choices=new int[f.get("metamorphChoices").size];for(int i=0;i<choices.length;i++)choices[i]=f.get("metamorphChoices").getInt(i);
        check(Arrays.equals(choices,receipt.getIntArray("choices")),"same no-reroll choices across JVM");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-metamorph-native-"),"0.3.2fix1",1006);
        if(mode.equals("write")||mode.equals("cancel-source")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                int cell=fixture(r,seat);cast(r,seat,cell);
                if(mode.equals("write"))checkpoint(r,seat,"Source",path);
                else{
                    Hero h=r.party.heroes()[seat];int token=r.party.pendingReadToken(h);float clock=deadline(h);long rng=Random.coopBaseState();int n=Statistics.metamorphosis;
                    CoopEquipmentSmoke.act(r,h,Kind.CANCEL_PENDING_SCROLL,-1,token,true);
                    sameTime(h,clock);check(Random.coopBaseState()==rng&&Statistics.metamorphosis==n,"native source cancellation no draw or metamorph");
                    verify(r,seat,"none");
                }
            }
        }else{
            String input=mode.equals("read")?path:path+"-choice";
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(input));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                connect(r);Bundle receipt=store.read().getBundle("wondrous_metamorph_test");
                restored(r,seat,mode.equals("read")?"Source":"Choice",receipt);
                if(mode.equals("read")){source(r,seat);checkpoint(r,seat,"Choice",path+"-choice");}
                else complete(r,seat,mode.equals("cancel-choice"));
            }
        }
        System.out.println("PASS original null-origin Wondrous metamorph seat="+seat+" "+mode);
    }
}
