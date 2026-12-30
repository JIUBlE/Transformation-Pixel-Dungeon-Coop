#!/usr/bin/env python3
"""Actual installed debug APK and real LWJGL peer, against a packaged loopback authority.
Run on an isolated CI emulator, never against an existing user device or server.
Only ephemeral test tokens, private profiles, and token-free gameplay proof."""
from __future__ import annotations
import argparse
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess as sp
import tempfile
import time
import zipfile
from coop_build_verify import ROOT,verify_archive

def stop(p):
    if p is not None and p.poll() is None:
        p.terminate()
        try:p.wait(timeout=10)
        except sp.TimeoutExpired:p.kill();p.wait()

def read_device_proof(device, package, name):
    # adb exec-out's host exit status does not reliably carry the remote cat
    # status. In particular, a missing proof can look like a successful byte
    # stream containing a shell error. First use the shell-v2 remote file test.
    if name not in ("ready","done","gameplay.png"):
        raise ValueError("unexpected proof path")
    path="files/coop-device-smoke/"+name
    present=device("shell","run-as",package,"test","-f",path,check=False)
    if present.returncode!=0:
        return None
    result=device("exec-out","run-as",package,"cat",path,check=False)
    if result.returncode!=0:
        raise RuntimeError("could not read existing Android proof "+name)
    return result.stdout

def parse_receipt(name, data):
    # Never print arbitrary adb output or instruments' arguments.
    pattern=rb"[0-9]+,[0-9]+" if name=="ready" else rb"[01],[0-9]+,[0-9]+"
    if not re.fullmatch(pattern,data.strip()):
        raise AssertionError("malformed "+name+" proof, not a completed game observation")
    return data.decode("ascii").strip()

