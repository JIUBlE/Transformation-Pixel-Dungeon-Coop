#!/usr/bin/env python3
"""Reject incomplete/mismatched gate evidence before any SSH command."""
import contextlib
import json
from pathlib import Path
import tempfile
import guard
def main():
    with tempfile.TemporaryDirectory() as d:
        p=Path(d)/"gate.json"
        r=guard.template()
        def test_reject(record):
            p.write_text(json.dumps(record),encoding="utf-8")
            try: guard.verify_gate(p)
            except ValueError: return
            raise AssertionError("incomplete or modified acceptance was accepted")
        test_reject(r)
        r["releaseReady"]=r["deploymentAllowed"]=r["ownerApproval"]=True
        r["reviewedBy"]="SELFTEST ONLY"
        test_reject(r)
        for i,row in enumerate(r["checks"].values()):
            f=Path(d)/f"fixture-{i}.txt"
            f.write_text("Synthetic self-test data; not acceptance evidence.",encoding="utf-8")
            row.update(passed=True,evidence=f.name,sha256=guard.digest(f))
        p.write_text(json.dumps(r),encoding="utf-8")
        guard.verify_gate(p)
        # Synthetic fixture verifies the enforcement logic, not a real game release.
        invalid=dict(r, apkSha256="0"*64);test_reject(invalid)
        invalid=dict(r, ownerApproval=False);test_reject(invalid)
        (Path(d)/"fixture-0.txt").write_text("changed",encoding="utf-8")
        test_reject(r)
    print("PASS gate rejects missing, unapproved, mismatched and tampered evidence; no deployment attempted.")
if __name__=="__main__":main()
