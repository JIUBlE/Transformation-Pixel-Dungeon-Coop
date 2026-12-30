#!/usr/bin/env python3
"""Start the accepted local co-op release on one private LAN address.

No router, VPS, firewall or system configuration changes. The two invitations
are private, persistent and certificate-pinned; the APK must be the matching
accepted release. A user can opt for USB loopback instead of a private LAN.
"""
from __future__ import annotations

import argparse
import hashlib
import ipaddress
import json
import os
from pathlib import Path, PurePosixPath
import re
import secrets
import socket
import ssl
import subprocess
import sys
import tempfile
import time

from coop_connection_codes import generate
from coop_start_local_server import (ENTRY, HEROES, PORT, digest, extract_runtime,
                                     private_state, room_config, native_room_mode, add_room_mode_argument)

RELEASE_STATUS = "release-verified-local"
PRIVATE_NETS = tuple(ipaddress.IPv4Network(n) for n in ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16"))
KEY_PASSWORD_ENV = "TPD_COOP_LOCAL_TLS_PASS"
TLS_ALIAS = "tpd-coop-local"


def accepted_manifest(package: Path) -> tuple[dict, Path]:
    manifest_path = package / "MANIFEST.json"
    if manifest_path.is_symlink() or not manifest_path.is_file():
        raise ValueError("Extract the complete local release package")
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    commit, protocol = manifest.get("commit"), manifest.get("protocol")
    if (manifest.get("schema") != 1 or manifest.get("status") != RELEASE_STATUS
            or manifest.get("releaseReady") is not True or manifest.get("deploymentAllowed") is not False
            or manifest.get("buildPerformed") is not True
            or not isinstance(commit, str) or not re.fullmatch(r"[a-f0-9]{40}", commit)
            or type(protocol) is not int or not 1 <= protocol <= 100):
        raise ValueError("This is not an accepted local release package; diagnostic bundles use their own launcher")
    archive = f"TPD-coop-native-{commit[:12]}.zip"
    if manifest.get("nativeServer") != {"path": archive}:
        raise ValueError("Server must match the exact accepted build")
    needed = {archive, "coop_connection_codes.py", "coop_start_local_server.py", "coop_start_release_server.py"}
    seen = set()
    for row in manifest.get("files", []):
        filename = row.get("path")
        if (not isinstance(filename, str) or filename in seen or PurePosixPath(filename).name != filename
                or "\\" in filename or ":" in filename or filename in (".", "..")):
            raise ValueError("Invalid release manifest entry")
        seen.add(filename)
        if filename in needed:
            path = package / filename
            if path.is_symlink() or not path.is_file() or path.stat().st_size != row.get("bytes") or digest(path) != row.get("sha256"):
                raise ValueError("Release server or launcher integrity check failed")
    if not needed.issubset(seen):
        raise ValueError("Release server/helper files are missing")
    return manifest, package / archive


def address(value: str) -> str:
    try:
        addr = ipaddress.IPv4Address(value)
    except ipaddress.AddressValueError:
        raise ValueError("Use a local private IPv4 address or --usb") from None
    if str(addr) != "127.0.0.1" and not any(addr in n for n in PRIVATE_NETS):
        raise ValueError("Only a specific private LAN IPv4 address or USB loopback is allowed")
    return str(addr)


def detect_address(explicit: str | None, usb: bool) -> str:
    if usb:
        return "127.0.0.1"
    if explicit:
        host = address(explicit)
    else:
        # A UDP connect selects the local route without sending a packet.
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
            sock.connect(("192.0.2.1", 9))
            host = address(sock.getsockname()[0])
        if host == "127.0.0.1":
            raise ValueError("No LAN route found; use --lan-host or --usb")
    # Do not bind wildcard or a remote/unassigned address.
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
        sock.bind((host, 0))
    return host


def private_file(path: Path) -> None:
    if path.is_symlink() or not path.is_file() or (os.name == "posix" and path.stat().st_mode & 0o077):
        raise ValueError("Invalid private TLS file")


def keytool_run(executable: str, args: list[str], env: dict) -> bytes:
    completed = subprocess.run([executable, *args], env=env, stdout=subprocess.PIPE,
                               stderr=subprocess.DEVNULL, check=False, timeout=90)
    if completed.returncode:
        raise ValueError("Local TLS identity operation failed; keep existing identity files")
    return completed.stdout


def tls_identity(state: Path, keytool: str) -> tuple[Path, str, str]:
    root = state / "tls"
    if not root.exists() and not root.is_symlink():
        root.mkdir(mode=0o700)
        password = secrets.token_urlsafe(48)
        secret = root / "password.txt"
        key = root / "identity.p12"
        try:
            with os.fdopen(os.open(secret, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "w", encoding="ascii") as out:
                out.write(password + "\n")
            env = dict(os.environ, **{KEY_PASSWORD_ENV: password})
            keytool_run(keytool, ["-genkeypair", "-alias", TLS_ALIAS, "-keyalg", "RSA", "-keysize", "3072",
                     "-validity", "3650", "-dname", "CN=TPD Coop Local Room", "-storetype", "PKCS12",
                     "-keystore", str(key), "-storepass:env", KEY_PASSWORD_ENV, "-keypass:env", KEY_PASSWORD_ENV], env)
            key.chmod(0o600)
        except BaseException:
            key.unlink(missing_ok=True)
            secret.unlink(missing_ok=True)
            root.rmdir()
            raise
    if root.is_symlink() or not root.is_dir() or (os.name == "posix" and root.stat().st_mode & 0o077):
        raise ValueError("Invalid private TLS identity directory")
    key, secret = root / "identity.p12", root / "password.txt"
    private_file(key); private_file(secret)
    password = secret.read_text(encoding="ascii").strip()
    if not re.fullmatch(r"[A-Za-z0-9_-]{32,}", password):
        raise ValueError("Invalid private TLS password")
    env = dict(os.environ, **{KEY_PASSWORD_ENV: password})
    cert = keytool_run(keytool, ["-exportcert", "-alias", TLS_ALIAS, "-storetype", "PKCS12",
                                "-keystore", str(key), "-storepass:env", KEY_PASSWORD_ENV], env)
    if not cert:
        raise ValueError("Missing local TLS certificate")
    return key, password, hashlib.sha256(cert).hexdigest()


def invitations(state: Path, config: dict, host: str, port: int, pin: str) -> Path:
    output = state / ("invitations-" + host.replace(".", "-") + "-" + str(port))
    if not output.exists() and not output.is_symlink():
        generate(config["protocol"], host, port, pin, output, (config["slot0"], config["slot1"]))
    if output.is_symlink() or not output.is_dir() or (os.name == "posix" and output.stat().st_mode & 0o077):
        raise ValueError("Invalid private invitation directory")
    for seat in (0, 1):
        path = output / f"player-{seat+1}.txt"
        private_file(path)
        expected = ["TPD1", str(config["protocol"]), host, str(port), str(seat), pin, config[f"slot{seat}"]]
        if path.read_text(encoding="ascii").strip().split("|") != expected:
            raise ValueError("Invitation mismatch; preserve the identity and restore the correct invitation file")
    return output


def tls_ready(process: subprocess.Popen, host: str, port: int, pin: str, log: Path) -> None:
    ctx = ssl.SSLContext(ssl.PROTOCOL_TLS_CLIENT)
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE  # The exact pinned certificate is checked below.
    deadline = time.monotonic() + 60
    marker = re.compile(rb"(?m)^(?:Created|Resumed) native authority listening on "
                        + re.escape(f"{host}:{port}".encode("ascii")) + rb" \(TLS\)\r?$")
    recorded = False
    while time.monotonic() < deadline:
        if process.poll() is not None:
            raise ValueError("Local room failed to start; inspect the private server log")
        if not recorded:
            # The actual child must announce its own successful bind before
            # TLS readiness. Never mistake an existing listener for this room.
            with log.open("rb") as f:
                recorded = marker.search(f.read(1024*1024)) is not None
            if not recorded:
                time.sleep(.25); continue
        try:
            with socket.create_connection((host, port), timeout=1) as plain:
                with ctx.wrap_socket(plain, server_hostname=host) as live:
                    cert = live.getpeercert(binary_form=True)
                    if hashlib.sha256(cert).hexdigest() != pin:
                        raise ValueError("Different service/certificate on this port; no invitations released")
                    return
        except (OSError, ssl.SSLError):
            time.sleep(.25)
    raise ValueError("Local room did not become ready")


def choose_heroes(hero0: str | None, hero1: str | None) -> tuple[str, str]:
    roster=(("WARRIOR","战士"),("MAGE","法师"),("ROGUE","盗贼"),("HUNTRESS","女猎手"),
            ("DUELIST","决斗家"),("CLERIC","牧师"),("FREEMAN","绅士"),("FRIAR","修士"),
            ("PRINCESS","矮人公主"),("DM400","DM-400"),("NINJA","忍者"))
    if set(key for key,_ in roster)!=HEROES:
        raise ValueError("职业列表与服务端不一致")
    print("首次创建房间：选择两名玩家的初始职业。之后重启沿用原房间。")
    for i,(_,name) in enumerate(roster,1):
        print(f"  {i}. {name}")
    def selection(seat,default):
        while True:
            raw=input(f"玩家 {seat+1} 职业编号（回车默认 {roster[default][1]}）：").strip()
            if not raw:
                return roster[default][0]
            if raw.isdigit() and 1<=int(raw)<=len(roster):
                return roster[int(raw)-1][0]
            print("请输入列表中的编号。")
    return hero0 or selection(0,0),hero1 or selection(1,1)


def choose_hardcore() -> bool:
    print("首次创建房间：选择联机模式；创建后不可更改。")
    print("  1. 普通（默认）：共享视野、探索及物品鉴定信息")
    print("  2. 硬核：各自视野、探索及物品鉴定信息")
    while True:
        choice=input("房间模式编号（回车默认普通）：").strip()
        if choice in ("", "1"):
            return False
        if choice == "2":
            return True
        print("请输入 1 或 2。")


def launch(package: Path, state_arg: Path | None, host_arg: str | None, usb: bool, port: int,
           seed: int | None, hero0: str | None, hero1: str | None, java: str, keytool: str,
           interactive: bool=False, hardcore: bool | None = None) -> int:
    manifest, archive = accepted_manifest(package)
    if not 1024 <= port <= 65535:
        raise ValueError("Use a non-privileged local port")
    host = detect_address(host_arg, usb)
    state = private_state(state_arg or Path.home() / ".tpd-coop" / "rooms" / manifest["commit"][:12], package)
    room_identity=state/"room-config.json"
    if not room_identity.exists() and not room_identity.is_symlink():
        if interactive and sys.stdin.isatty():
            if hardcore is None:
                hardcore=choose_hardcore()
            hero0,hero1=choose_heroes(hero0,hero1)
        # Real rooms use a fresh original generation seed by default; unlike
        # diagnostic fixtures, a new room is never forced to one fixed seed.
        if seed is None:
            seed=secrets.randbits(63)
    config = room_config(state, manifest, seed, hero0, hero1, hardcore)
    version = subprocess.run([java, "-version"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                             text=True, check=True).stdout
    match = re.search(r'version "(\d+)', version)
    if not match or int(match[1]) < 17:
        raise ValueError("Java 17 or newer required")
    key, password, pin = tls_identity(state, keytool)
    invite_dir = invitations(state, config, host, port, pin)
    room = state / "room"
    if room.is_symlink():
        raise ValueError("Room cannot be a symbolic link")
    room.mkdir(mode=0o700, exist_ok=True)
    if not room.is_dir() or (os.name == "posix" and room.stat().st_mode & 0o077):
        raise ValueError("Room must be a private directory")
    env = {k: v for k, v in os.environ.items() if not k.startswith("TPD_NATIVE_")}
    env.update(TPD_NATIVE_BIND=host, TPD_NATIVE_SLOT0_TOKEN=config["slot0"], TPD_NATIVE_SLOT1_TOKEN=config["slot1"],
               TPD_NATIVE_TLS_KEYSTORE=str(key), TPD_NATIVE_TLS_PASSWORD=password)
    with tempfile.TemporaryDirectory(prefix="runtime-", dir=state) as runtime:
        extract_runtime(archive, Path(runtime))
        command = [java, "-Dfile.encoding=UTF-8", "-cp", "lib/*", ENTRY, "assets", str(room), str(port),
                   str(config["seed"]), config["hero0"], config["hero1"], native_room_mode(config)]
        log_fd, log_name = tempfile.mkstemp(prefix="server-", suffix=".log", dir=state)
        log = Path(log_name)
        with os.fdopen(log_fd, "wb") as stream:
            process = subprocess.Popen(command, cwd=runtime, env=env, stdout=stream, stderr=subprocess.STDOUT)
        print("Private server log:", log, flush=True)
        try:
            tls_ready(process, host, port, pin, log)
            print(f"Local co-op server ready at {host}:{port} (pinned TLS, protocol {config['protocol']}; room mode {native_room_mode(config)}).", flush=True)
            print("房间模式：" + ("硬核（各自探索及鉴定）" if config["hardcore"] else "普通（共享探索及鉴定）"), flush=True)
            print("Private invitations:", invite_dir, flush=True)
            print("Send player-1.txt and player-2.txt separately. Use the matching code in the game lobby.", flush=True)
            print("Stop with Ctrl+C. No router, firewall or VPS changes.", flush=True)
            return process.wait()
        except KeyboardInterrupt:
            return 0
        finally:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=20)
                except subprocess.TimeoutExpired:
                    process.kill(); process.wait(timeout=10)


def self_test() -> None:
    for valid in ("10.31.0.42", "172.16.2.5", "192.168.2.8", "127.0.0.1"):
        assert address(valid) == valid
    for invalid in ("0.0.0.0", "8.8.8.8", "192.0.2.1", "169.254.1.2", "example.invalid", "::"):
        try:
            address(invalid)
            raise AssertionError("unsafe address accepted")
        except ValueError:
            pass
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        config = {"protocol": 81, "slot0": "a"*64, "slot1": "b"*64}
        key, _, pin = tls_identity(root, "keytool")
        assert len(pin) == 64 and key.is_file()
        assert tls_identity(root, "keytool")[2] == pin
        output = invitations(root, config, "192.168.2.8", 27182, pin)
        assert invitations(root, config, "192.168.2.8", 27182, pin) == output
        assert output != invitations(root, config, "127.0.0.1", 27182, pin)
        try:
            invitations(root, config, "192.168.2.8", 27182, "c"*64)
            raise AssertionError("wrong certificate accepted")
        except ValueError:
            pass
        (root/"MANIFEST.json").write_text(json.dumps({"schema": 1, "status": "installable-debug-diagnostic-built-not-release"}))
        try:
            accepted_manifest(root)
            raise AssertionError("debug manifest accepted")
        except ValueError:
            pass
    assert detect_address(None, True) == "127.0.0.1"
    from unittest.mock import patch
    with patch("builtins.input", side_effect=[""]):
        assert choose_hardcore() is False
    with patch("builtins.input", side_effect=["invalid", "2"]):
        assert choose_hardcore() is True
    with patch("builtins.input", side_effect=["1"]):
        assert choose_hardcore() is False
    print("PASS local release TLS identity, private invitations, address, diagnostic rejection and new-room mode choice")


def main() -> None:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--self-test", action="store_true")
    p.add_argument("--package", type=Path, default=Path(__file__).resolve().parent)
    p.add_argument("--state", type=Path)
    mode = p.add_mutually_exclusive_group()
    mode.add_argument("--lan-host")
    mode.add_argument("--usb", action="store_true")
    p.add_argument("--port", type=int, default=PORT)
    p.add_argument("--seed", type=int)
    p.add_argument("--choose-heroes", action="store_true", help="Choose the mode and classes when creating a new room")
    add_room_mode_argument(p)
    p.add_argument("--hero0", choices=sorted(HEROES)); p.add_argument("--hero1", choices=sorted(HEROES))
    p.add_argument("--java", default="java"); p.add_argument("--keytool", default="keytool")
    a = p.parse_args()
    if a.self_test:
        self_test(); return
    try:
        sys.exit(launch(a.package.resolve(), a.state, a.lan_host, a.usb, a.port, a.seed, a.hero0, a.hero1, a.java, a.keytool, a.choose_heroes, a.hardcore))
    except (ValueError, OSError, subprocess.SubprocessError) as exc:
        # Do not print arbitrary subprocess diagnostics/env or invitations.
        print(str(exc) if isinstance(exc, ValueError) else "Local release launcher failed; check Java 17, Python 3 and local network", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
