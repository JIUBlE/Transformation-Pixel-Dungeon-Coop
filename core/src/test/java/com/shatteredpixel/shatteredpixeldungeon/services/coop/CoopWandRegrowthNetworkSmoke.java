package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real original-engine authority and two real TCP clients, with a local wall/target fixture. */
public final class CoopWandRegrowthNetworkSmoke {
    private static JsonValue wand(JsonValue f){
        for(JsonValue i:f.get("inventory"))if("WandOfRegrowth".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private regrowth wand");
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
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-regrowth-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero caster=run.party.heroes()[1],partner=run.party.heroes()[0];
                    int c=CoopWandAreaSmoke.blastCenter(run),w=run.floor.width();
                    caster.pos=c-2;partner.pos=c-w;caster.HT=caster.HP=100;partner.HT=partner.HP=100;
                    for(int cell:new int[]{c+1}){
                        Rat rat=new Rat();rat.pos=cell;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                        run.floor.mobs.add(rat);Actor.add(rat);
                    }
                    WandOfRegrowth wand=new WandOfRegrowth();wand.level(7);wand.identify(false);wand.curCharges=wand.maxCharges;
                    check(wand.collect(caster.belongings.backpack),"native regrowth wand");
                    run.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),c-w-1);
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"regrowth-authority");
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
            int id0=at(b.f(),center+1).getInt("id");
            int actor=player(b.f(),1).getInt("id"),ally=player(b.f(),0).getInt("cell");
            int charge=wand(b.f()).getInt("wandCharges"),handle=wand(b.f()).getInt("handle");
            long rejected=b.client.submit(Kind.ZAP_WAND,handle,ally);
            await(()->b.rejected(rejected),a,b);
            check(wand(b.f()).getInt("wandCharges")==charge,"ally target rejection costs no charge");
            long rev=b.f().getLong("revision"),seq=b.client.submit(Kind.ZAP_WAND,handle,center);
            await(()->a.event(actor,"ZAP_WAND",rev)!=null&&b.event(actor,"ZAP_WAND",rev)!=null,a,b);
            JsonValue e0=a.event(actor,"ZAP_WAND",rev),e1=b.event(actor,"ZAP_WAND",rev);
            check(e0.getLong("actionId")==e1.getLong("actionId")&&e0.getLong("inputSequence")==-1&&e1.getLong("inputSequence")==seq,"same action/private input id");
            int lotusId=-1;
            for(Remote r:new Remote[]{a,b}){
                JsonValue f=r.f(),event=r==a?e0:e1;
                check(player(f,0).getInt("cell")==ally&&player(f,0).getInt("hp")==100,"ally stays safe");
                String vis=f.getString("renderFov");JsonValue plants=f.get("plants");
                boolean initialPlant=false;
                for(int i=0;i<plants.size;i+=2){
                    check(vis.charAt(plants.getInt(i))=='1',"plant must be visible");
                    if(plants.getInt(i)==center-w-1)initialPlant=true;
                }
                // The plant outside the cone is adjacent to player 0, so must be visible there.
                if(r==a)check(initialPlant,"native existing plant delivered to observing ally");
                for(JsonValue entity:f.get("entities"))if("LotusSprite".equals(entity.getString("spriteType",""))){
                    check(entity.getInt("summonOwnerSlot")==1&&entity.getInt("cell")==center,"actual lotus owner and cell");
                    lotusId=entity.getInt("id");
                }
                if(r==b)check(event.get("castTrace").size>=2,"owner sees original cone");
            }
            check(lotusId>0&&wand(b.f()).getInt("wandCharges")==charge-3,"one lotus and three physical charges");
            final int expectedLotus=lotusId;
            for(JsonValue item:a.f().get("inventory"))check(item.getInt("handle")!=handle,"private wand handle");
            // New authenticated socket receives state, not a replay of the animation.
            await(()->stable(a,b),a,b);
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(rejoin.f().get("event").get("displacements").size==0,"snapshot cannot replay displacement");
                check(byId(rejoin.f(),expectedLotus).getInt("cell")==center&&byId(rejoin.f(),expectedLotus).getInt("summonOwnerSlot")==1,"rejoin preserves owned lotus");
            }
            System.out.println("PASS dual TCP native regrowth: original cone and lotus, private charge, visible plants, reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
