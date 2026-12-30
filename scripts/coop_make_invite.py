#!/usr/bin/env python3
"""Create one private TLS seat invitation offline. Never connect, deploy, or print a credential."""
from __future__ import annotations

import argparse
import ipaddress
import json
import os
from pathlib import Path
import re
import sys

FIELDS = {"protocol", "host", "port", "seat", "certificateFingerprint", "seatToken"}
HEX64 = re.compile(r"[0-9a-f]{64}")

def host_allowed(value):
    if not isinstance(value, str) or not value or len(value) > 253 or not value.isascii():
        return False
    if ":" in value or re.fullmatch(r"[0-9.]+", value):
        if not re.fullmatch(r"[0-9A-Fa-f:.]+", value):
            return False
        try:
            ipaddress.ip_address(value)
            return True
        except ValueError:
            return False
    return all(re.fullmatch(r"[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?", part)
               for part in value.split("."))

def make_invitation(config, expected_protocol):
    if (not isinstance(config, dict) or set(config) != FIELDS
            or type(expected_protocol) is not int or expected_protocol <= 0
            or type(config["protocol"]) is not int or config["protocol"] != expected_protocol
            or not host_allowed(config["host"])
            or type(config["port"]) is not int or not 1 <= config["port"] <= 65535
            or type(config["seat"]) is not int or config["seat"] not in (0, 1)
            or any(not isinstance(config[k], str) or HEX64.fullmatch(config[k]) is None
                   for k in ("certificateFingerprint", "seatToken"))):
        raise ValueError("Invalid or incompatible single-seat invitation input")
    return "|".join(("TPDCOOP1", str(expected_protocol), config["host"], str(config["port"]),
                     str(config["seat"]), config["certificateFingerprint"], config["seatToken"]))

def current_protocol():
    source = Path(__file__).resolve().parents[1] / "core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopNativeProtocol.java"
    matches = re.findall(r"public static final int VERSION\s*=\s*([1-9][0-9]*);", source.read_text(encoding="utf-8"))
    if len(matches) != 1:
        raise ValueError("Cannot establish exact source protocol")
    return int(matches[0])

def outside_checkout(path):
    return not any((parent / marker).exists() for parent in path.parents
                   for marker in (".git", "MANIFEST.json", "settings.gradle", "SOURCE_INPUT.json"))

def no_repeat_keys(pairs):
    out = {}
    for key, value in pairs:
        if key in out:
            raise ValueError("Duplicate field")
        out[key] = value
    return out

def write_private_invitation(config_path, output, expected_protocol, windows_private_acl_confirmed=False):
    if config_path.is_symlink() or output.is_symlink() or output.exists():
        raise ValueError("Private regular input and new output are required")
    source = config_path.resolve(strict=True)
    destination = output.absolute()
    parent = destination.parent.resolve(strict=True)
    destination = parent / destination.name
    if not outside_checkout(source) or not outside_checkout(destination) or not source.is_file() or not parent.is_dir():
        raise ValueError("Keep private data outside a repository or handoff candidate")
    if os.name == "nt":
        if not windows_private_acl_confirmed:
            raise ValueError("Confirm Windows input and destination ACLs restrict access to your user")
    elif source.stat().st_mode & 0o077 or parent.stat().st_mode & 0o077:
        raise ValueError("Private input must be 0600 and output directory 0700")
    if source.stat().st_size > 4096:
        raise ValueError("Input too large")
    config = json.loads(source.read_text(encoding="utf-8"), object_pairs_hook=no_repeat_keys)
    code = make_invitation(config, expected_protocol)
    flags = os.O_WRONLY | os.O_CREAT | os.O_EXCL | getattr(os, "O_NOFOLLOW", 0)
    with os.fdopen(os.open(destination, flags, 0o600), "w", encoding="ascii", newline="\n") as f:
        f.write(code + "\n")
    # Do not print file contents, underlying JSON errors, or config location.

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--private-config", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--windows-private-acl-confirmed", action="store_true")
    args = parser.parse_args()
    try:
        write_private_invitation(args.private_config, args.output, current_protocol(),
                                 args.windows_private_acl_confirmed)
    except (ValueError, TypeError, KeyError, OSError, UnicodeError):
        print("Invitation not created: verify the private paths, exact source protocol, ACL and fields.", file=sys.stderr)
        return 1
    print("Single-seat private invitation created locally. No network, no release or deployment approval.")
    return 0

if __name__ == "__main__":
    sys.exit(main())
