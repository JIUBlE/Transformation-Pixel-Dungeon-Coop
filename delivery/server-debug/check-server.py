#!/usr/bin/env python3
"""Exact server-only local TLS probe; no SSH, no deployment, no Android build."""
import hashlib, hmac, json, os, re, secrets, socket, ssl, subprocess, tempfile, time, zipfile
from pathlib import Path
from types import SimpleNamespace
PAYLOAD=Path(__file__).resolve().parent
HEX=re.compile(r"[a-f0-9]{64}")
def verify_payload(payload):
    p=payload/"TPD-coop-native-server.zip"
    h=hashlib.sha256()
    with p.open("rb") as stream:
        for chunk in iter(lambda:stream.read(1024*1024),b""):h.update(chunk)
    r=json.loads((payload/"PAIR-PASS.json").read_text(encoding="utf-8"))
    if h.hexdigest()!="e2e528e761fb1a2d6f1b58f9765ea5a97acb75322b06c364916cce065a9f1c54":
        raise ValueError("Server does not match exact tested client")
    if (r["commit"],r["protocol"],r["apkSha256"],r["serverSha256"],r["coverage"],r["releaseReady"],r["deploymentAllowed"])!=("a56e5f1793402613c4e6f5cc3019102445e0070f",91,"7fa57fc57f43de3c63bb0d18b753a96cd5ecb41098757f941cb9d298ab489c3c","e2e528e761fb1a2d6f1b58f9765ea5a97acb75322b06c364916cce065a9f1c54","two-android-api33-emulators-routed-tls-clipboard-invite-ui-map-tap-and-hud",False,False):
        raise ValueError("Paired receipt mismatch")
guard=SimpleNamespace(PROTOCOL=91,verify_payload=verify_payload)
def pin_socket(host, port, pin):
    context=ssl.SSLContext(ssl.PROTOCOL_TLS_CLIENT)
    context.minimum_version=ssl.TLSVersion.TLSv1_2
    # Pin authentication is mandatory before a single credential is sent.
    context.check_hostname=False
    context.verify_mode=ssl.CERT_NONE
    raw=socket.create_connection((host,port),timeout=12)
    try:
        conn=context.wrap_socket(raw,server_hostname=host)
        if not hmac.compare_digest(hashlib.sha256(conn.getpeercert(binary_form=True)).hexdigest(),pin):
            conn.close()
            raise ValueError("TLS certificate fingerprint mismatch; no credential sent")
        conn.settimeout(12)
        return conn
    except BaseException:
        raw.close()
        raise

def frame(file, seat):
    welcomed=False
    for _ in range(64):
        line=file.readline(1024*1024+1)
        if not line or len(line)>1024*1024 or not line.endswith(b"\n"):
            raise ValueError("Incomplete or oversized native frame")
        packet=json.loads(line)
        if packet["type"]=="welcome":
            if packet.get("slot")!=seat or packet.get("protocol")!=guard.PROTOCOL:
                raise ValueError("Unexpected native welcome")
            welcomed=True
        if packet["type"]=="snapshot" and not packet.get("paused",True):
            if not welcomed or packet.get("slot")!=seat or packet.get("depth")!=1:
                raise ValueError("Wrong initial room projection")
            return packet
    raise ValueError("No active two-seat projection")

def pair_health(host, port, pin, tokens):
    if not HEX.fullmatch(pin) or len(tokens)!=2 or any(not HEX.fullmatch(t) for t in tokens) or tokens[0]==tokens[1]:
        raise ValueError("Invalid private seat credentials")
    with pin_socket(host,port,pin) as a, pin_socket(host,port,pin) as b:
        for i,conn in enumerate((a,b)):
            conn.sendall((json.dumps({"type":"hello","protocol":guard.PROTOCOL,"slot":i,"token":tokens[i]})+"\n").encode("ascii"))
        with a.makefile("rb") as f0,b.makefile("rb") as f1:
            x,y=frame(f0,0),frame(f1,1)
            if x.get("stream")!=y.get("stream") or x.get("terrain")!=y.get("terrain") or not x.get("stream"):
                raise ValueError("Native projections are not one active room")
    return True

def local_probe():
    """Exercise exact packaged Java server, real TLS pin + authenticated seats, no VPS."""
    guard.verify_payload(PAYLOAD)
    with tempfile.TemporaryDirectory(prefix="tpd-tls-pair-") as temp:
        r=Path(temp)
        with zipfile.ZipFile(PAYLOAD/"TPD-coop-native-server.zip") as z:
            z.extractall(r)
        pw=secrets.token_hex(24)
        tokens=[secrets.token_hex(32),secrets.token_hex(32)]
        env={k:v for k,v in os.environ.items() if not k.startswith("TPD_NATIVE_")}
        ke=dict(env,TPD_TEST_KEY_PASSWORD=pw)
        key=r/"test.p12"
        subprocess.run(["keytool","-genkeypair","-alias","room","-keyalg","RSA","-keysize","2048",
                        "-validity","2","-dname","CN=TPD disposable test","-storetype","PKCS12",
                        "-keystore",str(key),"-storepass:env","TPD_TEST_KEY_PASSWORD",
                        "-keypass:env","TPD_TEST_KEY_PASSWORD","-noprompt"],
                       env=ke,check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=45)
        pin=hashlib.sha256(subprocess.check_output(["keytool","-exportcert","-alias","room",
                            "-keystore",str(key),"-storepass:env","TPD_TEST_KEY_PASSWORD"],
                            env=ke,stderr=subprocess.DEVNULL,timeout=20)).hexdigest()
        log=r/"native.log"
        env.update(TPD_NATIVE_SLOT0_TOKEN=tokens[0],TPD_NATIVE_SLOT1_TOKEN=tokens[1],
                   TPD_NATIVE_BIND="127.0.0.1",TPD_NATIVE_TLS_KEYSTORE=str(key),TPD_NATIVE_TLS_PASSWORD=pw)
        with log.open("wb") as l:
            proc=subprocess.Popen(["java","-Xms128m","-Xmx384m","-cp","lib/*",
                "com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer",
                "assets","room","0","123456789","WARRIOR","MAGE"],cwd=r,env=env,stdout=l,stderr=subprocess.STDOUT)
            try:
                port=None
                for _ in range(450):
                    if proc.poll() is not None:
                        raise ValueError("Packaged TLS authority failed to start")
                    m=re.search(rb"native authority listening on 127\.0\.0\.1:(\d+) \(TLS\)",log.read_bytes())
                    if m:
                        port=int(m[1]);break
                    time.sleep(.1)
                if port is None:
                    raise ValueError("TLS listener unavailable")
                try:
                    with pin_socket("127.0.0.1",port,"0"*64):
                        pass
                except ValueError:
                    pass
                else:
                    raise AssertionError("Bad pin accepted")
                pair_health("127.0.0.1",port,pin,tokens)
            finally:
                proc.terminate()
                try:proc.wait(timeout=10)
                except subprocess.TimeoutExpired: proc.kill();proc.wait()
    print("PASS exact native server: real TLS, wrong pin rejected, two authenticated native projections.")
    print("Coverage: local TCP clients only; not Android TLS or internet acceptance.")

if __name__=="__main__":
    local_probe()
