/*
 * Transformation Pixel Dungeon cooperative prototype.
 * Licensed under GPL-3.0, as part of the original project.
 */
package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.ArrayBlockingQueue;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** Bounded UTF-8 frame transport. All socket work stays off the game/render thread. */
public final class CoopWireClient implements AutoCloseable {
    public static final int PROTOCOL = 1;
    public static final int MAX_FRAME = 8192;
    public static final int MAX_NATIVE_FRAME = 1024 * 1024;
    // Preserve the small request bound and independently cap buffered native responses.
    static final int MAX_QUEUED_NATIVE_BYTES = 16 * MAX_NATIVE_FRAME;
    static final class ByteBudget {
        private final long limit;
        private final AtomicLong used = new AtomicLong();
        ByteBudget(long limit){if(limit<=0)throw new IllegalArgumentException("byte budget");this.limit=limit;}
        boolean reserve(int bytes){
            if(bytes<=0||bytes>limit)return false;
            for(;;){long previous=used.get();if(previous>limit-bytes)return false;
                if(used.compareAndSet(previous,previous+bytes))return true;}
        }
        void release(int bytes){used.addAndGet(-bytes);}
    }
    private static final class Incoming {
        final String message;final int bytes;
        Incoming(String message,int bytes){this.message=message;this.bytes=bytes;}
    }
    private final int maxReceiveFrame;
    private final ByteBudget incomingBudget;
    private final ArrayBlockingQueue<Incoming> incoming = new ArrayBlockingQueue<>(128);
    private final ArrayBlockingQueue<String> outgoing = new ArrayBlockingQueue<>(32);
    private final String host;
    private final int port;
    private final boolean tls;
    private final String certificatePin;
    private volatile Socket socket;
    private volatile boolean closed;
    private volatile String failure;
    private final Thread worker;
    private volatile long rttNanos = -1, rttReceivedAt;
    /** -1 means no fresh sample, including connection loss. */
    public long rttMillis() {
        long sample = rttNanos;
        return closed || sample < 0 || System.nanoTime() - rttReceivedAt > 6_000_000_000L
                ? -1 : Math.round(sample / 1_000_000d);
    }

    public CoopWireClient(String host, int port) {
        this(host, port, "");
    }

    public CoopWireClient(String host, int port, String fingerprint) {
        this(host, port, fingerprint, MAX_FRAME);
    }

    public CoopWireClient(String host, int port, String fingerprint, int maxReceiveFrame) {
        if (maxReceiveFrame < MAX_FRAME || maxReceiveFrame > MAX_NATIVE_FRAME)
            throw new IllegalArgumentException("Frame limit");
        this.maxReceiveFrame = maxReceiveFrame;
        incomingBudget=new ByteBudget(Math.min(MAX_QUEUED_NATIVE_BYTES,128L*maxReceiveFrame));
        if (host == null || host.trim().isEmpty() || port < 1 || port > 65535)
            throw new IllegalArgumentException("Invalid endpoint");
        this.host = host.trim();
        this.port = port;
        certificatePin = fingerprint == null ? "" : fingerprint.replace(":", "").replace(" ", "").trim().toLowerCase(java.util.Locale.ROOT);
        if (!certificatePin.isEmpty() && !certificatePin.matches("[0-9a-f]{64}"))
            throw new IllegalArgumentException("Invalid certificate fingerprint");
        // Plaintext is restricted to literal local addresses. Public links always use TLS.
        tls = !certificatePin.isEmpty() || !("127.0.0.1".equals(this.host) || "::1".equals(this.host));
        worker = new Thread(this::run, "tpd-coop-transport");
        worker.setDaemon(true);
        worker.start();
    }

    public boolean send(String json) {
        if (closed || failure != null || json == null || json.indexOf('\n') >= 0 ||
                json.getBytes(StandardCharsets.UTF_8).length + 1 > MAX_FRAME) return false;
        return outgoing.offer(json);
    }

    public String poll() {
        Incoming queued = incoming.poll();
        if (queued != null) {incomingBudget.release(queued.bytes);return queued.message;}
        if (failure != null) {
            String value = "{\"type\":\"transport_error\",\"code\":" + quote(failure) + "}";
            failure = null;
            return value;
        }
        return null;
    }

