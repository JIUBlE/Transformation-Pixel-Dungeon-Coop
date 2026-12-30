package com.shatteredpixel.shatteredpixeldungeon.services.coop;


/** A trusted, seat-specific, TLS-only text invitation. Parsing is local and
 * never opens a socket, echoes an invitation, or persists its secret. */
public final class CoopConnectionInvite {
    private static final String PREFIX="TPDCOOP1";
    private final String host,pin,credential;
    private final int port,slot;
    private CoopConnectionInvite(String host,int port,int slot,String pin,String credential){
        this.host=host;this.port=port;this.slot=slot;this.pin=pin;this.credential=credential;
    }

    public static CoopConnectionInvite parse(String raw){
        if(raw==null||raw.length()>512)throw invalid();
        for(int i=0;i<raw.length();i++){
            char c=raw.charAt(i);
            if(c<32&&c!='\t'&&c!='\r'&&c!='\n'||c>126)throw invalid();
        }
        String code=raw.trim();
        String[] fields=code.split("\\|",-1);
        if(fields.length!=7||!PREFIX.equals(fields[0])
                ||!Integer.toString(CoopNativeProtocol.VERSION).equals(fields[1])
                ||!hostAllowed(fields[2])||!fields[3].matches("[1-9][0-9]{0,4}")
                ||!fields[4].matches("[01]")||!fields[5].matches("[0-9a-f]{64}")
                ||!fields[6].matches("[0-9a-f]{64}"))throw invalid();
        int port=Integer.parseInt(fields[3]);
        if(port>65535)throw invalid();
        return new CoopConnectionInvite(fields[2],port,Integer.parseInt(fields[4]),fields[5],fields[6]);
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Invalid or incompatible invitation");}
    public String host(){return host;}
    public int port(){return port;}
    public int slot(){return slot;}
    public String fingerprint(){return pin;}
    public String endpoint(){return (host.indexOf(':')>=0?"["+host+"]":host)+":"+port;}
    /** Used once on explicit confirmation, with no clipboard or persistent side effects. */
    public void connect(Connector connector){if(connector==null)throw invalid();connector.connect(host,port,pin,slot,credential);}
    public CoopNativeClient open(){return new CoopNativeClient(host,port,pin,slot,credential);}
    public interface Connector { void connect(String host,int port,String pin,int slot,String credential); }
    @Override public String toString(){return "CoopConnectionInvite[redacted]";}

    /** No DNS lookup during parsing. IPv6 is numeric, without scoped zone identifiers. */
    static boolean hostAllowed(String value){
        if(value==null||value.isEmpty()||value.length()>253)return false;
        if(value.indexOf(':')>=0){
            if(!value.matches("[0-9A-Fa-f:.]+"))return false;
            // Only numeric IPv6 can reach this parser; getByName does not perform DNS for colon literals.
            try {
                if(value.indexOf('.')>=0){
                    int last=value.lastIndexOf(':');
                    if(last<0||!ipv4(value.substring(last+1)))return false;
                }
                java.net.InetAddress.getByName(value);
                return true;
            } catch(java.net.UnknownHostException e){return false;}
        }
        if(value.matches("[0-9.]+"))return ipv4(value);
        String[] labels=value.split("\\.",-1);
        for(String label:labels)
            if(!label.matches("[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"))return false;
        return true;
    }
    private static boolean ipv4(String value){
        String[] parts=value.split("\\.",-1);
        if(parts.length!=4)return false;
        for(String part:parts)
            if(!part.matches("0|[1-9][0-9]{0,2}")||Integer.parseInt(part)>255)return false;
        return true;
    }
}
