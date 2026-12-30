#!/usr/bin/env python3
"""Disposable exact native TLS room for manual real Android invitation checks."""
import argparse, hashlib, ipaddress, os, re, secrets, subprocess, tempfile, time, zipfile
from pathlib import Path
import guard
ROOT=Path(__file__).resolve().parent
p=argparse.ArgumentParser(description=__doc__)
p.add_argument("--private-output",type=Path,required=True)
p.add_argument("--bind",default="127.0.0.1")
p.add_argument("--host",default="10.0.2.2")
a=p.parse_args()
# Local isolated Android emulator or private LAN only. No all-interface/public bind.
bind=ipaddress.ip_address(a.bind);host=ipaddress.ip_address(a.host)
if not (bind.is_loopback or bind.is_private) or bind.is_unspecified or bind.is_multicast or not (host.is_private or host.is_loopback):
    p.error("Use confirmed local emulator/LAN address only")
if bind.is_loopback and str(host) not in ("10.0.2.2","127.0.0.1"):
    p.error("Loopback emulator test must use its host alias or ADB reverse")
if not bind.is_loopback and bind!=host:
    p.error("LAN bind must match the confirmed private host")
out=a.private_output.resolve()
if out.exists() or out.is_relative_to(ROOT.parent) or not out.parent.is_dir():
    p.error("Use a new private directory outside the candidate")
if os.name!="nt" and out.parent.stat().st_mode&0o077:
    p.error("Private parent must be 0700")
guard.verify_payload(ROOT.parent/"payload")
with tempfile.TemporaryDirectory(prefix="tpd-android-tls-") as temp:
    r=Path(temp)
    with zipfile.ZipFile(ROOT.parent/"payload"/"TPD-coop-native-server.zip") as z:z.extractall(r)
    pw=secrets.token_hex(24)
    tokens=[secrets.token_hex(32),secrets.token_hex(32)]
    env={k:v for k,v in os.environ.items() if not k.startswith("TPD_NATIVE_")}
    ke=dict(env,TPD_TEST_KEY_PASSWORD=pw)
    key=r/"test.p12"
    subprocess.run(["keytool","-genkeypair","-alias","room","-keyalg","RSA","-keysize","2048","-validity","2","-dname","CN=TPD local Android fixture","-storetype","PKCS12","-keystore",str(key),"-storepass:env","TPD_TEST_KEY_PASSWORD","-keypass:env","TPD_TEST_KEY_PASSWORD","-noprompt"],env=ke,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,check=True,timeout=45)
    pin=hashlib.sha256(subprocess.check_output(["keytool","-exportcert","-alias","room","-keystore",str(key),"-storepass:env","TPD_TEST_KEY_PASSWORD"],env=ke,stderr=subprocess.DEVNULL,timeout=20)).hexdigest()
    env.update(TPD_NATIVE_SLOT0_TOKEN=tokens[0],TPD_NATIVE_SLOT1_TOKEN=tokens[1],TPD_NATIVE_BIND=str(bind),TPD_NATIVE_TLS_KEYSTORE=str(key),TPD_NATIVE_TLS_PASSWORD=pw)
    log=r/"native.log"
    with log.open("wb") as l:
        child=subprocess.Popen(["java","-Xms128m","-Xmx384m","-cp","lib/*","com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer","assets","room","0","123456789","WARRIOR","MAGE"],cwd=r,env=env,stdout=l,stderr=subprocess.STDOUT)
        try:
            port=None
            for _ in range(450):
                if child.poll() is not None:raise RuntimeError("local authority stopped")
                m=re.search(rb"native authority listening on "+re.escape(str(bind).encode())+rb":(\d+) \(TLS\)",log.read_bytes())
                if m:port=int(m[1]);break
                time.sleep(.1)
            if port is None:raise RuntimeError("no TLS listener")
            out.mkdir(mode=0o700)
            for seat in (0,1):
                code="|".join(("TPDCOOP1",str(guard.PROTOCOL),str(host),str(port),str(seat),pin,tokens[seat]))
                fd=os.open(out/f"seat{seat}.txt",os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
                with os.fdopen(fd,"w",encoding="ascii") as f:f.write(code+"\n")
            print("Disposable local TLS room started. Use the two private invitation files. Keep this process running.",flush=True)
            print("Local listener port:",port,flush=True)
            child.wait()
        except KeyboardInterrupt:pass
        finally:
            child.terminate()
            try:child.wait(timeout=10)
            except subprocess.TimeoutExpired:child.kill();child.wait()
            print("Disposable room stopped. Delete throwaway invitation files after testing.")
