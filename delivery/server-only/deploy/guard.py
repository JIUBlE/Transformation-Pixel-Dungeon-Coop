#!/usr/bin/env python3
"""Pin the exact cloud-tested client/authority; do not promote it to full release."""
import hashlib
import json
from pathlib import Path

COMMIT = "@COMMIT@"
PROTOCOL = 91
APK = "@APK@"
SERVER = "@SERVER@"
PAIR_PROOF = "@PAIR_PROOF@"
CLOUD_PROOF = "@CLOUD_PROOF@"
APK_URL = "@APK_URL@"
SCOPE = "private-two-player-commissioning"
COVERAGE = "two-android-api33-emulators-routed-tls-clipboard-invite-ui-map-tap-and-hud"

def digest(path):
    with Path(path).open("rb") as f:
        h = hashlib.sha256()
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
        return h.hexdigest()

def verify_payload(payload):
    for name, expected in (
        ("TPD-coop-native-server.zip", SERVER),
        ("PAIR-PASS.json", PAIR_PROOF),
        ("CLIENT-CI-PASS.json", CLOUD_PROOF),
    ):
        p = payload / name
        if p.is_symlink() or not p.is_file() or digest(p) != expected:
            raise ValueError("Candidate integrity failed: " + name)
    r = json.loads((payload / "PAIR-PASS.json").read_text(encoding="utf-8"))
    if (r.get("commit"), r.get("protocol"), r.get("apkSha256"), r.get("serverSha256"),
        r.get("coverage"), r.get("releaseReady"),r.get("deploymentAllowed")) != (COMMIT, PROTOCOL, APK, SERVER, COVERAGE,False,False):
        raise ValueError("Paired Android evidence mismatch")
    c=json.loads((payload/"CLIENT-CI-PASS.json").read_text(encoding="utf-8"))
    if (c.get("commit"),c.get("protocol"),c.get("apkSha256"),c.get("serverSha256"),
        c.get("cloudAndroidReady"),c.get("cloudRegressionPassed"),c.get("releaseReady"))!=(COMMIT,PROTOCOL,APK,SERVER,True,True,False):
        raise ValueError("Cloud acceptance evidence mismatch")
    if not c.get("checks") or any(x.get("conclusion")!="success" for x in c["checks"]):
        raise ValueError("Cloud tests incomplete")

def template():
    return dict(schema=2, scope=SCOPE, commit=COMMIT, protocol=PROTOCOL, apkSha256=APK,
                serverSha256=SERVER, cloudReceiptSha256=CLOUD_PROOF,
                releaseReady=False, ownerPrivateRoomApproved=False, approvedBy="")

def verify_gate(path, verify_evidence=True):
    r=json.loads(path.read_text(encoding="utf-8"))
    fixed=template()
    if set(r)!=set(fixed) or any(r[k]!=fixed[k] for k in fixed if k not in ("ownerPrivateRoomApproved","approvedBy")):
        raise ValueError("Private-room approval does not identify exact cloud-tested candidate")
    if r["ownerPrivateRoomApproved"] is not True or not isinstance(r["approvedBy"],str) or not r["approvedBy"].strip():
        raise ValueError("STOP: obtain explicit owner approval for private commissioning, not full release")
    return r

if __name__=="__main__":
    import sys
    if len(sys.argv)==3 and sys.argv[1]=="--remote-gate":
        verify_gate(Path(sys.argv[2]),verify_evidence=False)
        print("Exact cloud-tested private-room identity and owner authorization present.")
    elif len(sys.argv)==2 and sys.argv[1]=="--verify":
        verify_payload(Path(__file__).resolve().parent.parent/"payload")
        print("PASS exact server archive, real Android TLS pair receipt and cloud regression receipt.")
    else:
        raise SystemExit("Use --verify or --remote-gate.")
