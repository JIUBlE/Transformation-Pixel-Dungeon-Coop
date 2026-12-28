package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.concurrent.TimeUnit;

/** Standalone socket smoke test, no rendering or test runner required. */
public final class CoopWireSmoke {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void send(CoopWireClient client, String json) {
        require(client.send(json), "send");
    }

    private static JsonValue receive(CoopWireClient client, String type) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < end) {
            String s = client.poll();
            if (s == null) { Thread.sleep(10); continue; }
            JsonValue v = new JsonReader().parse(s);
            if ("transport_error".equals(v.getString("type"))) throw new AssertionError("transport lost");
            if (type.equals(v.getString("type"))) return v;
            if ("error".equals(v.getString("type"))) throw new AssertionError(v.toString());
        }
        throw new AssertionError("timeout waiting for " + type);
    }

    private static JsonValue equalState(CoopWireClient a, CoopWireClient b) throws InterruptedException {
        JsonValue x=receive(a,"state"), y=receive(b,"state");
        require(x.toString().equals(y.toString()), "state divergence");
        return x;
    }

    public static void main(String[] args) throws Exception {
        String host=args.length>1?args[1]:"127.0.0.1";
        int port=Integer.parseInt(args[0]);
        String pin=args.length>2?args[2]:"";
        try (CoopWireClient a=new CoopWireClient(host,port,pin);
             CoopWireClient b=new CoopWireClient(host,port,pin)) {
            send(a,"{\"type\":\"create\",\"protocol\":1,\"name\":\"甲\"}");
            JsonValue aw=receive(a,"welcome");
            receive(a,"state");
            send(b,"{\"type\":\"join\",\"protocol\":1,\"name\":\"乙\",\"code\":"+CoopWireClient.quote(aw.getString("code"))+"}");
            JsonValue bw=receive(b,"welcome");
            equalState(a,b);
            send(a,"{\"type\":\"ready\",\"ready\":true}");
            equalState(a,b);
            send(b,"{\"type\":\"class\",\"hero\":\"mage\"}");
            equalState(a,b);
            send(b,"{\"type\":\"ready\",\"ready\":true}");
            JsonValue state=equalState(a,b);
            require("playing".equals(state.getString("phase")),"start");
            send(a,"{\"type\":\"act\",\"revision\":"+state.getLong("revision")+",\"action\":\"cell\",\"x\":2,\"y\":1}");
            state=equalState(a,b);
            require(state.get("players").get(0).getInt("x")==2 && state.getInt("turn")==1,"independent move");
            send(b,"{\"type\":\"act\",\"revision\":"+state.getLong("revision")+",\"action\":\"wait\"}");
            state=equalState(a,b);
            require(state.getInt("round")==1 && state.getInt("turn")==0,"virtual turn");
            b.close();
            state=receive(a,"state");
            require(state.getBoolean("paused"),"disconnect pause");
            try (CoopWireClient resumed=new CoopWireClient(host,port,pin)) {
                send(resumed,"{\"type\":\"resume\",\"protocol\":1,\"code\":"+CoopWireClient.quote(aw.getString("code"))
                        +",\"token\":"+CoopWireClient.quote(bw.getString("token"))+"}");
                require(receive(resumed,"welcome").getInt("slot")==1,"resume identity");
                state=equalState(a,resumed);
                require(!state.getBoolean("paused"),"resume state");
            }
        }
        System.out.println("PASS: two actual Java transport clients, shared state, turns, reconnect");
    }
}
