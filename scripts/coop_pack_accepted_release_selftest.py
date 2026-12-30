#!/usr/bin/env python3
"""Synthetic unit checks only; no APK signing, Android run or release publication."""
import copy
import io
from pathlib import Path
import tempfile
import zipfile

import coop_pack_accepted_release as packer
from coop_start_release_server import accepted_manifest

COMMIT, TREE, OWNER = "1" * 40, "2" * 40, "3" * 64
PROTOCOL, RUN = 86, "1234567"
HASHES = {key: char * 64 for key, char in (
    ("unsignedApkSha256", "4"), ("apkSha256", "5"), ("testApkSha256", "6"), ("serverSha256", "7"))}
SERVER_SIZE = 123
CHECKS = 0


def passed(condition=True):
    global CHECKS
    if not condition:
        raise AssertionError("Expected fixture property")
    CHECKS += 1


def refused(label, function, *args, **kwargs):
    global CHECKS
    try:
        function(*args, **kwargs)
    except (ValueError, RuntimeError, TypeError, KeyError, OSError, zipfile.BadZipFile):
        CHECKS += 1
        return
    raise AssertionError("Unexpected acceptance: " + label)


def actions_fixture():
    return {"schema": 2, "commit": COMMIT, "tree": TREE, "status": packer.CI_STATUS,
            "ciRunId": RUN, "project": packer.PROJECT, "releaseReady": False,
            "deploymentAllowed": False, "checks": {key: "success" for key in packer.CI_CHECKS},
            "artifacts": [
                {"type": kind, "filename": kind + ext, "bytes": SERVER_SIZE,
                 "sha256": HASHES["serverSha256"] if kind == "native-server" else "8" * 64}
                for kind, ext in packer.ARTIFACTS.items()]}


def android_fixture(actions_sha):
    ready = [{"state": "ready", "slot": slot, "protocol": PROTOCOL, "stream": "synthetic-unit-test",
              "revision": 10, "generation": 1, "epoch": 1, "sequence": -1, "pending": -1,
              "depth": 1, "branch": 0, "dueSlot": 0, "actor": slot+1, "peer": 2-slot,
              "nextTime": 1.0} for slot in range(2)]
    committed = [{**old, "state": "wait-committed", "sequence": 0,
                  "revision": 11+slot, "dueSlot": 1-slot, "nextTime": 2.0,
                  "beforeSequence": -1, "beforeRevision": 10+slot, "beforeNextTime": 1.0,
                  "commitStream": old["stream"], "commitGeneration": 1, "commitEpoch": 1,
                  "commitRevision": 11+slot, "commitSequence": 0, "commitActor": old["actor"],
                  "commitKind": "WAIT", "commitNextTime": 2.0, "exactAuthorityWaitReceipt": True}
                 for slot, old in enumerate(ready)]
    return {"schema": 3, "commit": COMMIT, "tree": TREE, "protocol": PROTOCOL,
            "status": packer.OWNER_STATUS, "ciRunId": RUN, "actionsReceiptSha256": actions_sha,
            "variant": "coop-release", "appPackage": packer.RELEASE_PACKAGE, "nonDebuggable": True,
            "signerCertificateSha256": OWNER, **HASHES, "mailboxTransport": "test-provider-shell-stdin",
            "androidApi": 33, "androidDeviceKind": "emulator", "independentAndroidInstances": 2,
            "devicesDistinct": True, "twoPhysicalAndroidDeviceAcceptance": False,
            "releaseReady": True, "deploymentAllowed": False, "onboardingViaRealMenu": True,
            "tlsPinned": True, "bothNativeWaitCommitted": True, "pairedReleaseAcknowledged": True, "readySeats": ready, "seats": committed}


