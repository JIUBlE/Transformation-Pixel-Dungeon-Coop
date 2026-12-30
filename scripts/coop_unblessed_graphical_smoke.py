#!/usr/bin/env python3
"""Real desktop unblessed-Ankh acceptance against the packaged normal CLI.

Run under a display/Xvfb. Starts genuine ordinary new game, generates the native
D6 merchant purchase and controlled lethal damage through source-built actor
fixtures, then restarts the packaged authority for actual two-seat graphics.
No network outside loopback; all room files, credentials, logs and profiles are
disposable. This is fixture-assisted UI acceptance, not an Android playthrough.
"""
from __future__ import annotations

import argparse
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import time
import zipfile

from coop_build_verify import ROOT, verify_archive

PREFIX = "com.shatteredpixel.shatteredpixeldungeon."
GRAPHICAL = PREFIX + "desktop.CoopGraphicalUnblessedSmoke"
ACTOR = PREFIX + "actors.CoopUnblessedProductionSmoke"
WIRE = PREFIX + "services.coop.CoopUnblessedProductionNetworkSmoke"


def stop(process):
    if process is None or process.poll() is not None:
        return
    process.terminate()
    try:
        process.wait(timeout=10)
    except subprocess.TimeoutExpired:
        process.kill()
        process.wait()


