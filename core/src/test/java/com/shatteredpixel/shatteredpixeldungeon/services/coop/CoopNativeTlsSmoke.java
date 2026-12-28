package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import java.io.InputStream;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyStore;
import java.security.MessageDigest;

/** Generates a throwaway certificate and repeats all real native network assertions over TLS. */
public final class CoopNativeTlsSmoke {
    static final String TEST_PASSWORD="throwaway-fixture-only";
    public static void main(String[] args)throws Exception{
        boolean rejected=false;
        try(CoopNativeServer ignored=new CoopNativeServer(0,CoopNativeServer.newToken(),CoopNativeServer.newToken(),
                InetAddress.getByName("0.0.0.0"),null)){
            throw new AssertionError("external plaintext was allowed");
        }catch(IllegalArgumentException expected){rejected=true;}
        if(!rejected)throw new AssertionError("external plaintext guard");
        Path dir=Files.createTempDirectory("tpd-native-tls-");
        Path key=dir.resolve("fixture.p12");
        try{
            String name=System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("win")?"keytool.exe":"keytool";
            Path exe=Paths.get(System.getProperty("java.home"),"bin",name);
            Process keytool=new ProcessBuilder(exe.toString(),"-genkeypair","-alias","room",
                    "-keyalg","RSA","-keysize","2048","-sigalg","SHA256withRSA","-validity","2",
                    "-dname","CN=TPD local fixture","-storetype","PKCS12","-keystore",key.toString(),
                    "-storepass",TEST_PASSWORD,"-keypass",TEST_PASSWORD,"-noprompt").inheritIO().start();
            if(!keytool.waitFor(30,java.util.concurrent.TimeUnit.SECONDS)){
                keytool.destroyForcibly();throw new AssertionError("keytool timeout");
            }
            if(keytool.exitValue()!=0)throw new AssertionError("keytool failed");
            KeyStore store=KeyStore.getInstance("PKCS12");
            try(InputStream in=Files.newInputStream(key)){store.load(in,TEST_PASSWORD.toCharArray());}
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(store.getCertificate("room").getEncoded());
            StringBuilder pin=new StringBuilder();
            for(byte b:digest)pin.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            CoopNativeNetworkSmoke.main(new String[]{key.toString(),pin.toString()});
            System.out.println("PASS native TLS: external plaintext disabled; wrong pin, plaintext client and wrong token rejected before projection");
        }finally{Files.deleteIfExists(key);Files.deleteIfExists(dir);}
    }
}
