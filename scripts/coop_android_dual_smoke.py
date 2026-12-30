#!/usr/bin/env python3
"""Actual two Android instrumentation APKs + same-build authority.
Debug or disposable-signed nondebuggable co-op, pinned TLS over adb reverse.
Only disposable CI emulators; never production release or physical-device acceptance.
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

DEBUG_PACKAGE = "com.Transform.Transformpixeldungeon.indev"
RELEASE_PACKAGE = "com.Transform.Transformpixeldungeon.coop"
PACKAGE = DEBUG_PACKAGE
TEST_PACKAGE = PACKAGE + ".test"
RELEASE_PROBE = False
ADB_BINARY = None
MAILBOX_CLASS = "com.shatteredpixel.shatteredpixeldungeon.android.CoopAndroidProbeMailbox"
RUNNER = "com.shatteredpixel.shatteredpixeldungeon.android.CoopAndroidInstrumentation"
ENTRY = "com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer"
PREFIX = "tpd-android-probe-"
DEVICE_PORT = 27182
PROBE_PHASE = "argument-parse"
# Fixed categories only; no raw command arguments, outputs, paths or secrets.
COMMAND_ERRORS = (
    (b"INSTALL_FAILED_INSUFFICIENT_STORAGE", "install-storage"),
    (b"INSTALL_FAILED_UPDATE_INCOMPATIBLE", "install-signature-conflict"),
    (b"INSTALL_FAILED_VERSION_DOWNGRADE", "install-version"),
    (b"INSTALL_FAILED_NO_MATCHING_ABIS", "install-abi"),
    (b"INSTALL_FAILED_TEST_ONLY", "install-test-only"),
    (b"INSTALL_FAILED_INVALID_APK", "install-invalid-apk"),
    (b"INSTALL_FAILED_MISSING_SHARED_LIBRARY", "install-missing-library"),
    (b"INSTALL_FAILED_USER_RESTRICTED", "install-restricted"),
    (b"INSTALL_PARSE_FAILED_NO_CERTIFICATES", "install-certificates"),
    (b"INSTALL_PARSE_FAILED_MANIFEST_MALFORMED", "install-manifest"),
    (b"device offline", "adb-offline"),
    (b"device not found", "adb-device-missing"),
    (b"package not debuggable", "run-as-not-debuggable"),
    (b"unknown package", "package-missing"),
    (b"no devices/emulators found", "adb-no-devices"),
    (b"SecurityException", "android-security-rejection"),
)


def phase(name):
    global PROBE_PHASE
    if not re.fullmatch(r"[a-z0-9-]{1,64}",name):
        raise ValueError("Unsafe phase identifier")
    PROBE_PHASE=name
    print("Android probe phase:",name,flush=True)


def command_error(stdout,stderr):
    for marker,code in COMMAND_ERRORS:
        if marker in stdout or marker in stderr:return code
    return "command-failed"


def checked(cmd, *, env=None, input=None, cwd=None, timeout=60, allow_failure=False):
    p = subprocess.run([str(x) for x in cmd], input=input, stdout=subprocess.PIPE,
                       stderr=subprocess.PIPE, env=env, cwd=cwd, timeout=timeout)
    if not allow_failure and p.returncode:
        print("Android probe command failure:",command_error(p.stdout,p.stderr),flush=True)
        raise RuntimeError("A required Android/native probe command failed")
    return p


def adb(serial, *args, **kwargs):
    if ADB_BINARY is None:
        raise RuntimeError("Android SDK adb not initialized")
    return checked([ADB_BINARY, "-s", serial, *args], **kwargs)


def verify_emulator_identity(serial):
    # Require the real host emulator console's exact disposable AVD identity.
    expected="tpd-pair-"+serial.removeprefix("emulator-")
    names=adb(serial,"emu","avd","name").stdout.decode("ascii").strip().splitlines()
    if [n.strip() for n in names] not in ([expected],[expected,"OK"]):
        raise RuntimeError("Wrong disposable AVD console identity")
    # Some emulator images moved the legacy property to the boot namespace.
    legacy=adb(serial,"shell","getprop","ro.kernel.qemu").stdout.strip()
    boot=adb(serial,"shell","getprop","ro.boot.qemu").stdout.strip()
    if b"1" not in (legacy,boot):
        raise RuntimeError("Physical device or missing emulator system property")


def verify_fresh_probe_device(serial):
    # Owner-local acceptance may run on independently created emulators. Never
    # clear, upgrade or uninstall a pre-existing co-op app or reverse mapping.
    packages=adb(serial,"shell","pm","list","packages").stdout.decode("ascii").splitlines()
    if not packages or not any(row.startswith("package:") for row in packages):
        raise RuntimeError("Could not verify a fresh disposable Android instance")
    names={row.strip().removeprefix("package:") for row in packages}
    if PACKAGE in names or TEST_PACKAGE in names:
        raise RuntimeError("Pre-existing app/test package; use a new disposable AVD")
    mappings=adb(serial,"reverse","--list").stdout.decode("ascii").splitlines()
    if any("tcp:"+str(DEVICE_PORT) in row.split() for row in mappings):
        raise RuntimeError("Pre-existing probe port forwarding; use a fresh disposable AVD")


def verify_instrumentation_manifest(tree):
    # aapt dump badging doesn't reliably report instrumentation. Validate the
    # compiled AndroidManifest.xml tree from the same SDK aapt instead. Only
    # accept two exact literal attributes on one real instrumentation element.
    lines=[line.expandtabs(8) for line in tree.splitlines()]
    if not any(re.fullmatch(r" *N: android=http://schemas\.android\.com/apk/res/android *",line) for line in lines):
        raise RuntimeError("Missing Android manifest namespace")
    starts=[]
    for i,line in enumerate(lines):
        m=re.fullmatch(r"( *)E: instrumentation(?: \(line=\d+\))? *",line)
        if m:starts.append((i,len(m[1])))
    if len(starts)!=1:
        raise RuntimeError("Expected one compiled instrumentation element")
    start,indent=starts[0]
    attrs={}
    for line in lines[start+1:]:
        if not line.strip():continue
        depth=len(line)-len(line.lstrip(" "))
        # Attribute rows precede child elements; never collect attributes from
        # a nested child, another element or a different instrumentation.
        if depth<=indent or line.lstrip(" ").startswith("E:"):break
        field=re.fullmatch(r' *A: android:(name|targetPackage)(?:\(0x[0-9a-fA-F]+\))?="([^"\r\n]+)"(?: \(Raw: "([^"\r\n]*)"\))? *',line)
        if field:
            name,value,raw=field.groups()
            if name in attrs or raw is not None and raw!=value:
                raise RuntimeError("Ambiguous instrumentation attribute")
            attrs[name]=value
    if attrs!={"name":RUNNER,"targetPackage":PACKAGE}:
        raise RuntimeError("Wrong compiled instrumentation runner or target")


def verify_mailbox_manifest(tree):
    # Check the literal compiled declaration, not a substring elsewhere in the
    # manifest. Exported is required for the disposable shell transport; caller
    # UID and signing checks in the test-only provider enforce access.
    lines=[line.expandtabs(8) for line in tree.splitlines()]
    matches=[]
    for i,line in enumerate(lines):
        m=re.fullmatch(r"( *)E: provider(?: \(line=\d+\))? *",line)
        if not m:continue
        attrs={}
        for field in lines[i+1:]:
            if not field.strip():continue
            if len(field)-len(field.lstrip(" "))<=len(m[1]) or field.lstrip(" ").startswith("E:"):break
            a=re.fullmatch(r" *A: android:(name|authorities|exported|grantUriPermissions)(?:\(0x[0-9a-fA-F]+\))?=(.+?) *",field)
            if a:
                if a[1] in attrs:raise RuntimeError("Ambiguous test provider manifest")
                attrs[a[1]]=a[2]
        def literal(name,value):
            return attrs.get(name) in ('"'+value+'"', '"'+value+'" (Raw: "'+value+'")')
        if literal("name",MAILBOX_CLASS) or literal("authorities",TEST_PACKAGE+".tpd-probe"):
            if (not literal("name",MAILBOX_CLASS) or not literal("authorities",TEST_PACKAGE+".tpd-probe")
                    or attrs.get("exported")!="(type 0x12)0xffffffff"
                    or attrs.get("grantUriPermissions")!="(type 0x12)0x0"):
                raise RuntimeError("Wrong compiled test provider identity or permissions")
            matches.append(attrs)
    if len(matches)!=1:raise RuntimeError("Expected one complete test-only mailbox declaration")


def verify_installed_instrumentation(listing):
    expected=f"instrumentation:{TEST_PACKAGE}/{RUNNER} (target={PACKAGE})"
    rows=[line.strip() for line in listing.splitlines()]
    own=[line for line in rows if line.startswith(f"instrumentation:{TEST_PACKAGE}/")]
    if own!=[expected]:
        raise RuntimeError("Expected exact registered test runner and target")


def cleanup_adb(serial, *args, timeout=10):
    try:
        adb(serial, *args, allow_failure=True, timeout=timeout)
    except (OSError, subprocess.SubprocessError):
        pass


def app_file(serial, name, contents):
    if name not in {"invite", "go", "release", "finish"}:
        raise ValueError("Unsupported private test file")
    # No secret as a command argument; test-only file or private provider.
    if RELEASE_PROBE:
        p=adb(serial,"shell","-T","content","write","--uri",mailbox_uri(name),"--user","0",input=contents)
        if p.stdout.strip() or p.stderr.strip():raise RuntimeError("Unexpected mailbox transfer output")
    else:
        command = "run-as " + PACKAGE + " sh -c " + shlex.quote("mkdir -p files && (umask 077; cat > files/" + PREFIX + name + ")")
        adb(serial, "shell", "-T", command, input=contents)


def mailbox_uri(name):
    if name not in {"invite","go","release","finish","ready","committed","released"}:
        raise ValueError("Unsupported mailbox entry")
    return "content://"+TEST_PACKAGE+".tpd-probe/"+name


def denied_mailbox_shell_access(serial):
    # The shell may submit inputs and read final receipts, never read inviting
    # credentials or forge receipts. Verify both denied operations on device.
    read=adb(serial,"exec-out","content","read","--uri",mailbox_uri("invite"),"--user","0",allow_failure=True)
    write=adb(serial,"shell","-T","content","write","--uri",mailbox_uri("ready"),"--user","0",input=b"not-a-receipt",allow_failure=True)
    for attempt in (read,write):
        if b"SecurityException" not in attempt.stdout+attempt.stderr:
            raise RuntimeError("Expected explicit denial of unauthorized mailbox shell operation")


def read_receipt(serial, name, timeout=10):
    if name not in {"ready", "committed", "released"}:
        raise ValueError("Unsupported receipt")
    p = (adb(serial,"exec-out","content","read","--uri",mailbox_uri(name),"--user","0",allow_failure=True,timeout=timeout)
         if RELEASE_PROBE else adb(serial,"exec-out","run-as",PACKAGE,"cat","files/"+PREFIX+name,allow_failure=True,timeout=timeout))
    if RELEASE_PROBE and b"SecurityException" in p.stdout+p.stderr:
        # Missing not-yet-published receipt is retryable, but an explicit
        # provider authorization failure is never a transient absence.
        raise RuntimeError("Private receipt provider authorization failed")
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
             "depth", "branch", "dueSlot", "actor", "peer", "nextTime", "epoch"}
    movement=state in {"move-ready","cell-committed","cell-released"}
    committed=state in {"wait-committed","cell-committed","cell-released"}
    if movement:
        exact |= {"width","height","ownCell","peerCell","hardcore","personalMaskSha","renderMaskSha"}
    if committed:
        exact |= {"beforeSequence", "beforeRevision", "beforeNextTime", "commitStream", "commitGeneration",
                  "commitEpoch", "commitRevision", "commitSequence", "commitActor", "commitKind", "commitNextTime",
                  "exactAuthorityCellReceipt" if movement else "exactAuthorityWaitReceipt"}
        if movement:exact|={"beforeCell","plannedCell"}
    if state=="cell-released":
        exact|={"seenRevision","seenOwnCell","seenPeerCell","seenPersonalMaskSha","seenRenderMaskSha"}
    if (set(data) != exact or data["slot"] != slot or data["protocol"] != protocol or data["state"] != state
            or data["depth"] != 1 or data["branch"] != 0 or not isinstance(data["stream"], str)
            or not re.fullmatch(r"[A-Za-z0-9_.:-]{1,64}", data["stream"])
            or any(type(data[k]) is not int for k in ("slot", "protocol", "depth", "branch", "revision", "generation", "epoch", "sequence", "pending", "dueSlot", "actor", "peer"))
            or data["revision"] < 0 or data["generation"] < 0 or data["epoch"] < 0 or data["sequence"] < -1
            or data["pending"] != -1 or data["dueSlot"] not in (-1, 0, 1)
            or data["actor"] <= 0 or data["peer"] <= 0 or data["actor"] == data["peer"]):
        raise RuntimeError("Invalid native Android frame receipt")
    if type(data["nextTime"]) not in (int,float) or not math.isfinite(data["nextTime"]):
        raise RuntimeError("Invalid actor clock")
    if movement:
        if (type(data["width"]) is not int or type(data["height"]) is not int
                or not 0<data["width"]*data["height"]<=100000
                or data["width"]<=0 or data["height"]<=0 or type(data["hardcore"]) is not bool
                or any(type(data[k]) is not int or not 0<=data[k]<data["width"]*data["height"] for k in ("ownCell","peerCell"))
                or data["ownCell"]==data["peerCell"]
                or any(not isinstance(data[k],str) or not re.fullmatch(r"[0-9a-f]{64}",data[k]) for k in ("personalMaskSha","renderMaskSha"))
                or data["hardcore"] and data["personalMaskSha"]!=data["renderMaskSha"]):
            raise RuntimeError("Invalid native move/mode receipt")
    if committed:
        if (type(data["beforeNextTime"]) not in (int,float) or not math.isfinite(data["beforeNextTime"])
                or type(data["beforeSequence"]) is not int or type(data["beforeRevision"]) is not int
                or data["beforeSequence"] < -1 or data["beforeRevision"] < 0
                or data["exactAuthorityCellReceipt" if movement else "exactAuthorityWaitReceipt"] is not True
                or data["sequence"] != data["beforeSequence"] + 1
                or any(type(data[k]) is not int for k in ("commitGeneration", "commitEpoch", "commitSequence", "commitRevision", "commitActor"))
                or data["commitKind"] != ("CELL" if movement else "WAIT") or data["commitStream"] != data["stream"]
                or data["commitGeneration"] != data["generation"] or data["commitEpoch"] != data["epoch"]
                or data["commitSequence"] != data["sequence"] or data["commitActor"] != data["actor"]
                or not data["beforeRevision"] < data["commitRevision"] <= data["revision"]
                or type(data["commitNextTime"]) not in (int,float) or not math.isfinite(data["commitNextTime"])
                or not data["beforeNextTime"] + .0001 < data["commitNextTime"] <= data["nextTime"]):
            raise RuntimeError("Native action was not committed by the authority")
        if movement:
            w,h=data["width"],data["height"]
            before,planned=data["beforeCell"],data["plannedCell"]
            if (type(before) is not int or type(planned) is not int or not 0<=before<w*h
                    or not 0<=planned<w*h or planned!=data["ownCell"] or before==planned
                    or max(abs(before%w-planned%w),abs(before//w-planned//w))!=1):
                raise RuntimeError("Actual map pointer did not commit one adjacent step")
    if state=="cell-released":
        if (type(data["seenRevision"]) is not int or data["seenRevision"]<data["revision"]
                or type(data["seenOwnCell"]) is not int or data["seenOwnCell"]!=data["ownCell"]
                or type(data["seenPeerCell"]) is not int or not 0<=data["seenPeerCell"]<data["width"]*data["height"]
                or data["seenPeerCell"]==data["seenOwnCell"]
                or any(not isinstance(data[k],str) or not re.fullmatch(r"[0-9a-f]{64}",data[k]) for k in ("seenPersonalMaskSha","seenRenderMaskSha"))
                or data["hardcore"] and data["seenPersonalMaskSha"]!=data["seenRenderMaskSha"]):
            raise RuntimeError("Invalid final connected move observation")
    return data


def paired(a, b):
    if not (a["stream"] == b["stream"] and a["depth"] == b["depth"] and a["branch"] == b["branch"]
            and a["generation"] == b["generation"] and a["epoch"] == b["epoch"] and a["actor"] == b["peer"] and b["actor"] == a["peer"]):
        raise RuntimeError("Android clients did not observe the same actual room and both actors")


def wait_receipt(serial, slot, protocol, name, phase, processes, authority, deadline):
    def live():
        if authority.poll() is not None or any(p.poll() is not None for p in processes):
            raise RuntimeError("Server or instrumentation ended before paired receipt")
    while time.monotonic() < deadline:
        live()
        # Android's nondebug content command launches a framework process;
        # under two concurrent emulators one observed lookup exceeded 10s.
        # Polling has the SAME absolute deadline, never retries login/WAIT or
        # accepts a late/invalid receipt, and checks both processes after each
        # lookup. A single slow host read is not a failed authority action.
        remaining=deadline-time.monotonic()
        if remaining<=0:break
        try:
            value=read_receipt(serial,name,timeout=min(30 if RELEASE_PROBE else 10,remaining))
        except subprocess.TimeoutExpired:
            live()
            if not RELEASE_PROBE:raise
            if time.monotonic()>=deadline:break
            print("Android private receipt lookup timed out within unchanged deadline",flush=True)
            continue
        live()
        if time.monotonic()>=deadline:break
        if value is not None:
            return validate(value,slot,protocol,phase)
        time.sleep(min(.2,max(0,deadline-time.monotonic())))
    raise RuntimeError("Android paired receipt deadline exceeded")


def paired_release_barrier(serials, protocol, committed, processes, authority, movement=False):
    # Phase 1: both acknowledgments must be written by still-connected
    # instrumentation and exactly match their prior validated WAIT receipts.
    # The host may not permit either process to finish before BOTH pass.
    deadline=time.monotonic()+100
    for i,s in enumerate(serials):
        phase(f"seat{i}-release-barrier")
        app_file(s,"release",b"release\n")
    acknowledgments=[]
    for i,s in enumerate(serials):
        phase(f"seat{i}-connected-release-ack")
        r=wait_receipt(s,i,protocol,"released","cell-released" if movement else "wait-committed",processes,authority,deadline)
        if movement:
            original={k:v for k,v in r.items() if not k.startswith("seen")}
            original["state"]="cell-committed"
            if original!=committed[i] or r["seenPeerCell"]!=committed[1-i]["ownCell"]:
                raise RuntimeError("Both clients did not observe the other committed native move")
        elif r!=committed[i]:raise RuntimeError("Release acknowledgment differs from exact WAIT receipt")
        acknowledgments.append(r)
    paired(*acknowledgments)
    if movement:
        a,b=acknowledgments
        if (a["seenRevision"]!=b["seenRevision"] or a["seenRevision"]<max(c["commitRevision"] for c in committed)
                or a["hardcore"]!=b["hardcore"]
                or not a["hardcore"] and a["seenRenderMaskSha"]!=b["seenRenderMaskSha"]):
            raise RuntimeError("Both clients did not settle on the same native movement/mode frame")
    if authority.poll() is not None or any(p.poll() is not None for p in processes):
        raise RuntimeError("Process exited before both connected release acknowledgments")
    # Phase 2: acceptance boundary is now proven for both, so sequential
    # finish transfers may intentionally let the other process disconnect.
    for i,s in enumerate(serials):
        phase(f"seat{i}-finish-barrier")
        app_file(s,"finish",b"finish\n")
    return acknowledgments


def main():
    global PACKAGE,TEST_PACKAGE,RELEASE_PROBE,ADB_BINARY
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument("--commit", required=True)
    args.add_argument("--apk", type=Path, required=True)
    args.add_argument("--test-apk", type=Path, required=True)
    args.add_argument("--server", type=Path, required=True)
    args.add_argument("--sdk", type=Path, required=True)
    args.add_argument("--devices", nargs=2, required=True)
    args.add_argument("--receipt", type=Path, required=True)
    args.add_argument("--variant", choices=("debug","coop-release"), default="debug")
    signing = args.add_mutually_exclusive_group()
    signing.add_argument("--disposable-signer-sha256")
    signing.add_argument("--owner-signer-sha256",
                         help="Pinned persistent owner fingerprint; raw measurement only, not acceptance")
    args.add_argument("--move-probe",action="store_true",help="Isolated diagnostic: actual map pointer movement, not owner acceptance")
    args.add_argument("--hardcore",action="store_true",help="Use a genuine hardcore room in the isolated move diagnostic")
    a = args.parse_args()
    if a.hardcore and not a.move_probe or a.move_probe and (a.variant!="coop-release" or not a.disposable_signer_sha256 or a.owner_signer_sha256):
        raise ValueError("Move diagnostic requires disposable nondebuggable signing; no owner acceptance substitution")
    if any(os.environ.get(k) for k in ("ADB_SERVER_SOCKET","ANDROID_ADB_SERVER_ADDRESS",
                                      "ANDROID_ADB_SERVER_PORT","ADB_SERVER_PORT")):
        raise ValueError("A standard local adb server is required")
    a.sdk = a.sdk.resolve(strict=True)
    ADB_BINARY = a.sdk/"platform-tools"/"adb"
    if not ADB_BINARY.is_file() or not os.access(ADB_BINARY, os.X_OK):
        raise ValueError("Linux Android SDK platform-tools/adb is required")
    signer = a.disposable_signer_sha256 or a.owner_signer_sha256
    RELEASE_PROBE=a.variant=="coop-release"
    PACKAGE=RELEASE_PACKAGE if RELEASE_PROBE else DEBUG_PACKAGE
    TEST_PACKAGE=PACKAGE+".test"
    if RELEASE_PROBE:
        if not re.fullmatch(r"[0-9a-f]{64}",signer or ""):
            raise ValueError("Exact signing identity required")
    elif signer is not None:
        raise ValueError("Debug probe does not use release test signing")
    phase("fixed-source-identity")
    if not re.fullmatch(r"[0-9a-f]{40}",a.commit) or checked(["git","rev-parse","HEAD"],cwd=ROOT).stdout.decode().strip()!=a.commit:
        raise ValueError("Probe source is not the exact requested commit")
    if a.receipt.exists() or len(set(a.devices))!=2 or any(not re.fullmatch(r"emulator-\d+", s) for s in a.devices):
        raise ValueError("Use two distinct disposable Android emulators and a new receipt")
    phase("resolve-exact-build")
    apk, test, server=(p.resolve(strict=True) for p in (a.apk,a.test_apk,a.server))
    phase("verify-app-apk")
    verify_archive(apk, False)
    phase("verify-test-apk")
    with zipfile.ZipFile(test) as z:
        if not {"AndroidManifest.xml","classes.dex"}.issubset(z.namelist()):
            raise RuntimeError("Instrumentation APK missing")
    phase("verify-server-zip")
    verify_archive(server,True)
    aapt=a.sdk/"build-tools"/"33.0.1"/"aapt"
    phase("aapt-app-badging")
    app_badge=checked([aapt,"dump","badging",apk]).stdout.decode()
    phase("aapt-test-badging")
    test_badge=checked([aapt,"dump","badging",test]).stdout.decode()
    for label,valid in (
            ("aapt-main-package",f"package: name='{PACKAGE}'" in app_badge),
            ("aapt-main-nondebuggable" if RELEASE_PROBE else "aapt-main-debuggable",
             ("application-debuggable" in app_badge) == (not RELEASE_PROBE)),
            ("aapt-test-package",f"package: name='{TEST_PACKAGE}'" in test_badge)):
        phase(label)
        if not valid:raise RuntimeError("Wrong build variant or instrumentation package")
    phase("aapt-test-manifest-xmltree")
    tree=checked([aapt,"dump","xmltree",test,"AndroidManifest.xml"]).stdout.decode()
    phase("aapt-test-runner-and-target")
    verify_instrumentation_manifest(tree)
    if RELEASE_PROBE:
        phase("release-test-provider-only")
        verify_mailbox_manifest(tree)
        app_tree=checked([aapt,"dump","xmltree",apk,"AndroidManifest.xml"]).stdout.decode()
        if MAILBOX_CLASS in app_tree or TEST_PACKAGE+".tpd-probe" in app_tree or RUNNER in app_tree:
            raise RuntimeError("Test provider or runner accidentally included in production manifest")
        # Production APK must not contain either test class even without a manifest entry.
        with zipfile.ZipFile(apk) as z:
            descriptors=[("L"+c.replace(".","/")+";").encode() for c in (MAILBOX_CLASS,RUNNER)]
            for name in z.namelist():
                if re.fullmatch(r"classes[0-9]*\.dex",name):
                    data=z.read(name)
                    if any(d in data for d in descriptors):raise RuntimeError("Test class in production APK")
        phase("release-same-signer")
        apksigner=a.sdk/"build-tools"/"33.0.1"/"apksigner"
        for path in (apk,test):
            report=checked([apksigner,"verify","--verbose","--print-certs",path]).stdout.decode()
            fingerprints=re.findall(r"Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-f]{64})",report)
            if fingerprints != [signer]:
                raise RuntimeError("App and test APK must have one exact signer")
    phase("native-protocol-source")
    protocol=native_protocol_version()
    processes=[]; authority=None; serials=list(a.devices); installed=[]
    with tempfile.TemporaryDirectory(prefix="tpd-dual-android-private-") as directory:
        root=Path(directory)
        runtime=root/"runtime";runtime.mkdir()
        phase("extract-private-runtime")
        extract_runtime(server,runtime)
        password=secrets.token_urlsafe(48)
        tokens=[secrets.token_hex(32),secrets.token_hex(32)]
        key=root/"probe.p12"
        keyenv=dict(os.environ,TPD_ANDROID_PROBE_KEY_PASS=password)
        phase("create-disposable-tls-key")
        checked(["keytool","-genkeypair","-alias","probe","-keyalg","RSA","-keysize","2048","-validity","2",
                 "-dname","CN=TPD Android Local Probe","-storetype","PKCS12","-keystore",key,
                 "-storepass:env","TPD_ANDROID_PROBE_KEY_PASS","-keypass:env","TPD_ANDROID_PROBE_KEY_PASS"],env=keyenv)
        phase("derive-disposable-cert-pin")
        cert=checked(["keytool","-exportcert","-alias","probe","-keystore",key,"-storetype","PKCS12",
                      "-storepass:env","TPD_ANDROID_PROBE_KEY_PASS"],env=keyenv).stdout
        pin=hashlib.sha256(cert).hexdigest()
        env={k:v for k,v in os.environ.items() if not k.startswith("TPD_NATIVE_")}
        env.update(TPD_NATIVE_BIND="127.0.0.1",TPD_NATIVE_TLS_KEYSTORE=str(key),TPD_NATIVE_TLS_PASSWORD=password,
                   TPD_NATIVE_SLOT0_TOKEN=tokens[0],TPD_NATIVE_SLOT1_TOKEN=tokens[1])
        log=root/"server.log"
        try:
            phase("start-loopback-tls-authority")
            with log.open("wb") as f:
                authority=subprocess.Popen(["java","-Dfile.encoding=UTF-8","-cp","lib/*",ENTRY,"assets",
                        str(root/"room"),"0","123456789","WARRIOR","MAGE"]+
                        (["HARDCORE" if a.hardcore else "NORMAL"] if a.move_probe else []),
                        cwd=runtime,env=env,stdout=f,stderr=subprocess.STDOUT)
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
                phase(f"seat{slot}-avd-console-and-props")
                verify_emulator_identity(serial)
                phase(f"seat{slot}-api33")
                if adb(serial,"shell","getprop","ro.build.version.sdk").stdout.strip()!=b"33":
                    raise RuntimeError("Expected Android API 33 emulator")
                phase(f"seat{slot}-fresh-device-check")
                verify_fresh_probe_device(serial)
                phase(f"seat{slot}-app-install")
                if b"Success" not in adb(serial,"install",apk,timeout=120).stdout:
                    raise RuntimeError("App APK did not install")
                installed.append(serial)
                # AGP androidTest APK is testOnly; install it only on these
                # disposable emulator targets with adb's explicit test flag.
                phase(f"seat{slot}-instrument-apk-install")
                if b"Success" not in adb(serial,"install","-t",test,timeout=120).stdout:
                    raise RuntimeError("Instrumentation APK did not install")
                phase(f"seat{slot}-registered-test-runner")
                listing=adb(serial,"shell","pm","list","instrumentation").stdout.decode()
                verify_installed_instrumentation(listing)
                # Clean only freshly installed disposable emulator app state.
                phase(f"seat{slot}-fresh-app-state")
                if b"Success" not in adb(serial,"shell","pm","clear",PACKAGE).stdout:
                    raise RuntimeError("Fresh app state could not be created")
                phase(f"seat{slot}-adb-reverse")
                adb(serial,"reverse","tcp:"+str(DEVICE_PORT),"tcp:"+str(port))
                phase(f"seat{slot}-private-invite")
                invite=f"TPD1|{protocol}|127.0.0.1|{DEVICE_PORT}|{slot}|{pin}|{tokens[slot]}\n".encode()
                app_file(serial,"invite",invite)
                if RELEASE_PROBE:
                    phase(f"seat{slot}-mailbox-shell-denial")
                    denied_mailbox_shell_access(serial)
                print(f"Android emulator seat {slot+1}: actual app + test APK installed, TLS reverse configured",flush=True)
            for slot,serial in enumerate(serials):
                # Output stays inside disposable tempfile, no invitation/token on argv.
                phase(f"seat{slot}-instrument-start")
                capture=(root/f"seat-{slot}.log").open("wb")
                try:
                    instrument=[str(ADB_BINARY),"-s",serial,"shell","am","instrument","-w","-e","slot",str(slot)]
                    if a.move_probe:instrument+=["-e","moveProbe","1","-e","hardcore","1" if a.hardcore else "0"]
                    p=subprocess.Popen(instrument+[TEST_PACKAGE+"/"+RUNNER],
                                       stdout=capture,stderr=subprocess.STDOUT)
                    processes.append(p)
                finally:capture.close()
            deadline=time.monotonic()+230
            ready=[]
            for i,s in enumerate(serials):
                phase(f"seat{i}-native-menu-tls-ready")
                ready.append(wait_receipt(s,i,protocol,"ready","move-ready" if a.move_probe else "ready",processes,authority,deadline))
            phase("paired-initial-turn")
            paired(ready[0],ready[1])
            if a.move_probe and (any(f["hardcore"]!=a.hardcore for f in ready)
                    or ready[0]["ownCell"]!=ready[1]["peerCell"] or ready[1]["ownCell"]!=ready[0]["peerCell"]
                    or ready[0]["width"]!=ready[1]["width"] or ready[0]["height"]!=ready[1]["height"]):
                raise RuntimeError("Actual initial movement/mode world disagrees between seats")
            first=ready[0]["dueSlot"]
            if first not in (0,1) or ready[1]["dueSlot"]!=first:
                raise RuntimeError("Native initial turn boundary not agreed")
            committed=[None,None]
            for slot in (first,1-first):
                phase(f"seat{slot}-real-map-pointer" if a.move_probe else f"seat{slot}-real-wait-click")
                app_file(serials[slot],"go",b"go\n")
                c=wait_receipt(serials[slot],slot,protocol,"committed","cell-committed" if a.move_probe else "wait-committed",processes,authority,time.monotonic()+100)
                if (c["beforeSequence"]!=ready[slot]["sequence"] or c["stream"]!=ready[slot]["stream"]
                        or c["epoch"]!=ready[slot]["epoch"] or c["generation"]!=ready[slot]["generation"]
                        or c["actor"]!=ready[slot]["actor"] or c["peer"]!=ready[slot]["peer"]
                        or c["beforeRevision"]<ready[slot]["revision"] or c["beforeNextTime"]<ready[slot]["nextTime"]):
                    raise RuntimeError("Unexpected action before real native action")
                if a.move_probe and (c["beforeCell"]!=ready[slot]["ownCell"] or c["hardcore"]!=a.hardcore
                        or c["width"]!=ready[slot]["width"] or c["height"]!=ready[slot]["height"]):
                    raise RuntimeError("Actual move did not start from initial authenticated actor position")
                committed[slot]=c
                print(f"Android emulator seat {slot+1}: menu clipboard TLS join and native {'map-pointer CELL' if a.move_probe else 'Wait'} committed",flush=True)
            phase("paired-committed-authority-receipts")
            paired(committed[0],committed[1])
            if committed[1-first]["commitRevision"]<=committed[first]["commitRevision"]:
                raise RuntimeError("Wait commits were not in authoritative order")
            released=paired_release_barrier(serials,protocol,committed,processes,authority,a.move_probe)
            for i,p in enumerate(processes):
                phase(f"seat{i}-instrument-result")
                p.wait(timeout=45)
                report=(root/f"seat-{i}.log").read_bytes()
                if p.returncode or b"INSTRUMENTATION_CODE: -1" not in report or f"TPD_ANDROID_COOP_PASS=seat-{i}".encode() not in report:
                    # Print only the instrumented phase/safe error class, not raw logs.
                    safe=re.search(rb"TPD_ANDROID_COOP_FAILURE=([A-Za-z0-9_:-]{1,96})",report)
                    if safe: print("Android seat failure stage:",safe[1].decode("ascii"),flush=True)
                    raise RuntimeError("Instrumentation did not finish successfully")
            phase("write-two-seat-receipt")
            receipt={"schema":2,"commit":a.commit,"protocol":protocol,"variant":a.variant,"appPackage":PACKAGE,
                     "nonDebuggable":RELEASE_PROBE,"disposableSignerSha256":a.disposable_signer_sha256,
                     "mailboxTransport":"test-provider-shell-stdin" if RELEASE_PROBE else "debug-run-as-stdin",
                     "apkSha256":digest(apk),
                     "testApkSha256":digest(test),"serverSha256":digest(server),"androidApi":33,
                     "status":"passed-two-android-emulator-native-tls-wait","realAndroidEmulators":2,
                     "twoPhysicalAndroidDeviceAcceptance":False,"releaseReady":False,"deploymentAllowed":False,
                     "onboardingViaRealMenu":True,"tlsPinned":True,"bothNativeWaitCommitted":True,
                     "pairedReleaseAcknowledged":True,
                     "seats":committed}
            if a.move_probe:
                receipt["status"]="passed-two-android-emulator-native-tls-map-move"
                receipt.pop("bothNativeWaitCommitted")
                receipt.update(bothNativeMapMovesCommitted=True,roomMode="HARDCORE" if a.hardcore else "NORMAL",
                               readySeats=ready,releaseSeats=released)
            if a.owner_signer_sha256 is not None:
                # Explicit measurements only. The private owner wrapper must
                # independently bind full CI, exact source, and unsigned APK.
                receipt.pop("disposableSignerSha256")
                receipt["ownerSignerSha256"]=a.owner_signer_sha256
                receipt["readySeats"]=ready
                receipt["independentAndroidInstances"]=2
                receipt["devicesDistinct"]=True
                receipt["androidDeviceKind"]="emulator"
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
        print("Dual Android probe did not pass:",PROBE_PHASE,type(e).__name__,flush=True)
        raise SystemExit(1)
