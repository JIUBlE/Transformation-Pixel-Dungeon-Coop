#!/usr/bin/env python3
"""Sign two exact diagnostic APKs with one disposable key and run the actual
nondebuggable Android co-op UI probe. Never publish keys or signed test APKs.
"""
from __future__ import annotations

import argparse
import re
from pathlib import Path
import subprocess
import sys
import tempfile

from coop_build_verify import ROOT, digest
from coop_release_signing import ALIAS, PASS_ENV, init_key, key_env, sdk_tools, sign, checked


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--commit",required=True)
    parser.add_argument("--unsigned-apk",type=Path,required=True)
    parser.add_argument("--test-apk",type=Path,required=True)
    parser.add_argument("--server",type=Path,required=True)
    parser.add_argument("--sdk",type=Path,required=True)
    parser.add_argument("--devices",nargs=2,required=True)
    parser.add_argument("--receipt",type=Path,required=True)
    parser.add_argument("--move-probe",action="store_true")
    parser.add_argument("--hardcore",action="store_true")
    args=parser.parse_args()
    if args.hardcore and not args.move_probe:raise ValueError("Hardcore is an isolated move-probe option")
    if (not re.fullmatch(r"[0-9a-f]{40}",args.commit)
            or subprocess.check_output(["git","rev-parse","HEAD"],cwd=ROOT).decode().strip()!=args.commit):
        raise ValueError("Wrong fixed source")
    version=re.findall(r"(?m)^\s*appVersionCode\s*=\s*([0-9]+)\s*$",(ROOT/"build.gradle").read_text())
    if len(version)!=1:raise ValueError("Missing exact build version")
    for source in (args.unsigned_apk,args.test_apk,args.server):
        if not source.is_file() or source.is_symlink():raise ValueError("Missing exact diagnostic artifact")
    with tempfile.TemporaryDirectory(prefix="tpd-android-release-probe-private-") as directory:
        root=Path(directory)
        keys=root/"keys"
        fp=init_key(keys)
        app=root/"app.apk";test=root/"test.apk"
        actual,_=sign(keys,args.sdk,args.unsigned_apk,app,digest(args.unsigned_apk),int(version[0]))
        if actual!=fp:raise ValueError("Wrong disposable app signature")
        key,env=key_env(keys)
        _,apksigner=sdk_tools(args.sdk)
        checked([apksigner,"sign","--ks",key,"--ks-type","PKCS12","--ks-key-alias",ALIAS,
                 "--ks-pass","env:"+PASS_ENV,"--key-pass","env:"+PASS_ENV,
                 "--out",test,args.test_apk],env)
        report=checked([apksigner,"verify","--verbose","--print-certs",test],capture=True).decode()
        if re.findall(r"Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-f]{64})",report)!=[fp]:
            raise ValueError("Test APK signer differs from nondebuggable app")
        print("PASS same disposable signing identity for both exact test APKs (not owner release)",flush=True)
        # Only the certificate SHA-256 (public fingerprint), never password or
        # private key, is passed to the shared probe.
        return subprocess.run([sys.executable,str(ROOT/"scripts/coop_android_dual_smoke.py"),
                               "--commit",args.commit,"--apk",str(app),"--test-apk",str(test),
                               "--server",str(args.server),"--sdk",str(args.sdk),
                               "--devices",*args.devices,"--receipt",str(args.receipt),
                               "--variant","coop-release","--disposable-signer-sha256",fp]
                               +(["--move-probe"] if args.move_probe else [])
                               +(["--hardcore"] if args.hardcore else []),cwd=ROOT).returncode


if __name__=="__main__":
    try:raise SystemExit(main())
    except (OSError,ValueError,RuntimeError,subprocess.SubprocessError) as exc:
        print("Private release probe signing/build validation failed:",type(exc).__name__,flush=True)
        raise SystemExit(1)
