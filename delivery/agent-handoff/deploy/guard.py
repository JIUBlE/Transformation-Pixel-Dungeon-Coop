#!/usr/bin/env python3
"""Strict candidate verification and evidence gate; never generates passing evidence."""
import hashlib
import json
import re
from pathlib import Path

COMMIT = "d254ce301cb954ebe6083864c5359101e5e5fc5c"
PROTOCOL = 91
APK = "14b9b519435558f72202a8d2fc0607bf83492a97d687f91a4ad8c062fcf1c0ee"
SERVER = "df14e402d53881ad6b52bcedf9dbb411710b8a055abd75eb92e821ef93fd7d0c"
SOURCE = "38624d0dc6d7adfab681b181d7eee508f1157d8e6a7c258bddfcc1cfe4eb8d69"
CHECKS = (
    "exact-source-mandatory-encoding-and-full-regressions",
    "all-classes-items-boss-mechanics-and-economy",
    "assisted-mainline-and-ascent-real-engine",
    "two-actual-android-client-tls-invites-and-gameplay",
    "two-seat-reconnect-persistence-and-revive",
    "original-solo-save-reload-and-compatibility",
    "reviewed-full-acceptance-matrix-and-no-release-blockers",
)
def digest(path):
    with Path(path).open("rb") as f:
        h = hashlib.sha256()
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
        return h.hexdigest()

def verify_payload(payload):
    for name, expected in (
        ("TPD-coop-local.apk", APK), ("TPD-coop-native-server.zip", SERVER),
        ("source.zip", SOURCE),
    ):
        p = payload / name
        if p.is_symlink() or not p.is_file() or digest(p) != expected:
            raise ValueError("Candidate integrity failed: " + name)
    r = json.loads((payload / "PAIR-PASS.json").read_text(encoding="utf-8"))
    if (r.get("commit"), r.get("protocol"), r.get("apkSha256"), r.get("serverSha256"),
        r.get("releaseReady"), r.get("deploymentAllowed")) != (COMMIT, PROTOCOL, APK, SERVER, False, False):
        raise ValueError("Original candidate evidence mismatch")

def template():
    return dict(schema=1, commit=COMMIT, protocol=PROTOCOL, apkSha256=APK,
                serverSha256=SERVER, sourceSha256=SOURCE, releaseReady=False,
                deploymentAllowed=False, ownerApproval=False,
                reviewedBy="", checks={name:dict(passed=False, evidence="", sha256="") for name in CHECKS})

def verify_gate(path, verify_evidence=True):
    r = json.loads(path.read_text(encoding="utf-8"))
    fixed = template()
    if set(r) != set(fixed) or any(r[k] != fixed[k] for k in
        ("schema","commit","protocol","apkSha256","serverSha256","sourceSha256")):
        raise ValueError("Acceptance record does not identify this exact candidate")
    if any(r[k] is not True for k in ("releaseReady","deploymentAllowed","ownerApproval")):
        raise ValueError("STOP: final acceptance and owner deployment authorization are not recorded")
    if not isinstance(r["reviewedBy"], str) or not r["reviewedBy"].strip():
        raise ValueError("STOP: actual reviewer must be named")
    if not isinstance(r["checks"], dict) or set(r["checks"]) != set(CHECKS):
        raise ValueError("STOP: missing or extra acceptance checks")
    for name, row in r["checks"].items():
        if (not isinstance(row, dict) or set(row) != {"passed","evidence","sha256"} or row["passed"] is not True
            or not isinstance(row["evidence"],str) or not re.fullmatch(r"[A-Za-z0-9_.-]+\.(txt|json|log|pdf|zip)",row["evidence"])
            or not isinstance(row["sha256"],str) or not re.fullmatch(r"[a-f0-9]{64}",row["sha256"])):
            raise ValueError("STOP: acceptance incomplete: " + name)
        if verify_evidence:
            proof = path.parent / row["evidence"]
            if proof.is_symlink() or not proof.is_file() or proof.stat().st_size == 0 or digest(proof) != row["sha256"]:
                raise ValueError("STOP: actual evidence missing or changed: " + name)
    return r
if __name__ == "__main__":
    import sys
    if len(sys.argv)==3 and sys.argv[1]=="--remote-gate":
        verify_gate(Path(sys.argv[2]), verify_evidence=False)
        print("Exact candidate identity and declared approvals present.")
    elif len(sys.argv)==2 and sys.argv[1]=="--verify":
        verify_payload(Path(__file__).resolve().parent.parent/"payload")
        print("PASS exact APK, server, source and original paired receipt.")
    else:
        raise SystemExit("Use --verify or --remote-gate.")
