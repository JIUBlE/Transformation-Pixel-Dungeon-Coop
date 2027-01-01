#!/usr/bin/env python3
"""Create independent player APK and exact matching server-only package from verified CI."""
from __future__ import annotations
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import zipfile

BASE=Path(__file__).resolve().parent
REPO=BASE.parents[1]
COVERAGE="two-android-api33-emulators-routed-tls-clipboard-invite-ui-map-tap-and-hud"
REQUIRED={
    "hazard-disclosure-regression","Lost teammate coordinates never intercept a real map tap",
    "paired-android-tls",
    *("Full native regression - "+x for x in (
        "core-and-persistence-1","core-and-persistence-2",
        "classes-and-missile-1","classes-and-missile-2","classes-and-missile-3","classes-and-missile-4",
        "coop-items-and-economy-1","coop-items-and-economy-2","coop-items-and-economy-3",
        "wands","early-bosses","assisted-dungeon","late-game-and-admission")),
}
def sha(p):
    h=hashlib.sha256()
    with p.open("rb") as f:
        for chunk in iter(lambda:f.read(1024*1024),b""):h.update(chunk)
    return h.hexdigest()

def main():
    a=argparse.ArgumentParser(__doc__)
    a.add_argument("--candidate",type=Path,required=True)
    a.add_argument("--ci-run",type=Path,required=True)
    a.add_argument("--privacy-run",type=Path,required=True)
    a.add_argument("--expected-commit",required=True)
    a.add_argument("--tag",required=True)
    a.add_argument("--output",type=Path,required=True)
    args=a.parse_args()
    c=args.candidate.resolve()
    r=json.loads((c/"PAIR-PASS.json").read_text(encoding="utf-8"))
    run=json.loads(args.ci_run.read_text(encoding="utf-8"))
    privacy=json.loads(args.privacy_run.read_text(encoding="utf-8"))
    if not re.fullmatch("[0-9a-f]{40}",args.expected_commit):
        raise ValueError("Expected a fixed commit")
    if (r.get("commit"),r.get("protocol"),r.get("coverage"),r.get("releaseReady"),r.get("deploymentAllowed"))!=(args.expected_commit,91,COVERAGE,False,False):
        raise ValueError("Actual TLS/UI Android pair receipt required")
    for source in (run,privacy):
        if source.get("headSha")!=args.expected_commit or source.get("conclusion")!="success" or source.get("status")!="completed":
            raise ValueError("Cloud CI and privacy must complete successfully on this exact tested commit")
    checks=run.get("jobs")
    if {j.get("name") for j in checks}!=REQUIRED or len(checks)!=len(REQUIRED) or any(j.get("conclusion")!="success" for j in checks):
        raise ValueError("Required cloud jobs missing or failed")
    apk=c/"TPD-coop-local.apk";server=c/"TPD-coop-native-server.zip";source=c/"source.zip"
    if sha(apk)!=r.get("apkSha256") or sha(server)!=r.get("serverSha256"):
        raise ValueError("APK/server differs from actual tested artifacts")
    for f in (apk,server,source):
        with zipfile.ZipFile(f) as z:
            if z.testzip() is not None:raise ValueError("Corrupt artifact")
    out=args.output.resolve()
    out.mkdir(parents=True,exist_ok=False)
    shutil.copyfile(apk,out/"TPD-coop.apk")
    shutil.copyfile(source,out/"TPD-coop-source.zip")
    kit=out/"server-kit"
    (kit/"payload").mkdir(parents=True)
    (kit/"deploy").mkdir()
    for n in ("TPD-coop-native-server.zip","PAIR-PASS.json","LICENSE.txt","NATIVE_SERVER_RUNTIME.md"):
        shutil.copyfile(c/n,kit/"payload"/n)
    receipt=dict(schema=1,commit=args.expected_commit,protocol=91,
                 apkSha256=sha(apk),serverSha256=sha(server),
                 workflowRun=run.get("url"),privacyRun=privacy.get("url"),
                 cloudAndroidReady=True,cloudRegressionPassed=True,releaseReady=False,
                 checks=[{"name":j["name"],"conclusion":j["conclusion"]} for j in checks],
                 scope="actual two API33 emulators through title clipboard invite and routed TLS; native automated regression only, real phone WAN and complete release remain unverified")
    (kit/"payload"/"CLIENT-CI-PASS.json").write_text(json.dumps(receipt,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    values={"@COMMIT@":args.expected_commit,"@SERVER@":sha(server),"@APK@":sha(apk),
            "@PAIR_PROOF@":sha(c/"PAIR-PASS.json"),"@CLOUD_PROOF@":sha(kit/"payload"/"CLIENT-CI-PASS.json"),
            "@APK_URL@":f"https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/releases/download/{args.tag}/TPD-coop.apk"}
    for f in sorted((BASE/"deploy").iterdir()):
        if not f.is_file():continue
        content=f.read_text(encoding="utf-8")
        for k,v in values.items():content=content.replace(k,v)
        (kit/"deploy"/f.name).write_text(content,encoding="utf-8")
    shutil.copyfile(REPO/"ops/tpd-coop-native-preflight.sh",kit/"deploy/tpd-coop-native-preflight.sh")
    shutil.copyfile(BASE/"给本地Agent.txt",kit/"给本地Agent.txt")
    subprocess.run([sys.executable,"-B","-c","import guard,json; from pathlib import Path; Path('private-room-approval-template.json').write_text(json.dumps(guard.template(),indent=2)+'\\n',encoding='utf-8')"],cwd=kit/"deploy",check=True)
    for cmd in (["--verify-only"],["--local-tls-probe"]):
        subprocess.run([sys.executable,"-B",str(kit/"deploy/agent-deploy.py"),*cmd],check=True)
    subprocess.run([sys.executable,"-B",str(kit/"deploy/selftest.py")],check=True)
    for f in ("install-vps.sh","rollback-vps.sh","tpd-coop-native-preflight.sh"):
        subprocess.run(["bash","-n",str(kit/"deploy"/f)],check=True)
    with zipfile.ZipFile(out/"TPD-coop-server-kit.zip","x") as z:
        for p in sorted(kit.rglob("*")):
            if p.is_file():
                z.write(p,p.relative_to(kit).as_posix(),compress_type=zipfile.ZIP_STORED if p.suffix==".zip" else zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(out/"TPD-coop-server-kit.zip") as z:
        if z.testzip() is not None or any(n.endswith(".apk") or "__pycache__" in n for n in z.namelist()):
            raise ValueError("Server-only kit corrupted or includes an APK/build cache")
    shutil.copyfile(kit/"payload"/"CLIENT-CI-PASS.json",out/"CLIENT-CI-PASS.json")
    shutil.copyfile(c/"PAIR-PASS.json",out/"PAIR-PASS.json")
    for i in (0,1):shutil.copyfile(c/f"seat-{i}.png",out/f"seat-{i}.png")
    shutil.rmtree(kit)
    files=sorted(out.iterdir())
    (out/"SHA256SUMS.txt").write_text("".join(f"{sha(f)}  {f.name}\n" for f in files),encoding="ascii")
    print("PASS direct player APK, matching no-build server kit, corresponding source and actual cloud proof.")
if __name__=="__main__":main()
