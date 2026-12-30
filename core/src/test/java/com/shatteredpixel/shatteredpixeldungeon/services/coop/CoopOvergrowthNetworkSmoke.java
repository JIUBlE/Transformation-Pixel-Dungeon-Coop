package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopOvergrowthSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Same real native enemy action executes after two authenticated sockets
 * connect. Each reads the exact settled shared world action frame. */
public final class CoopOvergrowthNetworkSmoke {
    static JsonValue world(Remote r,int actor){
        for(JsonValue frame:r.packets)if("frame".equals(frame.getString("type"))){
            JsonValue e=frame.get("event");
            if(e.getString("type").equals("WORLD")&&e.getInt("actorId")==actor)return frame;
        }
        return null;
    }
    static JsonValue action(Remote r,long id){
        for(JsonValue frame:r.packets)if("frame".equals(frame.getString("type"))&&frame.get("event").getLong("actionId")==id)return frame;
        return null;
    }
    static boolean buff(JsonValue e,String name){
        for(JsonValue b:e.get("buffs"))if(name.equals(b.asString()))return true;
        return false;
    }
    static boolean hazard(JsonValue f,int cell,int bit){
        JsonValue v=f.get("hazards");for(int i=0;i<v.size;i+=2)if(v.getInt(i)==cell)return (v.getInt(i+1)&bit)!=0;return false;
    }
    static boolean heap(JsonValue f,int cell){
        for(JsonValue row:f.get("heaps"))if(row.getInt("cell")==cell)return true;
        return false;
    }
    static boolean physicalArmor(JsonValue f){
        for(JsonValue row:f.get("inventory"))if(row.getInt("equippedSlot")==3)return row.getBoolean("curseKnown")&&row.getBoolean("cursed");
        return false;
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String kind=args[1];boolean mode=Boolean.parseBoolean(args[2]),aura=args.length>3&&args[3].equals("aura");
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);CountDownLatch ready=new CountDownLatch(1);
        AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Bundle> recorded=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("overgrowth-native-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,aura&&seat==1?HeroClass.CLERIC:HeroClass.WARRIOR,
                        aura&&seat==0?HeroClass.CLERIC:HeroClass.WARRIOR)){
                    Bundle proof=CoopOvergrowthSmoke.fixture(r,seat,kind,mode,false,aura);
                    CoopOvergrowthSmoke.stopAfterOneNetworkAttack(r,seat);
                    CoopOvergrowthSmoke.seed(r,seat,kind,proof,8);
                    recorded.set(proof);ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
        },"native-overgrowth-world-authority");
        authority.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"actual physical fixture authority");
            Bundle proof=recorded.get();int actor=proof.getInt("a"),c=proof.getInt("c");
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                await(()->world(own,actor)!=null||world(peer,actor)!=null,a,b);
                JsonValue witness=world(own,actor)!=null?world(own,actor):world(peer,actor);
                long id=witness.get("event").getLong("actionId");
                await(()->action(own,id)!=null&&action(peer,id)!=null,a,b);
                JsonValue hf=action(own,id),pf=action(peer,id);
                check(hf.get("event").getLong("inputSequence")==-1&&pf.get("event").getLong("inputSequence")==-1,
                        "same actual world action, not a spoofed input");
                check(physicalArmor(hf)&&player(hf,1-seat).getInt("hp")==100&&player(pf,1-seat).getInt("hp")==100,
                        "actual physical cursed armor remains and peer HP unchanged");
                String status="";
                switch(kind){
                    case "Sungrass":status="Health";break;
                    case "Sorrowmoss":status="Poison";break;
                    case "Swiftthistle":status="TimeBubble";break;
                    case "Blindweed":status="Blindness";break;
                    case "Stormvine":status="Vertigo";break;
                    case "Earthroot":status="Armor";break;
                    case "Starflower":status="Bless";break;
                    case "Mageroyal":
                        check(!buff(player(hf,seat),"Blindness")&&!buff(player(pf,seat),"Blindness")
                                &&buff(player(hf,1-seat),"Blindness")&&buff(player(pf,1-seat),"Blindness"),"both frames actual owner cure only");break;
                    case "Firebloom":
                        check(hazard(hf,c,2)&&hazard(pf,c,2),"real shared environmental flame");break;
                    case "Icecap":
                        check(buff(player(hf,1-seat),"Frost")&&buff(player(pf,1-seat),"Frost")
                                &&!heap(hf,c+1+hf.getInt("width"))&&!heap(pf,c+1+pf.getInt("width")),"actual environmental cold and shattered ground potion");break;
                    case "Fadeleaf":
                        check(player(hf,seat).getInt("cell")!=c&&player(hf,seat).getInt("cell")==player(pf,seat).getInt("cell")
                                &&player(pf,1-seat).getInt("cell")==proof.getInt("p"),"same real wearer teleport on both frames");break;
                    default:throw new AssertionError(kind);
                }
                if(!status.isEmpty())check(buff(player(hf,seat),status)&&buff(player(pf,seat),status)
                        &&!buff(player(hf,1-seat),status)&&!buff(player(pf,1-seat),status),"actual original status on only the wearer: "+status);
                if(kind.equals("Blindweed"))check(buff(player(hf,seat),"Cripple")&&buff(player(pf,seat),"Cripple"),"original paired blindweed effects");
            }
        }finally{server.close();authority.join(15000);check(!authority.isAlive()&&failure.get()==null,"authority closed "+failure.get());}
        System.out.println("PASS native two-socket Overgrowth "+kind+" seat="+seat+" mode="+mode+" aura="+aura);
    }
}
