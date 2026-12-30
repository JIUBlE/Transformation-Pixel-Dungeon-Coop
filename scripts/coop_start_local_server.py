#!/usr/bin/env python3
"""One-command LOCAL test authority. No public bind or deployment support."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import secrets
import shutil
import stat
import subprocess
import sys
import tempfile
import zipfile

STATUS = "installable-debug-diagnostic-built-not-release"
ENTRY = "com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer"
HOST = "127.0.0.1"
PORT = 27182
HEROES = {"WARRIOR", "MAGE", "ROGUE", "HUNTRESS", "DUELIST", "CLERIC", "FREEMAN", "FRIAR", "PRINCESS", "DM400", "NINJA"}


def digest(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def safe_manifest(package: Path) -> tuple[dict, Path]:
    source = package / "MANIFEST.json"
    if source.is_symlink() or not source.is_file():
        raise ValueError("Use the complete extracted diagnostic artifact")
    manifest = json.loads(source.read_text(encoding="utf-8"))
    commit, protocol = manifest.get("commit"), manifest.get("protocol")
    if (manifest.get("schema") != 1 or manifest.get("status") != STATUS
            or manifest.get("releaseReady") is not False or manifest.get("deploymentAllowed") is not False
            or manifest.get("buildPerformed") is not True or not isinstance(commit, str)
            or not re.fullmatch(r"[a-f0-9]{40}", commit) or type(protocol) is not int or not 1 <= protocol <= 100
            or manifest.get("standaloneServerProbe") != "passed-two-authenticated-loopback-clients"):
        raise ValueError("Invalid or non-diagnostic manifest; never substitute an old server")
    name = f"TPD-coop-native-{commit[:12]}.zip"
    if manifest.get("nativeServer") != {"path": name}:
        raise ValueError("Server filename does not match the pinned commit")
    needed = {name, "coop_connection_codes.py", "coop_start_local_server.py"}
    seen = set()
    for row in manifest["files"]:
        filename = row["path"]
        if not isinstance(filename, str) or filename in seen or PurePosixPath(filename).name != filename or "\\" in filename:
            raise ValueError("Invalid manifest entry")
        seen.add(filename)
        if filename in needed:
            p = package / filename
            if p.is_symlink() or not p.is_file() or p.stat().st_size != row["bytes"] or digest(p) != row["sha256"]:
                raise ValueError("Server or launcher integrity check failed")
    if not needed.issubset(seen):
        raise ValueError("Diagnostic server and invitation tools not present")
    return manifest, package / name


def extract_runtime(archive: Path, destination: Path) -> None:
    seen = set()
    with zipfile.ZipFile(archive) as z:
        for info in z.infolist():
            raw = info.filename.rstrip("/")
            path = PurePosixPath(raw)
            mode = info.external_attr >> 16
            if (not raw or raw in seen or path.is_absolute() or ".." in path.parts or "\\" in raw or ":" in raw
                    or stat.S_ISLNK(mode) or path.parts[0] not in {"lib", "assets", "LICENSE.txt", "NATIVE_SERVER_RUNTIME.md"}
                    or (path.parts[0] == "assets" and len(path.parts) >= 2 and path.parts[1] in {"music", "sounds"})
                    or raw.lower().endswith((".p12", ".pem", ".key", ".jks", ".pfx", ".keystore"))):
                raise ValueError("Unsafe or private runtime archive entry")
            seen.add(raw)
        if z.testzip() is not None:
            raise ValueError("Damaged native runtime ZIP")
        z.extractall(destination)
    if not (destination / "assets/messages").is_dir() or not list((destination / "lib").glob("*.jar")):
        raise ValueError("Missing native runtime jars or assets")


def private_state(path: Path, package: Path) -> Path:
    if path.is_symlink():
        raise ValueError("Private state cannot be a symbolic link")
    path = path.resolve()
    for parent in (path, *path.parents):
        if parent == package.resolve() or (parent / ".git").exists() or (parent / "settings.gradle").exists() or (parent / "MANIFEST.json").exists():
            raise ValueError("Keep room and invitations outside the package/source checkout")
    path.mkdir(mode=0o700, parents=True, exist_ok=True)
    if not path.is_dir() or path.is_symlink() or (os.name != "nt" and path.stat().st_mode & 0o077):
        raise ValueError("Room state directory must be private (0700)")
    return path


def room_config(state: Path, manifest: dict, seed: int | None, hero0: str | None, hero1: str | None,
                hardcore: bool | None = None) -> dict:
    if hardcore is not None and type(hardcore) is not bool:
        raise ValueError("Invalid room mode")
    path = state / "room-config.json"
    legacy_keys = {"commit", "protocol", "seed", "hero0", "hero1", "slot0", "slot1"}
    existing = path.exists() or path.is_symlink()
    if existing:
        if path.is_symlink() or not path.is_file() or (os.name != "nt" and path.stat().st_mode & 0o077):
            raise ValueError("Private room identity must be a 0600 regular file")
        config = json.loads(path.read_text(encoding="utf-8"))
        # A pre-mode identity is ordinary; do not alter its private record or
        # invent a mode for a different commit/protocol. The actual authority
        # also verifies the saved mode before opening its listener.
        if isinstance(config, dict) and set(config) == legacy_keys:
            config = dict(config, hardcore=False)
    else:
        # Never fabricate a new identity/mode around an existing room whose
        # original private identity was removed; restore that identity instead.
        checkpoint = state / "room" / "coop-room-v1.dat"
        if checkpoint.exists() or checkpoint.is_symlink():
            raise ValueError("Existing room is missing its private identity; restore it or use a new state directory")
        config = {"commit": manifest["commit"], "protocol": manifest["protocol"],
                  "seed": seed if seed is not None else 123456789, "hero0": hero0 or "WARRIOR", "hero1": hero1 or "MAGE",
                  "hardcore": hardcore is True,
                  "slot0": secrets.token_hex(32), "slot1": secrets.token_hex(32)}
    if (not isinstance(config, dict) or set(config) != legacy_keys | {"hardcore"}
            or config["commit"] != manifest["commit"] or config["protocol"] != manifest["protocol"]
            or type(config["hardcore"]) is not bool
            or type(config["seed"]) is not int or not -(2**63) <= config["seed"] < 2**63
            or config["hero0"] not in HEROES or config["hero1"] not in HEROES
            or not all(isinstance(config[key], str) and re.fullmatch(r"[a-f0-9]{64}", config[key]) for key in ("slot0", "slot1"))
            or config["slot0"] == config["slot1"]
            or any(value is not None and config[key] != value for key, value in (("seed", seed), ("hero0", hero0), ("hero1", hero1), ("hardcore", hardcore)) )):
        raise ValueError("Room identity/configuration mismatch; use a new private state directory, never overwrite a room")
    if not existing:
        with os.fdopen(os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "w", encoding="utf-8") as f:
            json.dump(config, f, indent=2); f.write("\n")
    return config


def native_room_mode(config: dict) -> str:
    if type(config.get("hardcore")) is not bool:
        raise ValueError("Invalid stored room mode")
    return "HARDCORE" if config["hardcore"] else "NORMAL"


def add_room_mode_argument(parser: argparse.ArgumentParser) -> None:
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--hardcore", dest="hardcore", action="store_true",
                      help="Create a hardcore room (individual discovery and identification), or require an existing hardcore room")
    mode.add_argument("--normal", dest="hardcore", action="store_false",
                      help="Create an ordinary shared-discovery/identification room, or require an existing ordinary room")
    parser.set_defaults(hardcore=None)


def private_env(config: dict) -> dict:
    env = {k: v for k, v in os.environ.items() if not k.startswith("TPD_NATIVE_")}
    env.update({"TPD_NATIVE_BIND": HOST, "TPD_NATIVE_SLOT0_TOKEN": config["slot0"], "TPD_NATIVE_SLOT1_TOKEN": config["slot1"]})
    return env


def invites(package: Path, state: Path, config: dict, env: dict) -> Path:
    output = state / "invitations"
    if not output.exists() and not output.is_symlink():
        subprocess.run([sys.executable, str(package / "coop_connection_codes.py"), "--protocol", str(config["protocol"]),
                        "--host", HOST, "--port", str(PORT), "--output", str(output)], cwd=state, env=env, check=True)
    if output.is_symlink() or not output.is_dir() or (os.name != "nt" and output.stat().st_mode & 0o077):
        raise ValueError("Private invitation directory must be 0700")
    for i in range(2):
        p = output / f"player-{i+1}.txt"
        if p.is_symlink() or not p.is_file() or (os.name != "nt" and p.stat().st_mode & 0o077):
            raise ValueError("Invitation missing or not privately stored; move damaged invitation directory privately and restart")
        # Don't print the code. Reject an invitation changed since creation.
        fields = p.read_text(encoding="utf-8").strip().split("|")
        if (len(fields) != 7 or fields[:5] != ["TPD1", str(config["protocol"]), HOST, str(PORT), str(i)]
                or fields[5] != "" or fields[-1] != config[f"slot{i}"]):
            raise ValueError("Invitation belongs to a different room or was edited; no automatic overwrite")
    return output


def launch(package: Path, state_arg: Path | None, seed: int | None, hero0: str | None, hero1: str | None, java: str,
           hardcore: bool | None = None) -> int:
    manifest, archive = safe_manifest(package)
    state = private_state(state_arg or Path.home() / ".tpd-coop-diagnostics" / manifest["commit"][:12], package)
    config = room_config(state, manifest, seed, hero0, hero1, hardcore)
    env = private_env(config)
    version = subprocess.run([java, "-version"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, check=True).stdout
    match = re.search(r'version "(\d+)', version)
    if not match or int(match[1]) < 17:
        raise ValueError("Java 17 or newer required")
    invitation_dir = invites(package, state, config, env)
    room = state / "room"
    if room.is_symlink():
        raise ValueError("Room cannot be a symbolic link")
    room.mkdir(mode=0o700, exist_ok=True)
    if not room.is_dir() or (os.name != "nt" and room.stat().st_mode & 0o077):
        raise ValueError("Room must be a private directory")
    print(f"LOCAL diagnostic only. Protocol {config['protocol']}, {HOST}:{PORT}; room mode {native_room_mode(config)}.")
    print("Private player-1.txt and player-2.txt are in:", invitation_dir)
    print("Send each file only to its matching player. Stop server with Ctrl+C; no VPS or external listeners.", flush=True)
    with tempfile.TemporaryDirectory(prefix="runtime-", dir=state) as runtime:
        extract_runtime(archive, Path(runtime))
        command = [java, "-Dfile.encoding=UTF-8", "-cp", "lib/*", ENTRY, "assets", str(room), str(PORT),
                   str(config["seed"]), config["hero0"], config["hero1"], native_room_mode(config)]
        process = subprocess.Popen(command, cwd=runtime, env=env)
        try:
            return process.wait()
        except KeyboardInterrupt:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    process.kill(); process.wait()
            return 0
        finally:
            if process.poll() is None:
                process.terminate(); process.wait(timeout=10)


def selftest() -> None:
    with tempfile.TemporaryDirectory(prefix="tpd-launcher-test-") as temporary:
        state = Path(temporary) / "private"
        state.mkdir(mode=0o700)
        manifest = {"commit": "0" * 40, "protocol": 81}
        initial = room_config(state, manifest, None, None, None)
        assert room_config(state, manifest, None, None, None) == initial
        assert initial["slot0"] != initial["slot1"]
        env = private_env(initial)
        assert env["TPD_NATIVE_BIND"] == HOST and "TPD_NATIVE_TLS_KEYSTORE" not in env
        try:
            room_config(state, manifest, 222, None, None)
        except ValueError:
            pass
        else:
            raise AssertionError("Existing private room was silently reconfigured")
        assert initial["hardcore"] is False and native_room_mode(initial) == "NORMAL"
        ordinary_bytes = (state / "room-config.json").read_bytes()
        try:
            room_config(state, manifest, None, None, None, True)
            raise AssertionError("Ordinary room mode changed")
        except ValueError:
            pass
        assert (state / "room-config.json").read_bytes() == ordinary_bytes
        hard = Path(temporary) / "hard"
        hard.mkdir(mode=0o700)
        created = room_config(hard, manifest, None, None, None, True)
        assert created["hardcore"] is True and native_room_mode(created) == "HARDCORE"
        assert room_config(hard, manifest, None, None, None) == created
        hard_bytes = (hard / "room-config.json").read_bytes()
        for expected in (False, 1):
            try:
                room_config(hard, manifest, None, None, None, expected)
                raise AssertionError("Hardcore room mode changed or non-boolean accepted")
            except ValueError:
                pass
        assert (hard / "room-config.json").read_bytes() == hard_bytes
        legacy = Path(temporary) / "legacy"
        legacy.mkdir(mode=0o700)
        record = {k: v for k, v in initial.items() if k != "hardcore"}
        identity = legacy / "room-config.json"
        with os.fdopen(os.open(identity, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "w", encoding="utf-8") as f:
            json.dump(record, f)
        legacy_bytes = identity.read_bytes()
        assert room_config(legacy, manifest, None, None, None)["hardcore"] is False
        try:
            room_config(legacy, manifest, None, None, None, True)
            raise AssertionError("Legacy ordinary identity changed mode")
        except ValueError:
            pass
        assert identity.read_bytes() == legacy_bytes
        orphan = Path(temporary) / "orphan"
        (orphan / "room").mkdir(mode=0o700, parents=True)
        (orphan / "room" / "coop-room-v1.dat").write_bytes(b"existing-room-marker")
        try:
            room_config(orphan, manifest, None, None, None, True)
            raise AssertionError("Existing room was assigned a fabricated new identity")
        except ValueError:
            pass
        assert not (orphan / "room-config.json").exists()
        print("PASS local private room identity retained; independent tokens; loopback-only environment; ordinary default, explicit hardcore, immutable restart and legacy ordinary")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--state-dir", type=Path)
    parser.add_argument("--seed", type=int)
    parser.add_argument("--hero0", choices=sorted(HEROES))
    parser.add_argument("--hero1", choices=sorted(HEROES))
    parser.add_argument("--java", default="java")
    add_room_mode_argument(parser)
    parser.add_argument("--selftest", action="store_true")
    args = parser.parse_args()
    try:
        if args.selftest:
            selftest(); return 0
        if args.seed is not None and not -(2**63) <= args.seed < 2**63:
            raise ValueError("Invalid seed")
        return launch(Path(__file__).resolve().parent, args.state_dir, args.seed, args.hero0, args.hero1, args.java, args.hardcore)
    except (ValueError, KeyError, TypeError, OSError, RuntimeError, zipfile.BadZipFile, subprocess.SubprocessError) as exc:
        print("Local server stopped:", str(exc).splitlines()[0], file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
