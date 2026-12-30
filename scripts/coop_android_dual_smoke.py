#!/usr/bin/env python3
"""Actual two Android DEBUG instrumentation APKs + same-build authority.
Only disposable CI emulators, pinned TLS over adb reverse, never production release or physical-device acceptance.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import math
import os
from pathlib import Path
import re
import secrets
import shlex
import subprocess
import tempfile
import time
import zipfile

from coop_build_verify import ROOT, digest, native_protocol_version, verify_archive
from coop_start_local_server import extract_runtime

PACKAGE = "com.Transform.Transformpixeldungeon.indev"
TEST_PACKAGE = PACKAGE + ".test"
RUNNER = "com.shatteredpixel.shatteredpixeldungeon.android.CoopAndroidInstrumentation"
ENTRY = "com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer"
PREFIX = "tpd-android-probe-"
DEVICE_PORT = 27182


def checked(cmd, *, env=None, input=None, cwd=None, timeout=60, allow_failure=False):
    p = subprocess.run([str(x) for x in cmd], input=input, stdout=subprocess.PIPE,
                       stderr=subprocess.PIPE, env=env, cwd=cwd, timeout=timeout)
    if not allow_failure and p.returncode:
        raise RuntimeError("A required Android/native probe command failed")
    return p


def adb(serial, *args, **kwargs):
    return checked(["adb", "-s", serial, *args], **kwargs)


def cleanup_adb(serial, *args, timeout=10):
    try:
        adb(serial, *args, allow_failure=True, timeout=timeout)
    except (OSError, subprocess.SubprocessError):
        pass


def app_file(serial, name, contents):
    if name not in {"invite", "go", "release"}:
        raise ValueError("Unsupported private test file")
    # No credentials as command arguments. Pipe private content to run-as on a
    # freshly installed, debuggable app; no production code reads these files.
    command = "run-as " + PACKAGE + " sh -c " + shlex.quote("mkdir -p files && (umask 077; cat > files/" + PREFIX + name + ")")
    adb(serial, "shell", "-T", command, input=contents)


def read_receipt(serial, name):
    if name not in {"ready", "committed"}:
        raise ValueError("Unsupported receipt")
    p = adb(serial, "exec-out", "run-as", PACKAGE, "cat", "files/" + PREFIX + name, allow_failure=True, timeout=10)
    if p.returncode:
        return None
    if len(p.stdout) > 10000:
        raise RuntimeError("Unexpected receipt length")
    try:
        data = json.loads(p.stdout)
    except (ValueError, UnicodeError):
        return None  # Atomic rename means a not-yet-created receipt is retried.
    if not isinstance(data, dict):
        raise RuntimeError("Invalid receipt")
    return data


def validate(data, slot, protocol, state):
    exact = {"state", "slot", "protocol", "stream", "revision", "generation", "sequence", "pending",
             "depth", "branch", "dueSlot", "actor", "peer", "nextTime"}
    if state == "wait-committed":
        exact |= {"beforeSequence", "beforeRevision", "beforeNextTime", "waitEventVisible"}
    if (set(data) != exact or data["slot"] != slot or data["protocol"] != protocol or data["state"] != state
            or data["depth"] != 1 or data["branch"] != 0 or not isinstance(data["stream"], str)
            or not re.fullmatch(r"[A-Za-z0-9_.:-]{1,64}", data["stream"])
            or any(type(data[k]) is not int for k in ("revision", "generation", "sequence", "pending", "dueSlot", "actor", "peer"))
            or data["revision"] < 0 or data["generation"] < 0 or data["sequence"] < -1
            or data["pending"] != -1 or data["dueSlot"] not in (-1, 0, 1)
            or data["actor"] <= 0 or data["peer"] <= 0 or data["actor"] == data["peer"]):
        raise RuntimeError("Invalid native Android frame receipt")
    if type(data["nextTime"]) not in (int,float) or not math.isfinite(data["nextTime"]):
        raise RuntimeError("Invalid actor clock")
    if state == "wait-committed":
        if (type(data["beforeNextTime"]) not in (int,float) or not math.isfinite(data["beforeNextTime"])
                or type(data["beforeSequence"]) is not int or type(data["beforeRevision"]) is not int
                or data["waitEventVisible"] is not True or data["sequence"] != data["beforeSequence"] + 1
                or data["revision"] <= data["beforeRevision"]
                or not data["nextTime"] > data["beforeNextTime"] + .0001):
            raise RuntimeError("Wait was not committed by the authority")
    return data


def paired(a, b):
    if not (a["stream"] == b["stream"] and a["depth"] == b["depth"] and a["branch"] == b["branch"]
            and a["generation"] == b["generation"] and a["actor"] == b["peer"] and b["actor"] == a["peer"]):
        raise RuntimeError("Android clients did not observe the same actual room and both actors")


def wait_receipt(serial, slot, protocol, name, phase, processes, authority, deadline):
    while time.monotonic() < deadline:
        if authority.poll() is not None or any(p.poll() is not None for p in processes):
            raise RuntimeError("Server or instrumentation ended before paired receipt")
        value = read_receipt(serial, name)
        if value is not None:
            return validate(value, slot, protocol, phase)
        time.sleep(.2)
    raise RuntimeError("Android paired receipt deadline exceeded")


def main():
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument("--commit", required=True)
    args.add_argument("--apk", type=Path, required=True)
    args.add_argument("--test-apk", type=Path, required=True)
    args.add_argument("--server", type=Path, required=True)
    args.add_argument("--sdk", type=Path, required=True)
    args.add_argument("--devices", nargs=2, required=True)
    args.add_argument("--receipt", type=Path, required=True)
    a = args.parse_args()
    if not re.fullmatch(r"[0-9a-f]{40}",a.commit) or checked(["git","rev-parse","HEAD"],cwd=ROOT).stdout.decode().strip()!=a.commit:
        raise ValueError("Probe source is not the exact requested commit")
    if a.receipt.exists() or len(set(a.devices))!=2 or any(not re.fullmatch(r"emulator-\d+", s) for s in a.devices):
        raise ValueError("Use two distinct disposable Android emulators and a new receipt")
    apk, test, server=(p.resolve(strict=True) for p in (a.apk,a.test_apk,a.server))
    verify_archive(apk, False)
    with zipfile.ZipFile(test) as z:
        if not {"AndroidManifest.xml","classes.dex"}.issubset(z.namelist()):
            raise RuntimeError("Instrumentation APK missing")
    verify_archive(server,True)
    aapt=a.sdk/"build-tools"/"33.0.1"/"aapt"
    app_badge=checked([aapt,"dump","badging",apk]).stdout.decode()
    test_badge=checked([aapt,"dump","badging",test]).stdout.decode()
    if (f"package: name='{PACKAGE}'" not in app_badge or "application-debuggable" not in app_badge
            or f"package: name='{TEST_PACKAGE}'" not in test_badge
            or f"instrumentation: name='{RUNNER}'" not in test_badge
            or f"targetPackage='{PACKAGE}'" not in test_badge):
        raise RuntimeError("Wrong build variant or instrumentation target")
    protocol=native_protocol_version()
    processes=[]; authority=None; serials=list(a.devices); installed=[]
    with tempfile.TemporaryDirectory(prefix="tpd-dual-android-private-") as directory:
        root=Path(directory)
        runtime=root/"runtime";runtime.mkdir()
        extract_runtime(server,runtime)
        password=secrets.token_urlsafe(48)
        tokens=[secrets.token_hex(32),secrets.token_hex(32)]
        key=root/"probe.p12"
        keyenv=dict(os.environ,TPD_ANDROID_PROBE_KEY_PASS=password)
        checked(["keytool","-genkeypair","-alias","probe","-keyalg","RSA","-keysize","2048","-validity","2",
                 "-dname","CN=TPD Android Local Probe","-storetype","PKCS12","-keystore",key,
                 "-storepass:env","TPD_ANDROID_PROBE_KEY_PASS","-keypass:env","TPD_ANDROID_PROBE_KEY_PASS"],env=keyenv)
        cert=checked(["keytool","-exportcert","-alias","probe","-keystore",key,"-storetype","PKCS12",
                      "-storepass:env","TPD_ANDROID_PROBE_KEY_PASS"],env=keyenv).stdout
        pin=hashlib.sha256(cert).hexdigest()
        env={k:v for k,v in os.environ.items() if not k.startswith("TPD_NATIVE_")}
        env.update(TPD_NATIVE_BIND="127.0.0.1",TPD_NATIVE_TLS_KEYSTORE=str(key),TPD_NATIVE_TLS_PASSWORD=password,
                   TPD_NATIVE_SLOT0_TOKEN=tokens[0],TPD_NATIVE_SLOT1_TOKEN=tokens[1])
        log=root/"server.log"
        try:
            with log.open("wb") as f:
                authority=subprocess.Popen(["java","-Dfile.encoding=UTF-8","-cp","lib/*",ENTRY,"assets",
                        str(root/"room"),"0","123456789","WARRIOR","MAGE"],cwd=runtime,env=env,stdout=f,stderr=subprocess.STDOUT)
            deadline=time.monotonic()+60
            port=None
            while time.monotonic()<deadline:
                if authority.poll() is not None:raise RuntimeError("Authority startup failed")
                found=re.search(rb"native authority listening on 127\.0\.0\.1:(\d+) \(TLS\)",log.read_bytes())
                if found:
                    port=int(found[1]);break
                time.sleep(.1)
            if port is None or not 1<=port<=65535:raise RuntimeError("TLS authority did not start")
            for slot,serial in enumerate(serials):
                if adb(serial,"shell","getprop","ro.kernel.qemu").stdout.strip()!=b"1":
                    raise RuntimeError("Physical devices are not this diagnostic's disposable target")
                if adb(serial,"shell","getprop","ro.build.version.sdk").stdout.strip()!=b"33":
                    raise RuntimeError("Expected Android API 33 emulator")
                if b"Success" not in adb(serial,"install",apk,timeout=120).stdout:
                    raise RuntimeError("App APK did not install")
                installed.append(serial)
                # AGP androidTest APK is testOnly; install it only on these
                # disposable emulator targets with adb's explicit test flag.
                if b"Success" not in adb(serial,"install","-t",test,timeout=120).stdout:
                    raise RuntimeError("Instrumentation APK did not install")
                # Clean only freshly installed disposable emulator app state.
                if b"Success" not in adb(serial,"shell","pm","clear",PACKAGE).stdout:
                    raise RuntimeError("Fresh app state could not be created")
                adb(serial,"reverse","tcp:"+str(DEVICE_PORT),"tcp:"+str(port))
                invite=f"TPD1|{protocol}|127.0.0.1|{DEVICE_PORT}|{slot}|{pin}|{tokens[slot]}\n".encode()
                app_file(serial,"invite",invite)
                print(f"Android emulator seat {slot+1}: actual app + test APK installed, TLS reverse configured",flush=True)
            for slot,serial in enumerate(serials):
                # Output stays inside disposable tempfile, no invitation/token on argv.
                capture=(root/f"seat-{slot}.log").open("wb")
                try:
                    p=subprocess.Popen(["adb","-s",serial,"shell","am","instrument","-w","-e","slot",str(slot),TEST_PACKAGE+"/"+RUNNER],
                                       stdout=capture,stderr=subprocess.STDOUT)
                    processes.append(p)
                finally:capture.close()
            deadline=time.monotonic()+230
            ready=[wait_receipt(s,i,protocol,"ready","ready",processes,authority,deadline) for i,s in enumerate(serials)]
            paired(ready[0],ready[1])
            first=ready[0]["dueSlot"]
            if first not in (0,1) or ready[1]["dueSlot"]!=first:
                raise RuntimeError("Native initial turn boundary not agreed")
            committed=[None,None]
            for slot in (first,1-first):
                app_file(serials[slot],"go",b"go\n")
                c=wait_receipt(serials[slot],slot,protocol,"committed","wait-committed",processes,authority,time.monotonic()+100)
                if c["beforeSequence"]!=ready[slot]["sequence"] or c["stream"]!=ready[slot]["stream"]:
                    raise RuntimeError("Unexpected action before real Wait click")
                committed[slot]=c
                print(f"Android emulator seat {slot+1}: menu clipboard TLS join and native Wait committed",flush=True)
            paired(committed[0],committed[1])
            if committed[1-first]["revision"]<=committed[first]["revision"]:
                raise RuntimeError("Wait commits were not in authoritative order")
            for s in serials:app_file(s,"release",b"release\n")
            for i,p in enumerate(processes):
                p.wait(timeout=45)
                report=(root/f"seat-{i}.log").read_bytes()
                if p.returncode or b"INSTRUMENTATION_CODE: -1" not in report or f"TPD_ANDROID_COOP_PASS=seat-{i}".encode() not in report:
                    # Print only the instrumented phase/safe error class, not raw logs.
                    safe=re.search(rb"TPD_ANDROID_COOP_FAILURE=([A-Za-z0-9_:-]{1,96})",report)
                    if safe: print("Android seat failure stage:",safe[1].decode("ascii"),flush=True)
                    raise RuntimeError("Instrumentation did not finish successfully")
            receipt={"schema":1,"commit":a.commit,"protocol":protocol,"apkSha256":digest(apk),
                     "testApkSha256":digest(test),"serverSha256":digest(server),"androidApi":33,
                     "status":"passed-two-android-emulator-native-tls-wait","realAndroidEmulators":2,
                     "twoPhysicalAndroidDeviceAcceptance":False,"releaseReady":False,"deploymentAllowed":False,
                     "onboardingViaRealMenu":True,"tlsPinned":True,"bothNativeWaitCommitted":True,
                     "seats":committed}
            with a.receipt.open("x",encoding="utf-8") as f:json.dump(receipt,f,indent=2);f.write("\n")
            print("PASS actual two Android emulators with same native authority (not physical acceptance)",flush=True)
        finally:
            for i,p in enumerate(processes):
                report=root/f"seat-{i}.log"
                if report.is_file():
                    safe=re.search(rb"TPD_ANDROID_COOP_FAILURE=([A-Za-z0-9_:-]{1,96})",report.read_bytes())
                    if safe: print("Android seat failure stage:",safe[1].decode("ascii"),flush=True)
                if p.poll() is None:
                    cleanup_adb(serials[i],"shell","am","force-stop",PACKAGE)
                    p.terminate()
                    try:p.wait(timeout=10)
                    except subprocess.TimeoutExpired:p.kill();p.wait()
            for s in installed:
                cleanup_adb(s,"reverse","--remove","tcp:"+str(DEVICE_PORT))
                cleanup_adb(s,"shell","pm","clear",PACKAGE,timeout=20)
                cleanup_adb(s,"uninstall",TEST_PACKAGE,timeout=20)
                cleanup_adb(s,"uninstall",PACKAGE,timeout=20)
            if authority is not None and authority.poll() is None:
                authority.terminate()
                try:authority.wait(timeout=10)
                except subprocess.TimeoutExpired:authority.kill();authority.wait()


if __name__=="__main__":
    try:main()
    except (OSError,ValueError,RuntimeError,subprocess.SubprocessError) as e:
        # The allowed exception classes may include command arguments. Give only
        # a generic type; no secrets, private server logs or clipboard contents.
        print("Dual Android probe did not pass:",type(e).__name__)
        raise SystemExit(1)
