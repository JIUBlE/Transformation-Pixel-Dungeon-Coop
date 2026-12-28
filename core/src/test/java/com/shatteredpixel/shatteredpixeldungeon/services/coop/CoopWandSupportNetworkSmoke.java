package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real two independent TCP clients exercise player-targeted native magic, not a mock client. */
public final class CoopWandSupportNetworkSmoke {
    private static JsonValue wand(JsonValue f){
        for(JsonValue i:f.get("inventory"))if("WandOfTransfusion".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private transfusion wand");
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-support-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:run.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero caster=run.party.heroes()[1],recipient=run.party.heroes()[0];
                    // Deterministic placement fixture; both remain real native Actors.
                    for(int cell=0;cell<run.floor.length();cell++){
                        if(run.floor.insideMap(cell)&&run.floor.passable[cell]&&!run.floor.pit[cell]
                                &&run.floor.adjacent(caster.pos,cell)&&Actor.findChar(cell)==null&&run.floor.traps.get(cell)==null){
                            recipient.pos=cell;break;
                        }
                    }
                    check(run.floor.adjacent(caster.pos,recipient.pos),"ally placement");
                    caster.HT=40;caster.HP=40;recipient.HT=40;recipient.HP=10;
                    WandOfTransfusion w=new WandOfTransfusion();w.level(2);w.identify(false);w.curCharges=w.maxCharges;
                    check(w.collect(caster.belongings.backpack),"native support wand fixture");
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"support-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            for(int tries=0;a.f().getInt("dueSlot")!=1&&tries<12;tries++){
                long rev=a.f().getLong("revision");
                int id=player(a.f(),0).getInt("id");
                check(a.client.submit(Kind.WAIT,-1,0)>=0,"wait for mage");
                await(()->a.event(id,"WAIT",rev)!=null,a,b);
                await(()->stable(a,b),a,b);
            }
            await(()->stable(a,b)&&b.f().getInt("dueSlot")==1,a,b);
            JsonValue w=wand(b.f());
            check(w.getBoolean("zapAllowed")&&"CHARACTER".equals(w.getString("zapAim")),"support selector capability");
            int handle=w.getInt("handle"),charge=w.getInt("wandCharges");
            int selfHp=player(b.f(),1).getInt("hp"),allyHp=player(b.f(),0).getInt("hp"),cell=player(b.f(),0).getInt("cell");
            int actor=player(b.f(),1).getInt("id");
            long rev=b.f().getLong("revision"),seq=b.client.submit(Kind.ZAP_WAND,handle,cell);
            await(()->a.event(actor,"ZAP_WAND",rev)!=null&&b.event(actor,"ZAP_WAND",rev)!=null,a,b);
            JsonValue e0=a.event(actor,"ZAP_WAND",rev),e1=b.event(actor,"ZAP_WAND",rev);
            check(e0.getLong("actionId")==e1.getLong("actionId")&&e1.getLong("inputSequence")==seq&&e0.getLong("inputSequence")==-1,"same accepted support event");
            check(e0.getInt("targetCell")==cell&&e1.getInt("targetCell")==cell
                    &&e0.get("castTrace").size==2&&e1.get("castTrace").size==2,"both received real healing trajectory");
            check(player(a.f(),0).getInt("hp")==allyHp+8&&player(b.f(),0).getInt("hp")==allyHp+8
                    &&player(a.f(),1).getInt("hp")==selfHp-2&&player(b.f(),1).getInt("hp")==selfHp-2,"both see exact real heal and self damage");
            check(wand(b.f()).getInt("wandCharges")==charge-1,"one physical charge");
            for(JsonValue i:a.f().get("inventory"))check(i.getInt("handle")!=handle,"no partner wand handle");
            System.out.println("PASS native two TCP clients: explicit teammate target, shared heal and self HP cost, private charge, visible path");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
