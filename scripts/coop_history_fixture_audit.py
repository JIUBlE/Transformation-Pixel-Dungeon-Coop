"""Classify retired historical test paths; never emit file contents.

Diagnostic only. Cannot override privacy_guard.py or authorize release.
A missing, ambiguous or suspicious object requires manual review.
"""
from __future__ import annotations
import ipaddress
import re
import subprocess
from pathlib import PurePosixPath

PREFIX="core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/"
ACTORS=(
 "CoopCloneMultiplicitySmoke", "CoopGlyphAuraSmoke", "CoopNovaReturnCrossSmoke",
 "CoopNovaReturnEntranceSmoke", "CoopOvergrowthSmoke", "CoopUnblessedAscentSmoke",
 "CoopUnblessedLandingSmoke", "CoopUnblessedProductionSmoke", "CoopWondrousDomainSmoke",
 "CoopWondrousGlyphSmoke", "CoopWondrousMetamorphSmoke", "CoopWondrousReturnSaveRejectSmoke",
 "CoopWondrousReturnSmoke", "CoopWondrousWeaponSmoke",
)
NETWORK=(
 "CoopCloneMultiplicityNetworkSmoke", "CoopOvergrowthNetworkSmoke",
 "CoopUnblessedAscentNetworkSmoke", "CoopUnblessedProductionNetworkSmoke",
 "CoopWondrousDomainNetworkSmoke", "CoopWondrousGlyphNetworkSmoke",
 "CoopWondrousMetamorphNetworkSmoke", "CoopWondrousReturnNetworkSmoke",
 "CoopWondrousWeaponNetworkSmoke",
)
DESKTOP=(
 "CoopGraphicalUnblessedSmoke", "CoopGraphicalWondrousDisguiseSmoke",
 "CoopGraphicalWondrousReturnSmoke", "CoopGraphicalWondrousWeaponFizzleSmoke",
)
TARGETS={PREFIX+"actors/"+n+".java": "com.shatteredpixel.shatteredpixeldungeon.actors" for n in ACTORS}
TARGETS.update({PREFIX+"services/coop/"+n+".java":"com.shatteredpixel.shatteredpixeldungeon.services.coop" for n in NETWORK})
TARGETS.update({"desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/"+n+".java":
                "com.shatteredpixel.shatteredpixeldungeon.desktop" for n in DESKTOP})
SECRET_MARKERS=(
    re.compile(r"github_pat_[A-Za-z0-9_]{30,}|gh[pousr]_[A-Za-z0-9]{30,}"),
    re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----"),
    re.compile(r"(?m)^\s*ADMIN_ACCOUNTS\s*="),
    re.compile(r'(?i)\b(?:password|passwd|rootpassword|privatekey|secret|token[01]?)\s*=\s*"[^"\n]{12,}"'),
)
IPV4=re.compile(r"(?<![\w.])(?:[0-9]{1,3}\.){3}[0-9]{1,3}(?![\w.])")

def classify(path, raw):
    package=TARGETS[path]
    if len(raw)>2*1024*1024 or b"\0" in raw:return ["non-test-size-or-binary"]
    try:text=raw.decode("utf-8")
    except UnicodeDecodeError:return ["non-utf8"]
    reasons=[]
    if not re.search(r"(?m)^\s*package\s+"+re.escape(package)+r"\s*;",text):
        reasons.append("wrong-java-package")
    name=PurePosixPath(path).stem
    if not re.search(r"\bclass\s+"+re.escape(name)+r"\b",text):
        reasons.append("wrong-java-class")
    if not re.search(r"\bstatic\s+void\s+main\s*\(|@Test\b",text):
        reasons.append("missing-test-entry")
    if any(p.search(text) for p in SECRET_MARKERS):reasons.append("credential-like-marker")
    for match in IPV4.finditer(text):
        try:addr=ipaddress.IPv4Address(match.group())
        except ValueError:continue
        if not addr.is_loopback and not addr.is_unspecified:
            reasons.append("non-loopback-address-literal")
            break
    return reasons

def git(*args):
    return subprocess.check_output(["git",*args])

def audit():
    # rev-list --objects prints the object once; paths here match the exact
    # historical names flagged by the existing guard. Root never sees content.
    objects={p:set() for p in TARGETS}
    for line in git("rev-list","--objects","--all").decode("utf8","surrogateescape").splitlines():
        oid,space,path=line.partition(" ")
        if space and path in objects:objects[path].add(oid)
    failed=False;total=0
    for path,oids in sorted(objects.items()):
        if not oids:
            failed=True;print("MISSING",path);continue
        for oid in sorted(oids):
            total+=1
            if git("cat-file","-t",oid).strip()!=b"blob":
                reasons=["not-blob"]
            elif int(git("cat-file","-s",oid))>2*1024*1024:
                reasons=["oversize"]
            else:reasons=classify(path,git("cat-file","blob",oid))
            if reasons:failed=True
            print("REVIEW" if reasons else "CLASSIFIED_TEST",path,oid,",".join(reasons) or "structural-checks-only")
    print("Historical fixture blobs inspected:",total,"of",len(TARGETS),"paths; diagnostic only, no release exemption.")
    return 1 if failed else 0

def selftest():
    path=next(iter(TARGETS));class_name=PurePosixPath(path).stem
    good=("package "+TARGETS[path]+";\npublic class "+class_name+" { public static void main(String[] argv){} }\n").encode()
    assert classify(path,good)==[]
    assert "wrong-java-package" in classify(path,good.replace(b"package ",b"// package "))
    assert "non-loopback-address-literal" in classify(path,good+b'// 192.0.2.10')
    assert "credential-like-marker" in classify(path,good+b'\nString token = "synthetic-test-example";')
    assert "non-test-size-or-binary" in classify(path,good+b"\0")
    assert classify(path,good+b'// 127.0.0.1')==[]
    print("PASS six synthetic historical-audit classifier checks")
    # Exercise the exact object rule without writing synthetic objects to Git.
    import sys
    sys.dont_write_bytecode=True
    import privacy_guard as guard
    assert len(guard.HISTORICAL_FIXTURE_BLOBS)==33
    assert all(guard.forbidden_path(p) for p in TARGETS)
    path,oid=next(iter(guard.HISTORICAL_FIXTURE_BLOBS))
    fixture=("package "+TARGETS[path]+";\npublic class "+PurePosixPath(path).stem+
             " { public static void main(String[] argv){} }\n").encode()
    original=guard.git
    payload=[fixture]
    def synthetic_git(*args):
        assert args[-1]==oid
        return {"-t":b"blob\n","-s":str(len(payload[0])).encode(),"blob":payload[0]}[args[1]]
    guard.git=synthetic_git
    try:
        assert guard.reviewed_history_fixture(path,oid)
        assert not guard.reviewed_history_fixture(path,"0"*40)
        other=next(p for p in TARGETS if p!=path)
        assert not guard.reviewed_history_fixture(other,oid)
        payload[0]=fixture+b'// non-loopback endpoint 192.0.2.10'
        assert not guard.reviewed_history_fixture(path,oid)
        payload[0]=fixture+b'\nString token = "synthetic-test-example";'
        assert not guard.reviewed_history_fixture(path,oid)
    finally:guard.git=original
    print("PASS exact historical hash-only guard checks; current paths remain blocked")


if __name__=="__main__":
    import argparse
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("--selftest",action="store_true")
    args=p.parse_args()
    if args.selftest:selftest()
    else:raise SystemExit(audit())
