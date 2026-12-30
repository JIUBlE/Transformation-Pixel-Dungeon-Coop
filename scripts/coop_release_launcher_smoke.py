#!/usr/bin/env python3
"""Private temporary fixture for the production launcher, not a release receipt."""
from pathlib import Path
import argparse, hashlib, os, shutil, subprocess, tempfile, sys, socket, ssl, json, time, signal
from coop_start_release_server import detect_address
from coop_build_verify import ROOT, digest, native_protocol_version, verify_archive

p=argparse.ArgumentParser(description=__doc__)
p.add_argument("--archive",type=Path,required=True)
p.add_argument("--require-lan",action="store_true")
args=p.parse_args()
archive_input=args.archive.resolve(strict=True)
if archive_input.parent!=(ROOT/"core/build/distributions").resolve() or args.archive.is_symlink() or not archive_input.is_file():
    raise ValueError("Build the current exact native server distribution")
verify_archive(archive_input,True)
protocol=native_protocol_version()
src=ROOT
# Synthetic manifest for the launcher test only, never a release receipt.
commit="0"*40
with tempfile.TemporaryDirectory(prefix="tpd-launcher-fixture-") as tmp:
    t=Path(tmp); pkg=t/"package"; pkg.mkdir(); state=t/"state"; state.mkdir(mode=0o700)
    archive=pkg/f"TPD-coop-native-{commit[:12]}.zip"
    shutil.copyfile(archive_input,archive)
    assert digest(archive_input)==digest(archive)
    for name in ("coop_connection_codes.py","coop_start_local_server.py","coop_start_release_server.py"):
        shutil.copyfile(src/'scripts'/name,pkg/name)
    receipt={"schema":1,"status":"release-verified-local","releaseReady":True,"deploymentAllowed":False,"buildPerformed":True,"commit":commit,"protocol":protocol,"nativeServer":{"path":archive.name},"files":[{"path":p.name,"bytes":p.stat().st_size,"sha256":digest(p)} for p in pkg.iterdir()]}
    (pkg/'MANIFEST.json').write_text(json.dumps(receipt))
    def call(host,first,usb=False):
        with socket.socket() as sock:sock.bind((host,0));port=sock.getsockname()[1]
        with (t/'launcher.log').open("wb") as log:
            command=[sys.executable,str(pkg/'coop_start_release_server.py'),"--state",str(state),"--port",str(port)]
            command+=["--usb"] if usb else ["--lan-host",host]
            child=subprocess.Popen(command,stdout=log,stderr=subprocess.STDOUT,start_new_session=True)
        try:
            deadline=time.monotonic()+90
            while b"Local co-op server ready" not in (t/'launcher.log').read_bytes():
                if child.poll() is not None or time.monotonic()>deadline:raise AssertionError("launcher stopped before readiness")
                time.sleep(.2)
            cfg=json.loads((state/'room-config.json').read_text())
            files=(state/("invitations-"+host.replace(".","-")+"-"+str(port)))
            codes=[(files/f'player-{i+1}.txt').read_text().strip().split('|') for i in (0,1)]
            assert codes[0][5]==codes[1][5] and codes[0][-1]!=codes[1][-1]
            ctx=ssl.SSLContext(ssl.PROTOCOL_TLS_CLIENT);ctx.check_hostname=False;ctx.verify_mode=ssl.CERT_NONE
            with socket.create_connection((host,port),timeout=10) as raw0, socket.create_connection((host,port),timeout=10) as raw1:
                with ctx.wrap_socket(raw0,server_hostname=host) as a,ctx.wrap_socket(raw1,server_hostname=host) as b:
                    for seat,s in enumerate((a,b)):
                        assert hashlib.sha256(s.getpeercert(binary_form=True)).hexdigest()==codes[seat][5]
                        s.sendall((json.dumps(dict(type="hello",protocol=protocol,slot=seat,token=codes[seat][-1]))+"\n").encode())
                    def active(f,seat):
                        welcomed=False
                        for _ in range(40):
                            packet=json.loads(f.readline(1024*1024+1))
                            if packet["type"]=="welcome":
                                assert packet["slot"]==seat and packet["protocol"]==protocol
                                welcomed=True
                            if packet["type"]=="snapshot" and not packet["paused"]:
                                assert welcomed and packet["depth"]==1 and packet["slot"]==seat
                                return packet
                        raise AssertionError("no active native snapshot")
                    with a.makefile("rb") as fa,b.makefile("rb") as fb:
                        f0,f1=active(fa,0),active(fb,1);assert f0["terrain"]==f1["terrain"]
                assert (state/'room'/'coop-room-v1.dat').is_file()
            if first is not None:assert first==(codes[0][5],cfg["slot0"],cfg["slot1"])
            print("PASS actual paired pinned-TLS native production CLI",("USB loopback" if usb else "private LAN interface"),"restart" if first else "new",flush=True)
            return codes[0][5],cfg["slot0"],cfg["slot1"]
        finally:
            if child.poll() is None:
                os.killpg(child.pid,signal.SIGINT)
                try:child.wait(timeout=25)
                except subprocess.TimeoutExpired:os.killpg(child.pid,signal.SIGKILL);child.wait()
    first=call("127.0.0.1",None,True)
    first=call("127.0.0.1",first,True)
    try:host=detect_address(None,False)
    except (OSError,ValueError):
        if args.require_lan:raise ValueError("No permitted private LAN IPv4 interface") from None
        print("SKIP actual LAN bind: no permitted private IPv4 interface",flush=True)
    else:call(host,first)
