package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two genuine sockets, real authority and original generated terrain; initial items/position are fixtures. */
public final class CoopWandFireNetworkSmoke {
    private static boolean cursed;
    private static JsonValue wand(JsonValue f){
        for(JsonValue i:f.get("inventory"))if((cursed?"WandOfCursedFlame":"WandOfFireblast").equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private fire wand");
    }
    private static boolean fire(JsonValue f,int cell){
        JsonValue data=f.get("hazards");
        for(int i=0;i+1<data.size;i+=2)if(data.getInt(i)==cell&&(data.getInt(i+1)&(cursed?64:2))!=0)return true;
        return false;
    }
    private static int[] line(CoopGeneratedRun r){
        for(int a=0;a<r.floor.length();a++)for(int d:new int[]{1,r.floor.width(),-1,-r.floor.width()}){
            boolean ok=true;
            for(int i=0;i<5;i++){
                int c=a+d*i;
                if(!r.floor.insideMap(c)||!r.floor.passable[c]||Actor.findChar(c)!=null
                        ||r.floor.traps.get(c)!=null||r.floor.heaps.get(c)!=null||r.floor.getTransition(c)!=null){ok=false;break;}
            }
            if(ok)return new int[]{a,a+d,a+2*d,a+3*d,a+4*d};
        }
        throw new AssertionError("no fixture corridor");
    }
    public static void main(String[] args)throws Exception{
        cursed=args.length>0&&"cursed".equals(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fire-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero caster=run.party.heroes()[1],partner=run.party.heroes()[0];
                    int[] p=line(run);for(int c:p)Level.set(c,Terrain.EMPTY);
                    caster.pos=p[0];partner.pos=p[3];caster.HT=caster.HP=100;partner.HT=partner.HP=100;
                    Rat rat=new Rat();rat.pos=p[2];rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                    run.floor.mobs.add(rat);Actor.add(rat);
                    Wand w=cursed?new WandOfCursedFlame():new WandOfFireblast();w.level(4);w.identify(false);w.curCharges=w.maxCharges;
                    check(w.collect(caster.belongings.backpack),"original fire wand fixture");
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"fire-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            for(int tries=0;a.f().getInt("dueSlot")!=1&&tries<12;tries++){
                long rev=a.f().getLong("revision");int id=player(a.f(),0).getInt("id");
                check(a.client.submit(Kind.WAIT,-1,0)>=0,"wait for mage");
                await(()->a.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
            }
            await(()->stable(a,b)&&b.f().getInt("dueSlot")==1,a,b);
            JsonValue w=wand(b.f()),enemy=CoopWandNetworkSmoke.enemy(b.f());
            check(w.getBoolean("zapAllowed")&&"GROUND".equals(w.getString("zapAim")),"cone selector");
            int handle=w.getInt("handle"),charge=w.getInt("wandCharges"),hp=enemy.getInt("hp"),cell=enemy.getInt("cell");
            int allyCell=player(b.f(),0).getInt("cell"),actor=player(b.f(),1).getInt("id");
            long invalid=b.client.submit(Kind.ZAP_WAND,handle,allyCell);
            await(()->b.rejected(invalid),a,b);
            check(wand(b.f()).getInt("wandCharges")==charge,"direct friendly target does not consume charge");
            long rev=b.f().getLong("revision"),seq=b.client.submit(Kind.ZAP_WAND,handle,cell);
            await(()->a.event(actor,"ZAP_WAND",rev)!=null&&b.event(actor,"ZAP_WAND",rev)!=null,a,b);
            JsonValue e0=a.event(actor,"ZAP_WAND",rev),e1=b.event(actor,"ZAP_WAND",rev);
            check(e0.getLong("actionId")==e1.getLong("actionId")&&e1.getLong("inputSequence")==seq&&e0.getLong("inputSequence")==-1,
                    "shared event with private sequence");
            for(JsonValue event:new JsonValue[]{e0,e1})check(event.get("castTrace").size>=2&&event.getInt("castColor")!=0
                    &&event.getInt("targetCell")==cell,"native visible cone receipt");
            int cost=cursed?1:Math.max(1,Math.min(3,(int)Math.ceil(.30*charge)));
            check(wand(b.f()).getInt("wandCharges")==charge-cost
                    &&CoopWandNetworkSmoke.enemy(a.f()).getInt("hp")==CoopWandNetworkSmoke.enemy(b.f()).getInt("hp")
                    &&CoopWandNetworkSmoke.enemy(a.f()).getInt("hp")<hp,"same damage and physical charge");
            check(player(a.f(),0).getInt("hp")==100&&player(b.f(),0).getInt("hp")==100
                    &&fire(a.f(),allyCell)&&fire(b.f(),allyCell),"ally protected at commit but sees dangerous native fire");
            for(JsonValue i:a.f().get("inventory"))check(i.getInt("handle")!=handle,"no partner wand handle");
            System.out.println("PASS two TCP clients: native "+(cursed?"cursed flame":"multi-charge flame cone")+", shared event and hazards, direct ally protection");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
