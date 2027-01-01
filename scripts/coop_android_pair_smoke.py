#!/usr/bin/env python3
"""Verify one exact APK on two isolated Android emulators and one native authority."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import shlex
import subprocess as sp
import tempfile
import time
import zipfile

from coop_android_device_smoke import parse_receipt, read_device_proof, stop
from coop_build_verify import ROOT, digest, git, native_protocol_version, verify_archive
from coop_make_invite import make_invitation


def check_pair(ready, done):
    starts = [parse_receipt("ready", x).split(",") for x in ready]
    ends = [parse_receipt("done", x).split(",") for x in done]
    if starts[0] != starts[1] or len(set(starts[0])) != 2:
        raise AssertionError("Android peers disagree about initial native positions")
    if [e[0] for e in ends] != ["0", "1"] or ends[0][1:] != ends[1][1:]:
        raise AssertionError("Android peers disagree about seat or final native positions")
    positions = ends[0][1:]
    if len(set(positions)) != 2 or any(a == b for a, b in zip(starts[0], positions)):
        raise AssertionError("Both authenticated players must commit a real move")
    return {"initialCells": list(map(int, starts[0])), "finalCells": list(map(int, positions))}


def selftest():
    check_pair([b"9,10", b"9,10"], [b"0,8,11", b"1,8,11"])
    for ready, done in [
        ([b"9,10", b"10,9"], [b"0,8,11", b"1,8,11"]),
        ([b"9,9", b"9,9"], [b"0,8,11", b"1,8,11"]),
        ([b"9,10", b"9,10"], [b"0,8,11", b"0,8,11"]),
        ([b"9,10", b"9,10"], [b"0,9,11", b"1,9,11"]),
        ([b"9,10", b"9,10"], [b"0,8,8", b"1,8,8"]),
        ([b"9,10", b"9,10"], [b"0,8,11", b"1,8,12"]),
        ([b"9,10", b"error"], [b"0,8,11", b"1,8,11"]),
    ]:
        try:
            check_pair(ready, done)
        except AssertionError:
            continue
        raise AssertionError("invalid paired evidence accepted")
    print("PASS paired Android proof rejection cases (no device claimed)")


def main():
    parser = argparse.ArgumentParser(__doc__)
    for name in ("apk", "test-apk", "server", "output"):
        parser.add_argument("--" + name, type=Path)
    parser.add_argument("--serial", action="append")
    parser.add_argument("--commit")
    parser.add_argument("--package", default="com.Transform.Transformpixeldungeon.indev")
    parser.add_argument("--selftest", action="store_true")
    parser.add_argument("--tls", action="store_true", help="routed emulator TLS + real clipboard invitation UI")
    args = parser.parse_args()
    if args.selftest:
        selftest()
        return
    if not all((args.apk, args.test_apk, args.server, args.output, args.commit, args.serial)):
        parser.error("exact commit, APKs, authority ZIP, output and two serials required")
    if (not re.fullmatch(r"[a-f0-9]{40}", args.commit) or git("rev-parse", "HEAD") != args.commit):
        raise ValueError("checkout must equal the candidate commit")
    if (len(args.serial) != 2 or len(set(args.serial)) != 2
            or any(not re.fullmatch(r"emulator-\d+", s) for s in args.serial)
            or not re.fullmatch(r"[A-Za-z][A-Za-z0-9_.]+\.indev", args.package)):
        raise ValueError("two distinct isolated emulator serials and debug package required")
    apk, test_apk, server_zip = (p.resolve(strict=True) for p in (args.apk, args.test_apk, args.server))
    if apk == test_apk:
        raise ValueError("test APK must be separate")
    for path, native in ((apk, False), (test_apk, False), (server_zip, True)):
        verify_archive(path, native)
    hashes = {"apkSha256": digest(apk), "testApkSha256": digest(test_apk), "serverSha256": digest(server_zip)}
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)
    java = Path(os.environ["JAVA_HOME"]) / "bin" / "java"
    token = [secrets.token_hex(32), secrets.token_hex(32)]
    env = {k: v for k, v in os.environ.items()
           if not k.startswith("TPD_NATIVE_") and k != "TPD_GRAPHICAL_TEST_TOKEN"}

    def device(seat, *command, check=True, timeout=30):
        return sp.run(["adb", "-s", args.serial[seat], *command], stdout=sp.PIPE,
                      stderr=sp.PIPE, check=check, timeout=timeout)

    def proof(seat, name):
        return read_device_proof(lambda *cmd, **kw: device(seat, *cmd, **kw), args.package, name)

    with tempfile.TemporaryDirectory(prefix="tpd-android-pair-") as temp:
        root = Path(temp)
        runtime = root / "runtime"
        runtime.mkdir()
        with zipfile.ZipFile(server_zip) as bundle:
            for item in bundle.infolist():
                if not (runtime / item.filename).resolve().is_relative_to(runtime):
                    raise RuntimeError("unsafe authority archive")
            bundle.extractall(runtime)
        processes, handles, logs, reversed_seats = [], [], [], []
        port = None
        password = None
        pin = None

        def launch(cmd, cwd, child_env, name):
            log = root / (name + ".log")
            handle = log.open("wb")
            handles.append(handle)
            logs.append(log)
            proc = sp.Popen(cmd, cwd=cwd, env=child_env, stdout=handle, stderr=sp.STDOUT)
            processes.append(proc)
            return proc

        def wait_pair(name, deadline):
            while time.monotonic() < deadline:
                if any(p.poll() is not None for p in processes):
                    raise RuntimeError("authority or Android instrument exited before " + name)
                current = [proof(s, name) for s in (0, 1)]
                if all(x is not None for x in current):
                    return current
                time.sleep(.3)
            raise RuntimeError("two Android devices timed out waiting for " + name)

        try:
            for s in (0, 1):
                if device(s, "shell", "getprop", "ro.kernel.qemu").stdout.strip() != b"1":
                    raise RuntimeError("refusing non-isolated physical device")
                if device(s, "shell", "getprop", "ro.build.version.sdk").stdout.strip() != b"33":
                    raise RuntimeError("expected API 33 CI emulator")
                for package in (apk, test_apk):
                    device(s, "install", "-r", "-t", str(package), timeout=180)
                response = device(s, "shell", "pm", "clear", args.package)
                if response.stdout.strip() != b"Success":
                    raise RuntimeError("could not clear disposable client")
            authority_env = dict(env, TPD_NATIVE_SLOT0_TOKEN=token[0],
                                 TPD_NATIVE_SLOT1_TOKEN=token[1])
            if args.tls:
                password = secrets.token_hex(24)
                keyfile = root / "room.p12"
                ke = dict(env, TPD_TEST_KEY_PASSWORD=password)
                keytool = str(java.with_name("keytool"))
                sp.run([keytool, "-genkeypair", "-alias", "room", "-keyalg", "RSA",
                        "-keysize", "2048", "-validity", "2", "-dname", "CN=TPD CI fixture",
                        "-storetype", "PKCS12", "-keystore", str(keyfile),
                        "-storepass:env", "TPD_TEST_KEY_PASSWORD",
                        "-keypass:env", "TPD_TEST_KEY_PASSWORD", "-noprompt"],
                       env=ke, check=True, stdout=sp.DEVNULL, stderr=sp.PIPE, timeout=40)
                keyfile.chmod(0o600)
                der = sp.check_output([keytool, "-exportcert", "-alias", "room",
                    "-keystore", str(keyfile), "-storepass:env", "TPD_TEST_KEY_PASSWORD"],
                    env=ke, stderr=sp.PIPE, timeout=20)
                pin = hashlib.sha256(der).hexdigest()
                authority_env.update(TPD_NATIVE_BIND="127.0.0.1",
                                     TPD_NATIVE_TLS_KEYSTORE=str(keyfile),
                                     TPD_NATIVE_TLS_PASSWORD=password)
            authority = launch([str(java), "-cp", "lib/*",
                "com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer",
                "assets", "room", "0", "123456789", "WARRIOR", "MAGE"],
                runtime, authority_env, "authority")
            deadline = time.monotonic() + 45
            while time.monotonic() < deadline:
                if authority.poll() is not None:
                    raise RuntimeError("packaged native server exited")
                transport = rb"TLS" if args.tls else rb"loopback plaintext"
                match = re.search(rb"native authority listening on 127\.0\.0\.1:(\d+) \(" + transport + rb"\)", logs[0].read_bytes())
                if match:
                    port = int(match[1])
                    break
                time.sleep(.1)
            if port is None:
                raise RuntimeError("authority loopback socket unavailable")
            android = []
            for s in (0, 1):
                if args.tls:
                    # The emulators route to host loopback through 10.0.2.2, no adb reverse.
                    invitation = make_invitation(dict(protocol=native_protocol_version(),
                        host="10.0.2.2", port=port, seat=s,
                        certificateFingerprint=pin, seatToken=token[s]), native_protocol_version())
                    access = ["-e", "invite", shlex.quote(invitation)]
                else:
                    device(s, "reverse", f"tcp:{port}", f"tcp:{port}")
                    reversed_seats.append(s)
                    access = ["-e", "token", token[s]]
                android.append(launch(["adb", "-s", args.serial[s], "shell", "am", "instrument",
                    "-w", "-r", "-e", "seat", str(s), "-e", "port", str(port),
                    *access, args.package +
                    ".test/com.shatteredpixel.shatteredpixeldungeon.android.CoopDeviceInstrumentation"],
                    ROOT, env, "android-seat-" + str(s)))
            ready = wait_pair("ready", time.monotonic() + 100)
            for s in (0, 1):
                device(s, "shell", "run-as", args.package, "touch", "files/coop-device-smoke/go")
            done = wait_pair("done", time.monotonic() + 75)
            result = check_pair(ready, done)
            for s in (0, 1):
                png = proof(s, "gameplay.png")
                if not png or not png.startswith(b"\x89PNG\r\n\x1a\n"):
                    raise AssertionError("Android framebuffer proof missing")
                (output / f"seat-{s}.png").write_bytes(png)
            for s in (0, 1):
                device(s, "shell", "run-as", args.package, "touch", "files/coop-device-smoke/release")
            for s, child in enumerate(android):
                if child.wait(timeout=30) != 0:
                    raise AssertionError("Android instrumentation unsuccessful exit")
                log = logs[s + 1].read_bytes()
                if b"PASS real Android launcher" not in log or b"INSTRUMENTATION_CODE: -1" not in log:
                    raise AssertionError("missing genuine instrumentation result")
                if args.tls and b"; actual title clipboard invitation over routed TLS" not in log:
                    raise AssertionError("missing actual Android invitation UI acceptance")
            if hashes != {"apkSha256": digest(apk), "testApkSha256": digest(test_apk), "serverSha256": digest(server_zip)}:
                raise AssertionError("built candidate changed during acceptance")
            receipt = dict(schema=1, commit=args.commit, protocol=native_protocol_version(),
                coverage=("two-android-api33-emulators-routed-tls-clipboard-invite-ui-map-tap-and-hud" if args.tls
                          else "two-android-api33-emulators-native-map-tap-and-hud"),
                releaseReady=False, deploymentAllowed=False, **hashes, **result)
            (output / "PAIR-PASS.json").write_text(json.dumps(receipt, indent=2) + "\n", encoding="utf-8")
            print("PASS identical APK installed on two actual Android emulators; both native moves committed")
        except BaseException:
            for log in logs:
                safe = log.read_text(encoding="utf-8", errors="replace")
                for secret in token + ([password] if password else []):
                    safe = safe.replace(secret, "[ephemeral credential omitted]")
                print(log.name + "\n" + safe[-2500:])
            raise
        finally:
            for process in reversed(processes):
                stop(process)
            for handle in handles:
                handle.close()
            for s in reversed_seats:
                device(s, "reverse", "--remove", f"tcp:{port}", check=False)


if __name__ == "__main__":
    main()
