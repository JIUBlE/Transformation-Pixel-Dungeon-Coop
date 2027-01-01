#!/usr/bin/env python3
"""Authorized first install of a cloud-verified private two-player TPD room via existing SSH."""
from __future__ import annotations
import argparse
import hashlib
import hmac
import ipaddress
import json
import os
from pathlib import Path
import re
import secrets
import shlex
import socket
import ssl
import subprocess
import sys
import tempfile
import time
import zipfile

import guard

ROOT = Path(__file__).resolve().parent
PAYLOAD = ROOT.parent / "payload"
HEX = re.compile(r"[a-f0-9]{64}")
UNIT = "tpd-coop-native.service"

def host_ok(s):
    if not isinstance(s, str) or not s or len(s) > 253:
        return False
    try:
        ipaddress.ip_address(s)
        return True
    except ValueError:
        return all(re.fullmatch(r"[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?", n)
                   for n in s.split("."))

def load_config(p):
    cfg = json.loads(p.read_text(encoding="utf-8"))
    keys = {"sshTarget","sshPort","gameHost","gameExternalPort","gameInternalPort","seed",
            "hero0","hero1","natConfirmed","existingServicesProtected","publicHostKeyVerified","privateStorageConfirmed"}
    if not isinstance(cfg,dict) or set(cfg) != keys:
        raise ValueError("Use the exact private deploy-config template")
    if not re.fullmatch(r"[A-Za-z0-9_][A-Za-z0-9_.@-]{0,252}",cfg["sshTarget"]):
        raise ValueError("Use an existing SSH alias (or user@hostname) with verified host key")
    if type(cfg["sshPort"]) is not int or not 1 <= cfg["sshPort"] <= 65535:
        raise ValueError("Confirm the SSH external port")
    if not host_ok(cfg["gameHost"]) or type(cfg["gameExternalPort"]) is not int or not 1 <= cfg["gameExternalPort"] <= 65535 or cfg["gameInternalPort"] != 27182:
        raise ValueError("Confirm the exact TCP NAT mapping")
    if type(cfg["seed"]) is not int or not -(2**63) <= cfg["seed"] < 2**63 or any(cfg[k] not in {"WARRIOR","MAGE","ROGUE","HUNTRESS","DUELIST","CLERIC"} for k in ("hero0","hero1")):
        raise ValueError("Invalid seed or hero class")
    if any(cfg[k] is not True for k in ("natConfirmed","existingServicesProtected","publicHostKeyVerified","privateStorageConfirmed")):
        raise ValueError("STOP: verify NAT, host key and noninterference; do not guess")
    return cfg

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

