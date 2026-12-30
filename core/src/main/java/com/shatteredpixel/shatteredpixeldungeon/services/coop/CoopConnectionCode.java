package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import java.net.InetAddress;
import java.net.UnknownHostException;

/** Versioned, single-seat invitation. Never log, persist or display the full code. */
public final class CoopConnectionCode {
    public final String host, pin, token;
    public final int port, slot;

    private CoopConnectionCode(String host, int port, int slot, String pin, String token) {
        this.host=host; this.port=port; this.slot=slot; this.pin=pin; this.token=token;
    }

    public static CoopConnectionCode parse(String text) {
        if (text==null || text.length()>512) throw invalid();
        for (int i=0;i<text.length();i++) {
            char c=text.charAt(i);
            if (!(c>=32 && c<=126) && c!='\r' && c!='\n' && c!='\t') throw invalid();
        }
        String[] fields=text.trim().split("\\|",-1);
        if(fields.length!=7 || !"TPD1".equals(fields[0])) throw invalid();
        if(!Integer.toString(CoopNativeProtocol.VERSION).equals(fields[1])) throw invalid();
        if(!validHost(fields[2]) || !fields[3].matches("[1-9][0-9]{0,4}") || !fields[4].matches("[01]"))
            throw invalid();
        int port=Integer.parseInt(fields[3]), slot=Integer.parseInt(fields[4]);
        String host=fields[2], pin=fields[5], token=fields[6];
        if(port>65535 || !(isLoopback(host)&&pin.isEmpty())&&!pin.matches("[0-9a-f]{64}")
                || !token.matches("[0-9a-f]{64}")) throw invalid();
        return new CoopConnectionCode(host,port,slot,pin,token);
    }

    public static boolean isLoopback(String host) { return "127.0.0.1".equals(host)||"::1".equals(host); }

    // Validate only syntax; do not resolve a DNS name during clipboard parsing.
    public static boolean validHost(String host) {
        if(host==null||host.isEmpty()||host.length()>253) return false;
        if(host.indexOf(':')>=0) {
            if(!host.matches("[0-9A-Fa-f:.]+")) return false;
            if(host.indexOf('.')>=0) {
                String tail=host.substring(host.lastIndexOf(':')+1);
                if(!tail.matches("[0-9.]+")||!validHost(tail)) return false;
            }
            try { InetAddress.getByName(host); return true; }
            catch(UnknownHostException e) { return false; }
        }
        String[] labels=host.split("\\.",-1);
        if(host.matches("[0-9.]+")) {
            if(labels.length!=4) return false;
            for(String label:labels)
                if(!label.matches("0|[1-9][0-9]{0,2}") || Integer.parseInt(label)>255) return false;
            return true;
        }
        for(String label:labels)
            if(!label.matches("[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?")) return false;
        return true;
    }

    public String endpoint() { return (host.indexOf(':')>=0?"["+host+"]":host)+":"+port; }

    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Invalid invitation or version"); }
    @Override public String toString() { return "CoopConnectionCode[redacted]"; }
}
