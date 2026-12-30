#!/usr/bin/env python3
"""Private temporary fixture for the production launcher, not a release receipt."""
from pathlib import Path
import argparse, hashlib, os, shutil, subprocess, tempfile, sys, socket, ssl, json, time, signal
from coop_start_release_server import detect_address
from coop_start_local_server import ENTRY, extract_runtime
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
    def call(host,first,usb=False,room_state=state,requested=None,expected=False):
        with socket.socket() as sock:sock.bind((host,0));port=sock.getsockname()[1]
        with (t/'launcher.log').open("wb") as log:
            command=[sys.executable,str(pkg/'coop_start_release_server.py'),"--state",str(room_state),"--port",str(port)]
            if requested is not None:command+=["--hardcore" if requested else "--normal"]
            command+=["--usb"] if usb else ["--lan-host",host]
            child=subprocess.Popen(command,stdout=log,stderr=subprocess.STDOUT,start_new_session=True)
        try:
            deadline=time.monotonic()+90
            while b"Local co-op server ready" not in (t/'launcher.log').read_bytes():
                if child.poll() is not None or time.monotonic()>deadline:raise AssertionError("launcher stopped before readiness")
                time.sleep(.2)
            cfg=json.loads((room_state/'room-config.json').read_text())
            assert cfg["hardcore"] is expected
            files=(room_state/("invitations-"+host.replace(".","-")+"-"+str(port)))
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
                        f0,f1=active(fa,0),active(fb,1)
                        assert f0["hardcore"] is expected and f1["hardcore"] is expected
                        if not expected:assert f0["terrain"]==f1["terrain"]
                assert (room_state/'room'/'coop-room-v1.dat').is_file()
            if first is not None:assert first==(codes[0][5],cfg["slot0"],cfg["slot1"])
            print("PASS actual paired pinned-TLS native production CLI",("USB loopback" if usb else "private LAN interface"),"restart" if first else "new", "HARDCORE" if expected else "NORMAL",flush=True)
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
    hard_state=t/"hard-state";hard_state.mkdir(mode=0o700)
    hard_first=call("127.0.0.1",None,True,room_state=hard_state,requested=True,expected=True)
    call("127.0.0.1",hard_first,True,room_state=hard_state,expected=True)

    # Explicit opposite modes must fail without rewriting the private identity
    # or committed room, starting a listener, printing tokens or invitations.
    for room_state,opposite in ((state,"--hardcore"),(hard_state,"--normal")):
        identity=room_state/"room-config.json";save=room_state/"room"/"coop-room-v1.dat"
        before=(digest(identity),digest(save))
        with socket.socket() as s:s.bind(("127.0.0.1",0));port=s.getsockname()[1]
        reject=subprocess.run([sys.executable,str(pkg/"coop_start_release_server.py"),"--state",str(room_state),
                               "--port",str(port),"--usb",opposite],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,timeout=30)
        assert reject.returncode!=0 and b"Room identity/configuration mismatch" in reject.stdout
        assert b"Local co-op server ready" not in reject.stdout and (digest(identity),digest(save))==before
        with socket.socket() as listener:listener.bind(("127.0.0.1",port))
    print("PASS real launcher rejected opposite saved room modes without changing identity or checkpoint",flush=True)

    # Independently exercise the public Java CLI against the exact committed
    # hardcore checkpoint (no wrapper bypass). It must refuse explicit mode
    # mismatch before binding, and legacy omitted mode must resume hardcore.
    runtime=t/"runtime-direct";runtime.mkdir();extract_runtime(archive,runtime)
    def direct_args(room_state):
        cfg=json.loads((room_state/"room-config.json").read_text())
        env={k:v for k,v in os.environ.items() if not k.startswith("TPD_NATIVE_")}
        env.update(TPD_NATIVE_BIND="127.0.0.1",TPD_NATIVE_SLOT0_TOKEN=cfg["slot0"],TPD_NATIVE_SLOT1_TOKEN=cfg["slot1"])
        native=["java","-Dfile.encoding=UTF-8","-cp","lib/*",ENTRY,"assets",str(room_state/"room"),"0",
                str(cfg["seed"]),cfg["hero0"],cfg["hero1"]]
        return cfg,env,native
    for room_state,opposite in ((state,"HARDCORE"),(hard_state,"NORMAL")):
        save=room_state/"room"/"coop-room-v1.dat";before=digest(save)
        _,env,native=direct_args(room_state)
        denied=subprocess.run(native+[opposite],cwd=runtime,env=env,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,timeout=40)
        assert denied.returncode!=0 and b"Room seed/class/mode arguments do not match existing checkpoint" in denied.stdout
        assert b"native authority listening" not in denied.stdout and digest(save)==before
    cfg,env,native=direct_args(hard_state)
    with (t/"direct.log").open("wb") as log:
        child=subprocess.Popen(native,cwd=runtime,env=env,stdout=log,stderr=subprocess.STDOUT,start_new_session=True)
    try:
        import re
        deadline=time.monotonic()+60;port=None
        while time.monotonic()<deadline:
            if child.poll() is not None:raise AssertionError("omitted-mode native resume failed")
            raw=(t/"direct.log").read_bytes()
            match=re.search(rb"native authority listening on 127\.0\.0\.1:(\d+) \(loopback plaintext\)",raw)
            if match:
                assert b"Native room mode: HARDCORE" in raw
                port=int(match[1]);break
            time.sleep(.2)
        assert port is not None
        with socket.create_connection(("127.0.0.1",port),timeout=10) as a,socket.create_connection(("127.0.0.1",port),timeout=10) as b:
            for seat,s in enumerate((a,b)):
                s.sendall((json.dumps(dict(type="hello",protocol=protocol,slot=seat,token=cfg[f"slot{seat}"]))+"\n").encode())
            for seat,s in enumerate((a,b)):
                with s.makefile("rb") as f:
                    welcomed=False
                    for _ in range(40):
                        packet=json.loads(f.readline(1024*1024+1))
                        if packet["type"]=="welcome":
                            assert packet["slot"]==seat and packet["protocol"]==protocol
                            welcomed=True
                        if packet["type"]=="snapshot" and not packet["paused"]:
                            assert welcomed and packet["hardcore"] is True and packet["slot"]==seat
                            break
                    else:raise AssertionError("no active resumed hardcore projection")
        print("PASS actual standalone CLI rejected mode mismatch before listener and omitted mode preserved hardcore",flush=True)
    finally:
        if child.poll() is None:
            os.killpg(child.pid,signal.SIGINT)
            try:child.wait(timeout=25)
            except subprocess.TimeoutExpired:os.killpg(child.pid,signal.SIGKILL);child.wait()
