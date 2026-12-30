#!/usr/bin/env python3
"""Prepare a private, local-only deployment plan; no SSH or host mutations."""
from __future__ import annotations

import argparse
import ipaddress
import json
import os
from pathlib import Path
import re
import sys

HEROS = {"WARRIOR", "MAGE", "ROGUE", "HUNTRESS", "DUELIST", "CLERIC", "FREEMAN", "FRIAR", "PRINCESS", "DM400", "RATKING"}
FIELDS = {"sshHost", "sshPort", "sshUser", "sshIdentityFile", "gameHost",
          "gameExternalPort", "gameInternalPort", "seed", "hero0", "hero1"}


def host(value):
    if not isinstance(value, str) or not value or value != value.strip() or len(value) > 253:
        return False
    try:
        ipaddress.ip_address(value)
        return True
    except ValueError:
        return all(re.fullmatch(r"[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?", label)
                   for label in value.split("."))


def validate_config(config):
    if not isinstance(config, dict) or set(config) != FIELDS:
        raise ValueError("Use exact private example fields; never add passwords, tokens or private-key contents")
    if not host(config["sshHost"]) or not host(config["gameHost"]):
        raise ValueError("SSH host and game host must be independently confirmed IP addresses or DNS names")
    if not isinstance(config["sshUser"], str) or not re.fullmatch(r"[A-Za-z_][A-Za-z0-9_-]{0,31}", config["sshUser"]):
        raise ValueError("Invalid authorized SSH username (host mapping must be confirmed separately)")
    if any(type(config[key]) is not int or not 1 <= config[key] <= 65535
           for key in ("sshPort", "gameExternalPort")) or config["gameInternalPort"] != 27182:
        raise ValueError("Supply both confirmed external ports; internal game TCP port is fixed at 27182")
    if type(config["seed"]) is not int or not -(2**63) <= config["seed"] < 2**63:
        raise ValueError("Invalid room seed")
    if config["hero0"] not in HEROS or config["hero1"] not in HEROS:
        raise ValueError("Choose native hero classes")
    key = config["sshIdentityFile"]
    if key is not None and (not isinstance(key, str) or not Path(key).expanduser().is_file()):
        raise ValueError("SSH identity path missing; use null for existing SSH agent or interactive authorized login")
    return config


def make_plan(config: dict, commit: str) -> dict:
    config = validate_config(config)
    if not re.fullmatch(r"[a-f0-9]{40}", commit):
        raise ValueError("Provide a pinned candidate SHA")
    command = ["ssh", "-o", "StrictHostKeyChecking=yes", "-p", str(config["sshPort"])]
    if config["sshIdentityFile"] is not None:
        command += ["-i", str(Path(config["sshIdentityFile"]).expanduser().resolve()), "-o", "IdentitiesOnly=yes"]
    command += [f'{config["sshUser"]}@{config["sshHost"]}', "bash", "-s", "--"]
    return {
        "schema": 1, "commit": commit, "releaseReady": False, "deploymentAllowed": False,
        "scope": "PRIVATE LOCAL PLAN ONLY. NO SSH executed. This is not release approval.",
        "sshPreflightArgvAfterApproval": command,
        "sshPreflightStdin": "tpd-coop-native-preflight.sh",
        "gameHost": config["gameHost"], "gameExternalPort": config["gameExternalPort"],
        "gameInternalPort": 27182, "protocol": "TCP/TLS",
        "room": {"seed": config["seed"], "hero0": config["hero0"], "hero1": config["hero1"]},
        "isolation": {"unit": "tpd-coop-native.service", "root": "/opt/tpd-coop-native",
                      "state": "/var/lib/tpd-coop-native", "configuration": "/etc/tpd-coop-native"},
        "next": [
            "Await final release acceptance for this exact commit and separate deployment authorization.",
            "Independently confirm host key, both external NAT mappings and TCP-only game mapping to 27182.",
            "Only then execute the read-only SSH preflight; collisions or insufficient resource reserve require user review.",
            "Use the dedicated unit and atomic release/current, full private backup and isolated rollback described by LOCAL_BUILD_HANDOFF.md.",
            "Generate new TLS PKCS12 and two separate 32-byte random seat tokens locally in private storage, never in Git or shared candidate.",
            "After actual external TLS two-seat synchronization passes, produce two independently private connection packages; never include another seat token, TLS private key or SSH credential."
        ],
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--private-config", required=True, type=Path)
    parser.add_argument("--commit", required=True)
    parser.add_argument("--output", required=True, type=Path, help="New PRIVATE plan JSON, outside source/package")
    args = parser.parse_args()
    try:
        source = args.private_config.resolve(strict=True)
        destination = args.output.absolute()
        # The config/plan must not be in the source checkout or extracted candidate.
        for path in (source, destination.resolve()):
            if any((parent / "MANIFEST.json").exists() or (parent / "settings.gradle").exists() or (parent / ".git").exists()
                   for parent in path.parents):
                raise ValueError("Keep this private configuration and plan outside Git and candidate package")
        if args.private_config.is_symlink() or args.output.is_symlink() or destination.exists() or not destination.parent.is_dir():
            raise ValueError("Use private regular configuration and a new output file; no overwrite")
        if os.name != "nt" and (source.stat().st_mode & 0o077 or destination.parent.stat().st_mode & 0o077):
            raise ValueError("Private config must be mode 0600 and output directory mode 0700")
        if not source.is_file():
            raise ValueError("Private config must be a regular file")
        plan = make_plan(json.loads(source.read_text(encoding="utf-8")), args.commit)
        with os.fdopen(os.open(destination, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "w", encoding="utf-8") as f:
            json.dump(plan, f, ensure_ascii=False, indent=2)
            f.write("\n")
        print("Private plan prepared; NO SSH, NO deploy permission, NO host changes. Review local plan privately.")
        return 0
    except (ValueError, TypeError, KeyError, OSError) as exc:
        print("Private plan stopped:", exc, file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
