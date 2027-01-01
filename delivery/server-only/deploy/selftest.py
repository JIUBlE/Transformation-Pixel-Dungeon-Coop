#!/usr/bin/env python3
"""Validate the explicit private commissioning gate; no host access."""
import json
from pathlib import Path
import tempfile
import guard
def main():
    with tempfile.TemporaryDirectory() as d:
        p=Path(d)/"gate.json"
        r=guard.template()
        def reject(record):
            p.write_text(json.dumps(record),encoding="utf-8")
            try:guard.verify_gate(p)
            except ValueError:return
            raise AssertionError("bad authorization accepted")
        reject(r)
        r["ownerPrivateRoomApproved"]=True
        reject(r)
        r["approvedBy"]="SELFTEST ONLY"
        p.write_text(json.dumps(r),encoding="utf-8")
        guard.verify_gate(p)
        reject(dict(r,apkSha256="0"*64))
        reject(dict(r,releaseReady=True))
        reject(dict(r,scope="public-production"))
    print("PASS wrong candidate, full-release promotion and missing private approval rejected. No deployment.")
if __name__=="__main__":main()