def test_receipts():
    candidate = actions_fixture()
    candidate_args = (COMMIT, TREE, HASHES["serverSha256"], SERVER_SIZE)
    passed(packer.validate_actions(candidate, *candidate_args) == RUN)
    passed(packer.validate_actions(packer.safe_report(candidate, COMMIT, TREE), *candidate_args) == RUN)
    for field, value in (
        ("schema", 1), ("commit", "0" * 40), ("tree", "0" * 40), ("status", "manual-only"),
        ("releaseReady", True), ("deploymentAllowed", True), ("ciRunId", 123),
        ("checks", {}), ("artifacts", []), ("extra", "unknown field")):
        refused("actions/" + field, packer.validate_actions, {**candidate, field: value}, *candidate_args)
    changed = copy.deepcopy(candidate)
    changed["checks"][next(iter(changed["checks"]))] = "failure"
    refused("failed CI check", packer.validate_actions, changed, *candidate_args)
    refused("wrong server digest", packer.validate_actions, candidate, COMMIT, TREE, "0"*64, SERVER_SIZE)
    refused("wrong server size", packer.validate_actions, candidate, COMMIT, TREE, HASHES["serverSha256"], SERVER_SIZE+1)
    changed = copy.deepcopy(candidate)
    changed["artifacts"][0]["filename"] = "../private.apk"
    refused("unsafe artifact name", packer.validate_actions, changed, *candidate_args)
    actions_sha = packer.sha_bytes(packer.json_bytes(candidate))
    android = android_fixture(actions_sha)
    android_args = (COMMIT, TREE, PROTOCOL, 14, OWNER, RUN, actions_sha, HASHES)
    packer.validate_android(android, *android_args)
    passed()
    physical = {**android, "androidDeviceKind": "physical", "twoPhysicalAndroidDeviceAcceptance": True}
    packer.validate_android(physical, *android_args)
    passed()
    for field, value in (
        ("schema", 2), ("status", "passed-two-android-emulator-native-tls-wait"),
        ("commit", "0"*40), ("tree", "0"*40), ("protocol", PROTOCOL-1), ("ciRunId", "1"),
        ("actionsReceiptSha256", "0"*64), ("variant", "debug"), ("appPackage", packer.RELEASE_PACKAGE+".indev"),
        ("nonDebuggable", False), ("signerCertificateSha256", "0"*64),
        ("unsignedApkSha256", "0"*64), ("apkSha256", "0"*64), ("testApkSha256", "0"*64),
        ("serverSha256", "0"*64), ("mailboxTransport", "debug-run-as-stdin"), ("androidApi", 32),
        ("independentAndroidInstances", 1), ("devicesDistinct", False),
        ("androidDeviceKind", "unknown"), ("twoPhysicalAndroidDeviceAcceptance", True),
        ("releaseReady", False), ("deploymentAllowed", True), ("onboardingViaRealMenu", False),
        ("tlsPinned", False), ("bothNativeWaitCommitted", False), ("pairedReleaseAcknowledged", False), ("readySeats", []), ("seats", []),
        ("disposableSignerSha256", OWNER)):
        refused("android/" + field, packer.validate_android, {**android, field: value}, *android_args)
    for seat_group, seat, field, value in (
        ("readySeats", 0, "stream", "different-room"), ("readySeats", 0, "dueSlot", 1),
        ("readySeats", 0, "actor", 2), ("readySeats", 1, "slot", 0),
        ("seats", 0, "commitKind", "MOVE"), ("seats", 0, "exactAuthorityWaitReceipt", False),
        ("seats", 0, "beforeSequence", 2), ("seats", 0, "commitNextTime", 1.0),
        ("seats", 1, "epoch", 2), ("seats", 1, "pending", 3),
        ("seats", 1, "commitRevision", 11), ("seats", 0, "nextTime", float("inf"))):
        changed = copy.deepcopy(android)
        changed[seat_group][seat][field] = value
        refused("seat/" + field, packer.validate_android, changed, *android_args)
    return android, actions_sha