def remote_deploy(config, gate, output):
    guard.verify_payload(PAYLOAD)
    approved=guard.verify_gate(gate)
    cfg=load_config(config)
    print("Running local exact-server TLS verification before SSH.",flush=True)
    local_probe()
    if output.exists() or output.is_symlink() or not output.parent.is_dir():
        raise ValueError("Use a new private output directory")
    # Verify actual public-resolution from this local workstation (not the VPS).
    addresses={a[4][0] for a in socket.getaddrinfo(cfg["gameHost"],cfg["gameExternalPort"],type=socket.SOCK_STREAM)}
    if not addresses or not all(ipaddress.ip_address(a).is_global for a in addresses):
        raise ValueError("STOP: game endpoint is not independently confirmed public address")
    base=["ssh","-o","BatchMode=yes","-o","StrictHostKeyChecking=yes","-o","ConnectTimeout=12","-p",str(cfg["sshPort"]),cfg["sshTarget"]]
    def ssh(command, data=None, file=None, capture=False, timeout=90):
        if file:
            with file.open("rb") as f:
                p=subprocess.run([*base,command],stdin=f,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=timeout)
        else:
            p=subprocess.run([*base,command],input=data,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=timeout)
        if p.returncode:
            # Never dump remote output containing secret material. For non-secret diagnostics use separate preflight.
            raise RuntimeError("SSH command failed. Review only dedicated MOD status; check host key/permissions.")
        if capture:return p.stdout
        return None
    # Read-only preflight before staging. Determine already-authorized sudo or root, not an escalation.
    identity=ssh("id -u",capture=True).decode("ascii").strip()
    if identity=="0":
        elevate=""
    else:
        # No changing sudoers / password submission. Requires existing authorization.
        ssh("sudo -n true")
        elevate="sudo -n "
    print("Checking dedicated TCP port, paths and runtime on VPS (read-only).",flush=True)
    ssh("bash -s",file=ROOT/"tpd-coop-native-preflight.sh")
    stage=ssh("umask 077; mktemp -d /tmp/tpd-coop-install.XXXXXXXX",capture=True).decode("ascii").strip()
    if not re.fullmatch(r"/tmp/tpd-coop-install\.[A-Za-z0-9]{8}",stage):
        raise ValueError("Unsafe remote staging path")
    out=output.resolve()
    installed=False
    install_attempted=False
    try:
        for name in ("guard.py","install-vps.sh","rollback-vps.sh","tpd-coop-native.service","tpd-coop-native-preflight.sh"):
            ssh("umask 077; cat > "+shlex.quote(stage+"/"+name),file=ROOT/name)
        ssh("umask 077; cat > "+shlex.quote(stage+"/gate.json"),data=json.dumps(approved,ensure_ascii=False).encode("utf-8"))
        ssh("umask 077; cat > "+shlex.quote(stage+"/TPD-coop-native-server.zip"),file=PAYLOAD/"TPD-coop-native-server.zip",timeout=300)
        print("Creating only the dedicated TLS room. Existing services are not restarted.",flush=True)
        cmd=elevate+"bash "+shlex.quote(stage+"/install-vps.sh")+" --confirmed-private-room "+str(cfg["seed"])+" "+cfg["hero0"]+" "+cfg["hero1"]
        install_attempted=True
        ssh(cmd,timeout=180)
        installed=True
        secrets_path="/etc/tpd-coop-native/private/"
        def read_hex(name):
            value=ssh(elevate+"cat "+secrets_path+name,capture=True).decode("ascii").strip()
            if not HEX.fullmatch(value): raise ValueError("Missing private credential")
            return value
        pin=read_hex("fingerprint")
        tokens=[read_hex("seat0"),read_hex("seat1")]
        print("Verifying from the local workstation over real external TLS...",flush=True)
        pair_health(cfg["gameHost"],cfg["gameExternalPort"],pin,tokens)
        out.mkdir(mode=0o700,parents=False,exist_ok=False)
        if os.name!="nt":out.chmod(0o700)
        for seat in (0,1):
            code="|".join(("TPDCOOP1",str(guard.PROTOCOL),cfg["gameHost"],str(cfg["gameExternalPort"]),str(seat),pin,tokens[seat]))
            # No APK build, download or repack: both players use the same published APK.
            p=out/f"玩家{seat+1}-私人邀请码.txt"
            fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
            with os.fdopen(fd,"w",encoding="utf-8") as f:
                f.write(code+"\n")
        instructions=out/"两人安装说明.txt"
        instructions.write_text("同一个已由云端打包验收的 APK：\n"+guard.APK_URL+
            "\nSHA-256: "+guard.APK+"\n"
            "安装后进入主菜单→双人联机→原版地牢联机→读取剪贴板邀请码→确认连接。\n"
            "玩家1和玩家2各自使用自己的邀请码，不要互换或公开。\n"
            "实际两手机首次异地联机及掉线重连还须确认；失败仅调试专用服务。\n",encoding="utf-8")
        ssh(elevate+"systemctl enable "+UNIT)
        print("PASS external TLS + two authenticated native projections. Dedicated service enabled.")
        print("Two private invite files generated. Real phones must confirm external play/reconnect; no client build required.")
    except BaseException:
        if installed:
            try:
                ssh(elevate+"bash "+shlex.quote(stage+"/rollback-vps.sh"))
                print("Dedicated MOD stopped/disabled. Existing services unchanged by rollback.",file=sys.stderr)
            except BaseException:
                print("URGENT: cannot verify MOD rollback. Local agent must check only the dedicated unit.",file=sys.stderr)
        elif install_attempted:
            print("URGENT: install outcome uncertain. Check only the dedicated MOD unit and ownership marker, then stop it if created by this attempt. No unrelated cleanup.",file=sys.stderr)
        else:
            print("Installation did not start; no automatic destructive cleanup.",file=sys.stderr)
        raise
    finally:
        try:
            ssh("rm -f -- "+" ".join(shlex.quote(stage+"/"+n) for n in
                ("guard.py","install-vps.sh","rollback-vps.sh","tpd-coop-native.service",
                "tpd-coop-native-preflight.sh","gate.json","TPD-coop-native-server.zip"))+"; rmdir -- "+shlex.quote(stage))
        except BaseException:
            print("Private staging directory cleanup requires local-agent review.",file=sys.stderr)

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--verify-only",action="store_true")
    p.add_argument("--local-tls-probe",action="store_true")
    p.add_argument("--check-acceptance",type=Path)
    p.add_argument("--private-config",type=Path)
    p.add_argument("--acceptance",type=Path)
    p.add_argument("--private-output",type=Path)
    p.add_argument("--confirmed-private-room",action="store_true")
    a=p.parse_args()
    if a.verify_only:
        guard.verify_payload(PAYLOAD)
        print("PASS pinned server and cloud Android TLS/regression receipts; no final release implied.")
    elif a.local_tls_probe:
        local_probe()
    elif a.check_acceptance:
        guard.verify_payload(PAYLOAD)
        guard.verify_gate(a.check_acceptance.resolve(strict=True))
        print("PASS exact candidate identity and explicit private-room approval. Not full release.")
    elif a.confirmed_private_room and a.private_config and a.acceptance and a.private_output:
        paths=[a.private_config.resolve(),a.acceptance.resolve(),a.private_output.resolve()]
        if any(x.is_relative_to(ROOT.parent) for x in paths):
            raise ValueError("Private config, evidence and outputs must be outside this package/repository")
        if os.name!="nt":
            for x in paths[:2]:
                if x.stat().st_mode&0o077 or x.parent.stat().st_mode&0o077:
                    raise ValueError("Private evidence/config require 0600 files and 0700 dirs")
            if paths[2].parent.stat().st_mode&0o077:
                raise ValueError("Output parent must be 0700")
        remote_deploy(*paths)
    else:
        p.error("Choose --verify-only, --local-tls-probe, or explicitly approved gated private-room commissioning")
if __name__=="__main__":
    try:
        main()
    except (ValueError,RuntimeError,OSError,subprocess.SubprocessError,KeyError):
        # Avoid exception tracebacks that might expose credentials or private endpoints.
        print("STOP: operation failed or required evidence/config missing. Check local-agent diagnostics privately; never bypass release gate.",file=sys.stderr)
        sys.exit(1)