def main():
    p=argparse.ArgumentParser()
    for name in ("apk","test-apk","server","classpath","output"):p.add_argument("--"+name,type=Path,required=True)
    p.add_argument("--seat",type=int,choices=(0,1),required=True)
    p.add_argument("--package",required=True)
    p.add_argument("--serial",required=True)
    a=p.parse_args()
    if not re.fullmatch(r"emulator-\d+",a.serial) or not re.fullmatch(r"[A-Za-z][A-Za-z0-9_.]+\.indev",a.package):
        raise ValueError("isolated emulator and DEBUG application only")
    adb=["adb","-s",a.serial]
    def device(*args,check=True,timeout=30):
        return sp.run([*adb,*args],stdout=sp.PIPE,stderr=sp.PIPE,check=check,timeout=timeout)
    if device("shell","getprop","ro.kernel.qemu").stdout.strip()!=b"1":
        raise RuntimeError("requires isolated Android emulator")
    verify_archive(a.server.resolve(strict=True),True)
    cp=a.classpath.resolve(strict=True).read_text(encoding="utf8").strip()
    java=Path(os.environ["JAVA_HOME"])/"bin"/"java"
    output=a.output.resolve();output.mkdir(parents=True,exist_ok=True)
    tokens=[secrets.token_hex(32),secrets.token_hex(32)]
    env={k:v for k,v in os.environ.items() if not k.startswith("TPD_NATIVE_") and k!="TPD_GRAPHICAL_TEST_TOKEN"}
    with tempfile.TemporaryDirectory(prefix="tpd-device-smoke-") as temp:
        root=Path(temp);runtime=root/"runtime";runtime.mkdir()
        with zipfile.ZipFile(a.server) as bundle:
            for info in bundle.infolist():
                if not (runtime/info.filename).resolve().is_relative_to(runtime):raise RuntimeError("unsafe archive")
            bundle.extractall(runtime)
        desk=root/"desktop";desk.mkdir()
        server=peer=android=None;port=None;handles=[]
        logs=[]
        def launch(cmd,cwd,child_env,name):
            log=root/(name+".log");handle=log.open("wb");handles.append(handle);logs.append(log)
            return sp.Popen(cmd,cwd=cwd,env=child_env,stdout=handle,stderr=sp.STDOUT)
        def read_android(name):
            return read_device_proof(device,a.package,name)
        def signal_android(name):
            device("shell","run-as",a.package,"touch","files/coop-device-smoke/"+name)
        def wait_pair(name,deadline):
            while time.monotonic()<deadline:
                if any(proc.poll() is not None for proc in (server,peer,android)):
                    raise RuntimeError("actual client or authority exited before "+name)
                x=read_android(name);y=desk/name
                if x is not None and y.is_file():return parse_receipt(name,x),parse_receipt(name,y.read_bytes())
                time.sleep(.25)
            raise RuntimeError("real two-client "+name+" timeout")
        try:
            for apk in (a.apk,a.test_apk):device("install","-r","-t",str(apk.resolve(strict=True)),timeout=180)
            device("shell","pm","clear",a.package)
            server=launch([str(java),"-cp","lib/*","com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer",
                            "assets","room","0","123456789","WARRIOR","MAGE"],runtime,
                           dict(env,TPD_NATIVE_SLOT0_TOKEN=tokens[0],TPD_NATIVE_SLOT1_TOKEN=tokens[1]),"authority")
            deadline=time.monotonic()+45
            while time.monotonic()<deadline:
                if server.poll() is not None:raise RuntimeError("packaged local authority exited")
                m=re.search(rb"native authority listening on 127\.0\.0\.1:(\d+) \(loopback plaintext\)",logs[0].read_bytes())
                if m:port=int(m[1]);break
                time.sleep(.1)
            if port is None:raise RuntimeError("local authority port unavailable")
            device("reverse",f"tcp:{port}",f"tcp:{port}")
            peer=launch([str(java),"-cp",cp,"com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke",str(port),str(1-a.seat),str(desk),"android-peer"],
                        ROOT,dict(env,TPD_GRAPHICAL_TEST_TOKEN=tokens[1-a.seat]),"desktop")
            android=launch([*adb,"shell","am","instrument","-w","-r","-e","seat",str(a.seat),"-e","port",str(port),
                            "-e","token",tokens[a.seat],a.package+".test/com.shatteredpixel.shatteredpixeldungeon.android.CoopDeviceInstrumentation"],ROOT,env,"android")
            start=wait_pair("ready",time.monotonic()+90)
            if start[0]!=start[1]:raise AssertionError("different initial generated floor positions (Android %s; desktop %s)"%start)
            signal_android("go");(desk/"go").touch()
            x,y=wait_pair("done",time.monotonic()+90)
            android_row=x.split(",");desktop_row=y.split(",")
            if android_row[0]!=str(a.seat) or desktop_row[0]!=str(1-a.seat) or android_row[1:]!=desktop_row[1:] or any(i==j for i,j in zip(start[0].split(","),android_row[1:])):
                raise AssertionError("two actual client positions did not agree after both taps")
            png=read_android("gameplay.png")
            if not png or not png.startswith(b"\x89PNG\r\n\x1a\n"):raise AssertionError("Android framebuffer proof missing")
            (output/("android-seat-%d.png"%a.seat)).write_bytes(png)
            shutil.copyfile(desk/"gameplay.png",output/("desktop-seat-%d.png"%(1-a.seat)))
            signal_android("release");(desk/"release").touch()
            if android.wait(timeout=30)!=0 or peer.wait(timeout=30)!=0:raise AssertionError("actual client unsuccessful exit")
            if b"PASS real Android launcher" not in (root/"android.log").read_bytes() or b"INSTRUMENTATION_CODE: -1" not in (root/"android.log").read_bytes() or b"PASS real desktop graphical peer" not in (root/"desktop.log").read_bytes():
                raise AssertionError("actual client acceptance missing")
            (output/"PASS.txt").write_text("Real Android debug APK and independent desktop GL peer. Both native map taps committed.\n"+x+"\n"+y+"\n",encoding="utf8")
            print("PASS actual packaged Android/desktop two-seat native floor")
        except BaseException:
            for log in logs:
                safe=log.read_text(encoding="utf8",errors="replace")
                for token in tokens:safe=safe.replace(token,"[ephemeral token omitted]")
                print(log.name+"\n"+safe[-3500:])
            raise
        finally:
            for proc in (android,peer,server):stop(proc)
            for handle in handles:handle.close()
            if port is not None:device("reverse","--remove",f"tcp:{port}",check=False)
if __name__=="__main__":main()
