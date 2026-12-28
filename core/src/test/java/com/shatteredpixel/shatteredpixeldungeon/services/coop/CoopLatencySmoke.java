package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Actual loopback TCP, including mismatch, delayed echo and stale display. */
public final class CoopLatencySmoke {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))) {
            Thread peer = new Thread(() -> {
                try (Socket s = server.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                    PrintWriter out = new PrintWriter(s.getOutputStream(), true);
                    JsonValue req = new JsonReader().parse(in.readLine());
                    long n = req.getLong("nonce");
                    out.println("{\"type\":\"pong\",\"nonce\":" + (n+1) + "}");
                    Thread.sleep(250);
                    out.println("{\"type\":\"pong\",\"nonce\":" + n + "}");
                    while (in.readLine()!=null) {} // withhold future echoes
                } catch (Exception e) { throw new RuntimeException(e); }
            });
            peer.setDaemon(true); peer.start();
            try (CoopWireClient client = new CoopWireClient("127.0.0.1", server.getLocalPort())) {
                Thread.sleep(120);
                if (client.rttMillis()!=-1) throw new AssertionError("wrong nonce accepted");
                long end = System.nanoTime()+2_000_000_000L;
                while (client.rttMillis()<0 && System.nanoTime()<end) Thread.sleep(20);
                long ms = client.rttMillis();
                if (ms<200 || ms>1500) throw new AssertionError("RTT="+ms);
                if (client.poll()!=null) throw new AssertionError("pong leaked into game state");
                Thread.sleep(6200);
                if (client.rttMillis()!=-1) throw new AssertionError("stale RTT");
                System.out.println("PASS measured loopback RTT: "+ms+"ms; stale and mismatched pong ignored");
            }
        }
    }
}