def test_files(directory):
    invalid = directory / "invalid.json"
    for raw in (b'{"x":1,"x":2}', b'{"x": NaN}', b'{"x": Infinity}', b'[]', b'\xff'):
        invalid.write_bytes(raw)
        refused("invalid JSON", packer.read_receipt, invalid)
    symlink = directory / "aliased.json"
    symlink.symlink_to(invalid)
    refused("receipt symlink", packer.read_receipt, symlink)
    # Tiny in-memory ZIP content, not runnable APKs.
    def tiny(name, pairs):
        p = directory / name
        with zipfile.ZipFile(p, "w") as z:
            for key, value in pairs:
                z.writestr(key, value)
        return p
    files = [("classes.dex", b"unit fixture"), ("META-INF/some-library.properties", b"unchanged")]
    unsigned = tiny("unit-original.apk", files)
    signed = tiny("unit-signed-fixture.apk", files+[("META-INF/CERT.RSA", b"not a real signature")])
    changed = tiny("unit-changed.apk", [(files[0][0], b"changed"), files[1]])
    changed_meta = tiny("unit-changed-meta.apk", [files[0], (files[1][0], b"changed")])
    passed(packer.apk_payload(unsigned, unsigned=True) == packer.apk_payload(signed, unsigned=False))
    passed(packer.apk_payload(unsigned, unsigned=True) != packer.apk_payload(changed, unsigned=False))
    passed(packer.apk_payload(unsigned, unsigned=True) != packer.apk_payload(changed_meta, unsigned=False))
    refused("already signed input", packer.apk_payload, signed, unsigned=True)
    alias = tiny("unit-alias.apk", [*files, ("CLASSES.DEX", b"alias")])
    refused("aliased archive", packer.apk_payload, alias, unsigned=True)
    unsafe = tiny("unit-unsafe.apk", [*files, ("../private.txt", b"fixture")])
    refused("traversal archive", packer.apk_payload, unsafe, unsigned=True)


def test_manifest(directory, android, actions_sha):
    # Synthetic release-manifest structure only, no actual server/APK or
    # receipt. Check actual launcher's compatibility, integrity and rejection.
    apk = f"TPD-coop-RELEASE-{COMMIT[:12]}.apk"
    server = f"TPD-coop-native-{COMMIT[:12]}.zip"
    payload = {name: b"UNIT TEST / NOT A REAL ARTIFACT" for name in (*packer.LAUNCHERS, apk, server)}
    manifest = packer.manifest_for(COMMIT, TREE, PROTOCOL, payload, {"package": packer.RELEASE_PACKAGE},
                                   android, actions_sha, "9"*64)
    passed(manifest["nativeServer"] == {"path": server})
    passed(manifest["status"] == packer.RELEASE_STATUS and not manifest["deploymentAllowed"])
    passed(manifest["acceptance"]["twoPhysicalAndroidDeviceAcceptance"] is False)
    raw = packer.json_bytes(manifest)
    sums = packer.sums_for(manifest, raw)
    passed(packer.sha_bytes(raw).encode() in sums)
    passed(b"--choose-heroes" in packer.START_CMD and b"--choose-heroes" in packer.START_SH)
    passed("未承诺两台物理手机实测" in packer.readme(COMMIT, android).decode())
    # No persistent publication: all synthetic files vanish with temp dir.
    fixture = directory / "UNIT_TEST_ONLY"
    fixture.mkdir()
    for name, data in payload.items():
        (fixture / name).write_bytes(data)
    (fixture / packer.MANIFEST).write_bytes(raw)
    checked, actual_server = accepted_manifest(fixture)
    passed(checked == manifest and actual_server.name == server)
    (fixture / server).write_bytes(b"changed")
    refused("tampered server", accepted_manifest, fixture)
    (fixture / server).write_bytes(payload[server])
    (fixture / packer.MANIFEST).write_bytes(packer.json_bytes({**manifest, "status": "diagnostic"}))
    refused("diagnostic launcher manifest", accepted_manifest, fixture)
    fixture_zip = directory / "UNIT_TEST_ONLY.zip"
    def write_zip(skip=False, changed=False, extra=False):
        with zipfile.ZipFile(fixture_zip, "w") as z:
            for name, data in payload.items():
                if not (skip and name == server):
                    z.writestr(name, b"changed" if changed and name == server else data)
            z.writestr(packer.MANIFEST, raw)
            z.writestr(packer.SUMS, sums)
            if extra:
                z.writestr("unexpected-secret-fixture.txt", b"unit")
    write_zip()
    packer.verify_package(fixture_zip, manifest, raw, sums)
    passed()
    for option in ("skip", "changed", "extra"):
        write_zip(**{option: True})
        refused("zip " + option, packer.verify_package, fixture_zip, manifest, raw, sums)
    refused("exclusive output", packer.publish_archive, fixture_zip, fixture_zip)


def main():
    android, actions_sha = test_receipts()
    with tempfile.TemporaryDirectory(prefix="tpd-packer-unit-only-") as t:
        root = Path(t)
        test_files(root)
        test_manifest(root, android, actions_sha)
    print(f"PASS {CHECKS} synthetic packer checks; no actual release or acceptance receipt created")


if __name__ == "__main__":
    main()
