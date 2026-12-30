#!/usr/bin/env python3
"""Reassemble the previously tested exact handoff contents from a pinned CI artifact."""
import argparse
import hashlib
import json
from pathlib import Path
import zipfile

BASE=Path(__file__).resolve().parent
REPO=BASE.parents[1]
ORIGINAL={
    "deploy/ACCEPTANCE_MATRIX.md":"docs/coop/ACCEPTANCE_MATRIX.md",
    "deploy/AGENT_PROMPT.md":"docs/coop/AGENT_PROMPT.md",
    "deploy/FINAL_DELIVERY_CONTRACT.md":"docs/coop/FINAL_DELIVERY_CONTRACT.md",
    "deploy/private-deployment.example.json":"ops/private-deployment.example.json",
    "deploy/tpd-coop-native-preflight.sh":"ops/tpd-coop-native-preflight.sh",
}
def sha(p):
    with p.open("rb") as f:
        return hashlib.file_digest(f,"sha256").hexdigest()
def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--payload",type=Path,required=True,help="Downloaded original CI artifact directory")
    parser.add_argument("--output",type=Path,required=True)
    a=parser.parse_args()
    manifest=json.loads((BASE/"handoff-manifest.json").read_text(encoding="utf-8"))
    paths={}
    for name,meta in manifest.items():
        if name.startswith("payload/"): p=a.payload/name.removeprefix("payload/")
        elif name in ORIGINAL:p=REPO/ORIGINAL[name]
        else:p=BASE/name
        if p.is_symlink() or not p.is_file() or p.stat().st_size!=meta["bytes"] or sha(p)!=meta["sha256"]:
            raise SystemExit("STOP: missing or mismatched original handoff file: "+name)
        paths[name]=p
    if len(paths)!=28:raise SystemExit("STOP: unexpected handoff file set")
    pair=json.loads(paths["payload/PAIR-PASS.json"].read_text(encoding="utf-8"))
    if (pair["commit"]!="d254ce301cb954ebe6083864c5359101e5e5fc5c" or pair["protocol"]!=91
            or pair["releaseReady"] is not False or pair["deploymentAllowed"] is not False):
        raise SystemExit("STOP: original candidate receipt is not intact")
    a.output.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(a.output,"x",allowZip64=True) as z:
        for name,p in sorted(paths.items()):
            z.write(p,name,compress_type=zipfile.ZIP_STORED if p.suffix in (".apk",".zip",".png") else zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(a.output) as z:
        if z.testzip() is not None or set(z.namelist())!=set(manifest):
            raise SystemExit("STOP: assembled archive corrupt")
        for name,meta in manifest.items():
            with z.open(name) as f:
                if hashlib.file_digest(f,"sha256").hexdigest()!=meta["sha256"]:
                    raise SystemExit("STOP: assembled file changed "+name)
    print("PASS all 28 original handoff files match exact content hashes; publication is not deployment approval.")
    print(sha(a.output),a.output.name)
if __name__=="__main__":
    main()
