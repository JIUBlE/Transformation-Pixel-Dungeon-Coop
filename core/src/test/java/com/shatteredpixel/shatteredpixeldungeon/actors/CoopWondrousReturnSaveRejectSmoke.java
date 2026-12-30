package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

/** The legitimate physical room archive stays unchanged as a malformed
 * in-memory offer is rejected; legacy no-offer rooms remain compatible. */
public final class CoopWondrousReturnSaveRejectSmoke {
    static void check(boolean yes,String reason){if(!yes)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);int target=seat+1;String mode=args[1],path=args[2];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-return-save-"),"0.3.2fix1",1006);
        if(mode.equals("write")){
            try(CoopWondrousReturnSmoke.Fixture f=CoopWondrousReturnSmoke.fixture(seat,target)){
                try(CoopRoomStore before=new CoopRoomStore(Paths.get(path+"-legacy"))){before.write(f.run.checkpoint());}
                CoopWondrousReturnSmoke.cast(f);
                try(CoopRoomStore after=new CoopRoomStore(Paths.get(path))){after.write(f.run.checkpoint());}
            }
        }else if(mode.equals("legacy")){
            try(CoopRoomStore before=new CoopRoomStore(Paths.get(path+"-legacy"))){
                Bundle raw=before.read();Bundle legacyParty=raw.getBundle("party");legacyParty.remove("wondrous_return");
                legacyParty.remove("wondrous_weapon_fizzle_0");legacyParty.remove("wondrous_weapon_fizzle_1");
                try(CoopGeneratedRun restored=CoopGeneratedRun.restore(raw)){
                    check(Dungeon.depth==3&&restored.party.wondrousReturnToken()==0
                            &&restored.party.wondrousReturnResolution()==CoopWondrousReturn.Resolution.NONE
                            &&restored.party.wondrousWeaponFizzleSerial(0)==0&&restored.party.wondrousWeaponFizzleSerial(1)==0,
                            "legitimate ordinary legacy room survives no offer or fizzle history");
                }
            }
        }else{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle malformed=store.read(),state=malformed.getBundle("party").getBundle("wondrous_return"),offer=state.getBundle("offer");
                check(offer.contains("cast_action")&&offer.getInt("target_depth")==target,"real paid native offer archive");
                byte[] original=Files.readAllBytes(Paths.get(path).resolve("coop-room-v1.dat"));
                switch(mode){
                    case "token":offer.put("token",0);break;
                    case "owner":offer.put("owner_id",Integer.MAX_VALUE-1);break;
                    case "target":offer.put("target_depth",3);break;
                    case "generation":offer.put("generation",offer.getLong("generation")+1);break;
                    case "branch":offer.put("source_branch",3);break;
                    case "expiry":offer.put("expires",offer.getFloat("expires")+100f);break;
                    case "unpaid":offer.remove("cast_action");break;
                    case "journal":offer.put("cast_action",Long.MAX_VALUE-5);break;
                    case "partial":state.remove("next");break;
                    case "fizzle-negative":malformed.getBundle("party").put("wondrous_weapon_fizzle_"+seat,-1L);break;
                    case "fizzle-max":malformed.getBundle("party").put("wondrous_weapon_fizzle_"+seat,Long.MAX_VALUE);break;
                    case "fizzle-partial":malformed.getBundle("party").remove("wondrous_weapon_fizzle_"+seat);break;
                    default:throw new AssertionError("unknown rejection case");
                }
                boolean rejected=false;
                String expectedDomain=mode.startsWith("fizzle-")?"wondrous cancellation":"curse return";
                try(CoopGeneratedRun unexpected=CoopGeneratedRun.restore(malformed)){throw new AssertionError("malformed offer admitted");}
                catch(java.io.IOException expected){
                    Throwable cause=expected.getCause();
                    rejected=cause instanceof IllegalArgumentException&&cause.getMessage()!=null
                            &&cause.getMessage().toLowerCase(java.util.Locale.ROOT).contains(expectedDomain);
                }catch(IllegalArgumentException expected){
                    rejected=expected.getMessage()!=null&&expected.getMessage().toLowerCase(java.util.Locale.ROOT).contains(expectedDomain);
                }
                check(rejected&&Arrays.equals(original,Files.readAllBytes(Paths.get(path).resolve("coop-room-v1.dat"))),"in-memory malicious offer refused without mutating durable room");
            }
        }
        System.out.println("PASS exact native curse room save "+seat+" "+mode);
    }
}
