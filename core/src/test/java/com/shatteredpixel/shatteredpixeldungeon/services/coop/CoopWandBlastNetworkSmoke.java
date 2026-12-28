package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real original-engine authority and two real TCP clients, with a local wall/target fixture. */
public final class CoopWandBlastNetworkSmoke {
    private static JsonValue wand(JsonValue f){
        for(JsonValue i:f.get("inventory"))if("WandOfBlastWave".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private blast wand");
    }
    private static JsonValue at(JsonValue f,int cell){
        for(JsonValue e:f.get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile"))return e;
        throw new AssertionError("missing enemy in cell "+cell);
    }
    private static JsonValue byId(JsonValue f,int id){
        for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
        throw new AssertionError("missing enemy id "+id);
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-blast-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero caster=run.party.heroes()[1],partner=run.party.heroes()[0];
                    int c=CoopWandAreaSmoke.blastCenter(run),w=run.floor.width();
                    caster.pos=c-2;partner.pos=c-w;caster.HT=caster.HP=100;partner.HT=partner.HP=100;
                    for(int cell:new int[]{c,c+w}){
                        Rat rat=new Rat();rat.pos=cell;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                        run.floor.mobs.add(rat);Actor.add(rat);
                    }
                    WandOfBlastWave wand=new WandOfBlastWave();wand.level(4);wand.identify(false);wand.curCharges=wand.maxCharges;
                    check(wand.collect(caster.belongings.backpack),"native blast wand");
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"blast-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            for(int tries=0;a.f().getInt("dueSlot")!=1&&tries<12;tries++){
                int id=player(a.f(),0).getInt("id");long rev=a.f().getLong("revision");
                a.client.submit(Kind.WAIT,-1,0);
                await(()->a.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
            }
            await(()->stable(a,b)&&b.f().getInt("dueSlot")==1,a,b);
            int center=player(b.f(),1).getInt("cell")+2,w=b.f().getInt("width");
            int id0=at(b.f(),center).getInt("id"),id1=at(b.f(),center+w).getInt("id");
            int actor=player(b.f(),1).getInt("id"),ally=player(b.f(),0).getInt("cell");
            int charge=wand(b.f()).getInt("wandCharges"),handle=wand(b.f()).getInt("handle");
            long rejected=b.client.submit(Kind.ZAP_WAND,handle,ally);
            await(()->b.rejected(rejected),a,b);
            check(wand(b.f()).getInt("wandCharges")==charge,"ally target rejection costs no charge");
            long rev=b.f().getLong("revision"),seq=b.client.submit(Kind.ZAP_WAND,handle,center);
            await(()->a.event(actor,"ZAP_WAND",rev)!=null&&b.event(actor,"ZAP_WAND",rev)!=null,a,b);
            JsonValue e0=a.event(actor,"ZAP_WAND",rev),e1=b.event(actor,"ZAP_WAND",rev);
            check(e0.getLong("actionId")==e1.getLong("actionId")&&e0.getLong("inputSequence")==-1&&e1.getLong("inputSequence")==seq,"same action/private input id");
            for(Remote r:new Remote[]{a,b}){
                JsonValue f=r.f(),event=r==a?e0:e1;
                check(byId(f,id0).getInt("cell")==center+3&&byId(f,id1).getInt("cell")==center+2*w,"two actual pushed coordinates");
                check(byId(f,id0).getInt("hp")<500&&byId(f,id1).getInt("hp")<500
                        &&player(f,0).getInt("cell")==ally&&player(f,0).getInt("hp")==100,"actual impacts and ally protection");
                JsonValue moves=event.get("displacements");
                check(moves.size==6,"both visible motion receipts");
                String vis=f.getString("renderFov");
                for(int i=0;i<moves.size;i+=3)
                    check(vis.charAt(moves.getInt(i+1))=='1'&&vis.charAt(moves.getInt(i+2))=='1',"visible-only motion");
                check(event.get("castTrace").size>=2,"native projectile trace");
            }
            check(wand(b.f()).getInt("wandCharges")==charge-1,"one physical charge");
            for(JsonValue item:a.f().get("inventory"))check(item.getInt("handle")!=handle,"private wand handle");
            // New authenticated socket receives state, not a replay of the animation.
            await(()->stable(a,b),a,b);
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(rejoin.f().get("event").get("displacements").size==0,"snapshot cannot replay knockback");
                check(byId(rejoin.f(),id0).getInt("cell")==center+3&&byId(rejoin.f(),id1).getInt("cell")==center+2*w,"rejoin keeps placed targets");
            }
            System.out.println("PASS dual TCP native blastwave: two actual knockbacks, collision damage, shared event and reconnect without replay");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
