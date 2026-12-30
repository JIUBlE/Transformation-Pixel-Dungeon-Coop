#!/usr/bin/env python3
"""Create separate private versioned invitations from existing seat credentials."""
import argparse
import hashlib
import ipaddress
import os
from pathlib import Path
import re
import ssl
import tempfile

HEX = re.compile(r"[0-9a-f]{64}")
LABEL = re.compile(r"[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?")


def valid_host(host):
    if not host or len(host) > 253:
        return False
    if ":" in host:
        if not re.fullmatch(r"[0-9A-Fa-f:.]+", host):
            return False
        try:
            ipaddress.IPv6Address(host)
            return True
        except ValueError:
            return False
    if re.fullmatch(r"[0-9.]+", host):
        try:
            ipaddress.IPv4Address(host)
            return True
        except ValueError:
            return False
    return all(LABEL.fullmatch(label) for label in host.split("."))


def generate(protocol, host, port, pin, output, tokens):
    if not isinstance(protocol, int) or not 1 <= protocol <= 2147483647:
        raise ValueError("Invalid protocol version")
    if not valid_host(host) or not 1 <= port <= 65535:
        raise ValueError("Invalid endpoint")
    if not (HEX.fullmatch(pin) or (not pin and host in ("127.0.0.1", "::1"))):
        raise ValueError("A remote endpoint requires a trusted TLS fingerprint")
    if len(tokens) != 2 or not all(HEX.fullmatch(t or "") for t in tokens) or tokens[0] == tokens[1]:
        raise ValueError("Supply two distinct server-issued credentials in the seat environment")
    output = Path(output)
    invitations = [f"TPD1|{protocol}|{host}|{port}|{seat}|{pin}|{tokens[seat]}\n" for seat in range(2)]
    # Never alter an existing directory.
    output.mkdir(mode=0o700)
    created = []
    try:
        for seat, invitation in enumerate(invitations):
            path = output / f"player-{seat+1}.txt"
            fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
            created.append(path)
            with os.fdopen(fd, "w", encoding="ascii", newline="\n") as handle:
                handle.write(invitation)
    except BaseException:
        for path in created:
            path.unlink()
        output.rmdir()
        raise


def self_test():
    # Synthetic data only; do not read actual credentials during self-test.
    tokens = ("a" * 64, "b" * 64)
    with tempfile.TemporaryDirectory() as root:
        root = Path(root)
        for i, (host, pin) in enumerate((("127.0.0.1", ""), ("::1", ""), ("example.invalid", "c"*64))):
            out = root / str(i)
            generate(81, host, 27182, pin, out, tokens)
            for seat in range(2):
                assert (out / f"player-{seat+1}.txt").read_text().strip().split("|") == [
                    "TPD1", "81", host, "27182", str(seat), pin, tokens[seat]]
                if os.name == "posix":
                    assert (out / f"player-{seat+1}.txt").stat().st_mode & 0o077 == 0
            try:
                generate(81, host, 27182, pin, out, tokens)
                raise AssertionError("Overwrite permitted")
            except FileExistsError:
                pass
        for host, pin, ts in (("example.invalid", "", tokens), ("bad|host", "", tokens),
                              ("127.000.0.1", "", tokens), ("127.0.0.1", "", (tokens[0], tokens[0])),
                              ("127.0.0.1", "x"*64, tokens), (":::", "", tokens)):
            try:
                generate(81, host, 27182, pin, root/"invalid", ts)
                raise AssertionError("Invalid invitation accepted")
            except ValueError:
                assert not (root/"invalid").exists()
    print("PASS private invitation generator")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--self-test", action="store_true")
    p.add_argument("--protocol", type=int)
    p.add_argument("--host")
    p.add_argument("--port", type=int)
    group = p.add_mutually_exclusive_group()
    group.add_argument("--pin", default="")
    group.add_argument("--certificate", type=Path)
    p.add_argument("--output", type=Path)
    a = p.parse_args()
    if a.self_test:
        self_test()
        return
    if None in (a.protocol, a.host, a.port, a.output):
        p.error("--protocol, --host, --port, and --output are required")
    try:
        pin = a.pin
        if a.certificate:
            pin = hashlib.sha256(ssl.PEM_cert_to_DER_cert(a.certificate.read_text(encoding="ascii"))).hexdigest()
        generate(a.protocol, a.host, a.port, pin, a.output,
                 (os.getenv("TPD_NATIVE_SLOT0_TOKEN"), os.getenv("TPD_NATIVE_SLOT1_TOKEN")))
    except (ValueError, OSError):
        p.exit(1, "Could not generate invitations. Check endpoint, protocol, certificate, seat credentials and fresh output directory.\n")
    print("Created private player-1.txt and player-2.txt. Send each only to its assigned player.")


if __name__ == "__main__":
    main()