    public static String quote(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 32) out.append(String.format("\\u%04x", (int)c));
                    else out.append(c);
            }
        }
        return out.append('"').toString();
    }

    private void run() {
        try {
            Socket raw = new Socket();
            socket = raw;
            if (closed) { raw.close(); return; }
            raw.connect(new InetSocketAddress(host, port), 5000);
            if (tls) {
                raw.setSoTimeout(5000);
                SSLSocket secure = (SSLSocket) tlsFactory().createSocket(raw, host, port, true);
                socket = secure;
                if (closed) { secure.close(); return; }
                java.util.ArrayList<String> protocols=new java.util.ArrayList<>();
                for(String protocol:secure.getSupportedProtocols())
                    if("TLSv1.2".equals(protocol)||"TLSv1.3".equals(protocol))protocols.add(protocol);
                if(protocols.isEmpty())throw new IOException("TLS 1.2 or newer required");
                secure.setEnabledProtocols(protocols.toArray(new String[0]));
                SSLParameters parameters = secure.getSSLParameters();
                if (certificatePin.isEmpty()) parameters.setEndpointIdentificationAlgorithm("HTTPS");
                secure.setSSLParameters(parameters);
                secure.startHandshake();
            }
            Socket connected = socket;
            connected.setSoTimeout(150);
            connected.setTcpNoDelay(true);
            InputStream in = connected.getInputStream();
            OutputStream out = connected.getOutputStream();
            byte[] buffer = new byte[2048];
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            long pingAt = System.nanoTime(), pingNonce = 0, pingSent = 0;
            JsonReader reader = new JsonReader();
            while (!closed) {
                for (int i = 0; i < 8; i++) {
                    String request = outgoing.poll();
                    if (request == null) break;
                    out.write((request + "\n").getBytes(StandardCharsets.UTF_8));
                }
                if (System.nanoTime() >= pingAt) {
                    pingSent = System.nanoTime();
                    out.write(("{\"type\":\"ping\",\"nonce\":" + (++pingNonce) + "}\n").getBytes(StandardCharsets.UTF_8));
                    pingAt = pingSent + 2_000_000_000L;
                }
                out.flush();
                try {
                    int count = in.read(buffer);
                    if (count < 0) throw new IOException("DISCONNECTED");
                    for (int i = 0; i < count; i++) {
                        if (buffer[i] == '\n') {
                            int bytes=frame.size()+1;
                            String message = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(frame.toByteArray())).toString();
                            frame.reset();
                            JsonValue packet = reader.parse(message);
                            if ("pong".equals(packet.getString("type", ""))) {
                                if (pingSent != 0 && packet.getLong("nonce", -1) == pingNonce) {
                                    long now = System.nanoTime();
                                    rttReceivedAt = now;
                                    rttNanos = now - pingSent;
                                    pingSent = 0;
                                }
                            } else {
                                if(!incomingBudget.reserve(bytes))throw new IOException("INBOX_OVERFLOW");
                                if(!incoming.offer(new Incoming(message,bytes))){incomingBudget.release(bytes);throw new IOException("INBOX_OVERFLOW");}
                            }
                        } else {
                            frame.write(buffer[i]);
                            if (frame.size() >= maxReceiveFrame) throw new IOException("FRAME_TOO_LARGE");
                        }
                    }
                } catch (SocketTimeoutException ignored) {
                    // Preserve partial frames; the next read continues the same message.
                }
            }
        } catch (IOException | GeneralSecurityException | RuntimeException error) {
            if (!closed) failure = "CONNECTION_LOST";
        } finally {
            closed = true;
            closeSocket();
        }
    }

    /** Self-hosted servers can use a manually verified leaf SHA-256 fingerprint.
     * With no pin the usual CA trust and hostname validation are mandatory.
     * Never accepts an arbitrary self-signed certificate or silently learns a pin.
     */
    private SSLSocketFactory tlsFactory() throws GeneralSecurityException {
        if (certificatePin.isEmpty()) return (SSLSocketFactory) SSLSocketFactory.getDefault();
        final byte[] expected = new byte[32];
        for (int i=0;i<expected.length;i++)
            expected[i]=(byte)Integer.parseInt(certificatePin.substring(i*2,i*2+2),16);
        X509TrustManager pinned = new X509TrustManager() {
            @Override public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                throw new CertificateException("Client authentication not supported");
            }
            @Override public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                if (chain==null || chain.length==0) throw new CertificateException("Missing certificate");
                chain[0].checkValidity();
                try {
                    byte[] actual=MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded());
                    if(!MessageDigest.isEqual(expected,actual)) throw new CertificateException("Wrong certificate fingerprint");
                } catch (GeneralSecurityException e) {
                    throw new CertificateException("Certificate verification failed",e);
                }
            }
            @Override public X509Certificate[] getAcceptedIssuers() {return new X509Certificate[0];}
        };
        SSLContext context=SSLContext.getInstance("TLS");
        context.init(null,new TrustManager[]{pinned},null);
        return context.getSocketFactory();
    }

    private void closeSocket() {
        Socket s = socket;
        if (s != null) try { s.close(); } catch (IOException ignored) {}
    }

    @Override public void close() {
        closed = true;
        closeSocket();
        worker.interrupt();
    }
}
