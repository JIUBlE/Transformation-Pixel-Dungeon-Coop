package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Actual production CLI process: diagnostic room rejection precedes bind;
 * ordinary format1 checkpoints without the private capability still resume. */
public final class CoopLostPackCliGateSmoke {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static String log(Path output)throws Exception{
        return new String(Files.readAllBytes(output),StandardCharsets.UTF_8);
    }

    public static void main(String[] args)throws Exception{
        boolean rejected="diagnostic".equals(args[0]);
        check(rejected||"legacy".equals(args[0]),"diagnostic or legacy");
        Path room=args.length>1?Paths.get(args[1]):Files.createTempDirectory("tpd-lostpack-cli-room-");
        Path file=room.resolve("coop-room-v1.dat"),output=Files.createTempFile("tpd-lostpack-cli-",".log");
        if(rejected){
            check(!Files.exists(file),"fresh isolated diagnostic room");
            CoopHuntressSmoke.UnblessedSmoke.main(new String[]{"0","write-confirmed",room.toString()});
        }else if(!Files.exists(file)){
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-lostpack-cli-fixture-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopRoomStore store=new CoopRoomStore(room)){
                store.write(r.checkpoint());
            }
        }
        byte[] original=Files.readAllBytes(file);
        String a=CoopNativeServer.newToken(),b=CoopNativeServer.newToken();
        boolean windows=System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("win");
        String exe=Paths.get(System.getProperty("java.home"),"bin",windows?"java.exe":"java").toString();
        ProcessBuilder child=new ProcessBuilder(exe,"-Dfile.encoding=UTF-8","-cp",System.getProperty("java.class.path"),
                CoopNativeServer.class.getName(),"core/src/main/assets",room.toString(),"0","123456789",
                rejected?"HUNTRESS":"WARRIOR",rejected?"HUNTRESS":"MAGE");
        child.redirectErrorStream(true).redirectOutput(output.toFile());
        Map<String,String> env=child.environment();
        env.remove("TPD_NATIVE_BIND");env.remove("TPD_NATIVE_TLS_KEYSTORE");env.remove("TPD_NATIVE_TLS_PASSWORD");
        env.put("TPD_NATIVE_SLOT0_TOKEN",a);env.put("TPD_NATIVE_SLOT1_TOKEN",b);
        Process authority=child.start();
        try{
            if(rejected){
                check(authority.waitFor(30,TimeUnit.SECONDS),"diagnostic CLI exits without listening");
                String text=log(output);
                check(authority.exitValue()!=0&&text.contains("Diagnostic unblessed room is not admitted by production CLI")
                        &&!text.contains("native authority listening"),"explicit production diagnostic refusal: "+text);
                check(Arrays.equals(original,Files.readAllBytes(file)),"rejected checkpoint bytes unchanged");
            }else{
                long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);
                int port=-1;
                while(port<0&&System.nanoTime()<deadline&&authority.isAlive()){
                    for(String line:Files.readAllLines(output,StandardCharsets.UTF_8)){
                        String prefix="Resumed native authority listening on 127.0.0.1:";
                        if(line.startsWith(prefix)){
                            String suffix=line.substring(prefix.length());port=Integer.parseInt(suffix.substring(0,suffix.indexOf(' ')));
                        }
                    }
                    if(port<0)Thread.sleep(20);
                }
                check(port>0&&authority.isAlive(),"ordinary room exact CLI resume: "+log(output));
                try(CoopNativeNetworkSmoke.Remote r0=new CoopNativeNetworkSmoke.Remote(port,0,a);
                    CoopNativeNetworkSmoke.Remote r1=new CoopNativeNetworkSmoke.Remote(port,1,b)){
                    CoopNativeNetworkSmoke.await(()->CoopNativeNetworkSmoke.stable(r0,r1)&&r0.client.ready()&&r1.client.ready(),r0,r1);
                    check(r0.f().getInt("protocol")==CoopNativeProtocol.VERSION&&r1.f().getInt("protocol")==CoopNativeProtocol.VERSION
                            &&r0.f().getInt("depth")==1&&r1.f().getInt("depth")==1
                            &&r0.f().getInt("branch")==0&&r1.f().getInt("branch")==0,
                            "two actual authenticated current protocol clients observe legacy mainline room");
                }
            }
        }finally{
            if(authority.isAlive()){
                authority.destroy();
                if(!authority.waitFor(10,TimeUnit.SECONDS)){authority.destroyForcibly();authority.waitFor(10,TimeUnit.SECONDS);}
            }
            check(!authority.isAlive(),"local CLI child stopped");
        }
        System.out.println("PASS native LostPack production CLI gate "+args[0]);
    }
}