def wait_for(predicate, processes, timeout, detail):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        if any(p.poll() is not None for p in processes):
            raise RuntimeError(f"Graphical/authority process exited: {detail}")
        result = predicate()
        if result:
            return result
        time.sleep(.1)
    raise RuntimeError(f"Timed out: {detail}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server", type=Path, required=True)
    parser.add_argument("--classpath", type=Path, required=True)
    parser.add_argument("--seat", type=int, choices=(0, 1), required=True)
    parser.add_argument("--screenshots", type=Path)
    args = parser.parse_args()
    archive = args.server.resolve(strict=True)
    verify_archive(archive, True)
    cp = args.classpath.resolve(strict=True).read_text(encoding="utf-8").strip()
    home = os.environ.get("JAVA_HOME")
    java = str(Path(home)/"bin"/("java.exe" if os.name == "nt" else "java")) if home else shutil.which("java")
    if not java or not Path(java).is_file() or not cp:
        raise RuntimeError("Java and source-built desktop test classpath required")
    env = {k: v for k, v in os.environ.items() if not k.startswith("TPD_NATIVE_") and k != "TPD_GRAPHICAL_TEST_TOKEN"}
    if args.screenshots:
        args.screenshots = args.screenshots.resolve()
        args.screenshots.mkdir(parents=True, exist_ok=True)
        env["TPD_GRAPHICAL_CAPTURE"] = "1"

    with tempfile.TemporaryDirectory(prefix="tpd-unblessed-graphics-") as temp:
        root = Path(temp)
        origin, pending, marker = root/"origin", root/"pending", root/"marker"
        runtime, room = root/"runtime", root/"runtime"/"room"
        runtime.mkdir()
        with zipfile.ZipFile(archive) as bundle:
            for entry in bundle.infolist():
                if not (runtime/entry.filename).resolve().is_relative_to(runtime):
                    raise RuntimeError("Unsafe archive entry")
            bundle.extractall(runtime)
        room.mkdir(exist_ok=True)
        # The fixture's normal origin is produced by the actual default CLI;
        # only controlled position/health are test support. Original D5, D6
        # merchant offer, physical purchase and lethal native damage are real.
        def fixture(clazz, *parameters):
            subprocess.run([java, "-cp", cp, clazz, *map(str, parameters)], cwd=ROOT,
                           env=env, check=True, timeout=180)
        fixture(WIRE, "new", origin, args.seat)
        fixture(ACTOR, "write-shop", args.seat, origin, pending)
        shutil.copyfile(pending/"coop-room-v1.dat", room/"coop-room-v1.dat")

        def graphics(mode, first=None):
            stage = root/("graphics-"+mode)
            stage.mkdir()
            tokens = [secrets.token_hex(32), secrets.token_hex(32)]
            processes, logs, handles, seats = [], [], [], {}
            authority = None

            def launch(command, cwd, child_env, name):
                log = stage/(name+".log")
                handle = log.open("wb")
                logs.append(log)
                handles.append(handle)
                process = subprocess.Popen(command, cwd=cwd, env=child_env, stdout=handle, stderr=subprocess.STDOUT)
                processes.append(process)
                return process

            try:
                authority = launch([java, "-cp", "lib/*", PREFIX+"services.coop.CoopNativeServer",
                                    "assets", "room", "0", "123456789", "WARRIOR", "MAGE"],
                                   runtime, dict(env, TPD_NATIVE_SLOT0_TOKEN=tokens[0], TPD_NATIVE_SLOT1_TOKEN=tokens[1]), "authority")
                def get_port():
                    found = re.search(rb"Resumed native authority listening on 127\.0\.0\.1:(\d+) \(loopback plaintext\)",
                                      logs[0].read_bytes())
                    return int(found[1]) if found else None
                port = wait_for(get_port, [authority], 45, "packaged production CLI resume")
                if not 0 < port <= 65535:
                    raise RuntimeError("Invalid loopback port")

                def launch_seat(slot):
                    native, tmp = stage/f"native-{slot}", stage/f"tmp-{slot}"
                    native.mkdir(); tmp.mkdir()
                    command = ([java] + (["-XstartOnFirstThread"] if sys.platform == "darwin" else [])
                               + [f"-Dorg.lwjgl.system.SharedLibraryExtractPath={native}", f"-Djava.io.tmpdir={tmp}",
                                  "-cp", cp, GRAPHICAL, str(port), str(slot), str(stage), str(args.seat), mode])
                    seats[slot] = launch(command, ROOT, dict(env, TPD_GRAPHICAL_TEST_TOKEN=tokens[slot]), f"seat-{slot}")

                if first is not None:
                    launch_seat(first)
                    # Initial downed owner receives a real paused snapshot before
                    # opening the other rendering client. No fixture flag or
                    # skipped network transition can stand in for this UI edge.
                    wait_for(lambda: (stage/f"initial-paused-{first}").is_file(), processes, 40,
                             "actual owner paused private offer")
                    launch_seat(1-first)
                else:
                    launch_seat(0); launch_seat(1)

                def receipt():
                    files = [stage/f"seat-{slot}.done" for slot in range(2)]
                    if all(p.is_file() for p in files):
                        rows = [p.read_text(encoding="utf-8").split() for p in files]
                        if all(len(row) == 6 for row in rows):
                            return rows
                    return None

                rows = wait_for(receipt, processes, 145, f"{mode} two actual rendered seats")
                if rows[0][:3] != rows[1][:3] or [row[3] for row in rows] != ["0", "1"]:
                    raise RuntimeError("Rendered clients disagree on unique room/hero state")
                (stage/"stop").touch()
                for seat in seats.values():
                    if seat.wait(timeout=15) != 0:
                        raise RuntimeError("GL process did not shut down cleanly")
                print(f"PASS two native production render clients: {mode}, owner {args.seat}")
            except BaseException:
                for log in logs:
                    if log.is_file():
                        contents = log.read_text(encoding="utf-8", errors="replace")
                        for token in tokens:
                            contents = contents.replace(token, "[ephemeral token redacted]")
                        print(f"--- {mode}: {log.name} ---\n{contents[-16000:]}")
                raise
            finally:
                for seat in seats.values():
                    stop(seat)
                stop(authority)
                for handle in handles:
                    handle.close()
                if args.screenshots:
                    # Only explicitly rendered game frames; never profile, save,
                    # connection form, log or secret files.
                    for image in stage.glob("game-*.png"):
                        shutil.copyfile(image, args.screenshots/image.name)

        graphics("pending", first=args.seat)
        # Real packaged CLI saved the newly revived owner before publishing the
        # successful frame. A separate JVM verifies the physical marker and
        # moves the fixture owner to it; the actual pickup remains a real GUI action.
        fixture(ACTOR, "marker-ready", args.seat, room, marker)
        shutil.copyfile(marker/"coop-room-v1.dat", room/"coop-room-v1.dat")
        graphics("marker")
        fixture(ACTOR, "verify-recovered", args.seat, room)
        print("PASS genuine normal CLI unblessed GUI selection, initial pause, stale reconnect window rejection,"
              " native bleedout resurrection, owner-only marker and real graphical pickup (controlled D6 fixtures)")


if __name__ == "__main__":
    main()
