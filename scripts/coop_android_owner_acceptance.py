#!/usr/bin/env python3
"""Owner-local actual Android acceptance, using a persistent private owner key.
Build exact clean-source unsigned/test APKs; sign and test two distinct API33
disposable emulators against the exact successful Actions authority ZIP.
Never upload a key, deploy a server, or promote an existing diagnostic receipt.
"""
from __future__ import annotations
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile

sys.dont_write_bytecode = True
from coop_build_verify import ROOT, digest, native_protocol_version, verify_archive
from coop_make_handoff import require_checkout
from coop_release_signing import ALIAS, PASS_ENV, key_env, key_fingerprint, sdk_tools, sign, checked
from coop_pack_accepted_release import read_receipt, validate_actions, validate_android, verify_apks, sha_bytes
from coop_installable_candidate import exact_property

SHA = re.compile(r"[0-9a-f]{40}")
HASH = re.compile(r"[0-9a-f]{64}")
APP = "com.Transform.Transformpixeldungeon.coop"
PHASE = "arguments"


def phase(name):
    global PHASE
    PHASE = name
    print("Owner-local Android acceptance:", name, flush=True)


def require(condition):
    if not condition:
        raise ValueError("Owner acceptance prerequisite failed")


def real_file(path):
    require(path.is_file() and not path.is_symlink() and path.absolute().resolve() == path.absolute())
    return path.absolute()


def ci_report(path, expected_digest, expected_run, commit, tree, server):
    # Independently obtain raw candidate report bytes and SHA from the actual
    # successful Actions artifact, never use a manually rewritten report.
    require(HASH.fullmatch(expected_digest) and digest(real_file(path)) == expected_digest)
    raw, report = read_receipt(path)
    require(sha_bytes(raw) == expected_digest)
    require(validate_actions(report, commit, tree, digest(server), server.stat().st_size) == expected_run)
    verify_archive(server, True)
    return report


def signed_test(unsigned_test, output, sdk, key_dir, signer):
    key, env = key_env(key_dir)
    _, apksigner = sdk_tools(sdk)
    checked([apksigner, "sign", "--ks", key, "--ks-type", "PKCS12", "--ks-key-alias", ALIAS,
             "--ks-pass", "env:"+PASS_ENV, "--key-pass", "env:"+PASS_ENV,
             "--out", output, unsigned_test], env)
    report = checked([apksigner, "verify", "--verbose", "--print-certs", output], capture=True).decode()
    require(re.findall(r"Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-f]{64})", report) == [signer])


def owner_measurement(raw, commit, tree, protocol, signer, run_id, actions_sha, hashes, min_sdk):
    # Only use a NEW measurement returned by our real subprocess in private
    # temporary storage, never accept a measurement path from CLI input.
    require(raw.get("schema") == 2 and raw.get("status") == "passed-two-android-emulator-native-tls-wait"
            and raw.get("commit") == commit and raw.get("protocol") == protocol
            and raw.get("variant") == "coop-release" and raw.get("appPackage") == APP
            and raw.get("nonDebuggable") is True and raw.get("ownerSignerSha256") == signer
            and "disposableSignerSha256" not in raw
            and raw.get("mailboxTransport") == "test-provider-shell-stdin"
            and all(raw.get(k) == hashes[k] for k in ("apkSha256","testApkSha256","serverSha256"))
            and raw.get("androidApi") == 33 and raw.get("androidDeviceKind") == "emulator"
            and raw.get("realAndroidEmulators") == 2 and raw.get("independentAndroidInstances") == 2
            and raw.get("devicesDistinct") is True and raw.get("twoPhysicalAndroidDeviceAcceptance") is False
            and raw.get("releaseReady") is False and raw.get("deploymentAllowed") is False
            and raw.get("onboardingViaRealMenu") is True and raw.get("tlsPinned") is True
            and raw.get("bothNativeWaitCommitted") is True and raw.get("pairedReleaseAcknowledged") is True)
    receipt = dict(schema=3, commit=commit, tree=tree, protocol=protocol,
                   status="accepted-owner-signed-two-android-local", ciRunId=run_id,
                   actionsReceiptSha256=actions_sha, variant="coop-release", appPackage=APP,
                   nonDebuggable=True, signerCertificateSha256=signer, **hashes,
                   mailboxTransport="test-provider-shell-stdin", androidApi=33,
                   androidDeviceKind="emulator", independentAndroidInstances=2, devicesDistinct=True,
                   twoPhysicalAndroidDeviceAcceptance=False, releaseReady=True, deploymentAllowed=False,
                   onboardingViaRealMenu=True, tlsPinned=True, bothNativeWaitCommitted=True, pairedReleaseAcknowledged=True,
                   readySeats=raw["readySeats"], seats=raw["seats"])
    validate_android(receipt, commit, tree, protocol, min_sdk, signer, run_id, actions_sha, hashes)
    return receipt


def copy_private(source, target):
    fd = os.open(target, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
    with os.fdopen(fd, "wb") as out, source.open("rb") as src:
        shutil.copyfileobj(src, out)
        out.flush()
        os.fsync(out.fileno())
    require(digest(source) == digest(target))

def package_destination(path, private_output, owner_key_dir):
    """Optional public package is a new ZIP, never part of private inputs."""
    if path is None:
        return None
    target = path.absolute()
    private_key = owner_key_dir.absolute().resolve()
    require(target.suffix.lower() == ".zip" and not target.exists() and not target.is_symlink()
            and target.parent.is_dir() and target.parent.resolve() == target.parent
            and target != ROOT and ROOT not in target.parents
            and target != private_output and private_output not in target.parents
            and target != private_key and private_key not in target.parents)
    return target


def accepted_package_command(commit, output, package_output, sdk, server, signer):
    # This is the original strict packer, not a second packaging implementation.
    # Do not pass a key, password, alternate receipt or shell expression.
    return [sys.executable, str(ROOT/"scripts/coop_pack_accepted_release.py"),
            "--commit", commit, "--unsigned-apk", str(output/"unsigned-coop.apk"),
            "--apk", str(output/"owner-coop.apk"), "--test-apk", str(output/"owner-android-test.apk"),
            "--server", str(server), "--actions-receipt", str(output/"ci-build-report.json"),
            "--android-receipt", str(output/"acceptance.json"),
            "--owner-certificate-sha256", signer, "--sdk", str(sdk), "--output", str(package_output)]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--commit", required=True)
    parser.add_argument("--owner-key-dir", type=Path, required=True)
    parser.add_argument("--owner-certificate-sha256", required=True)
    parser.add_argument("--ci-report", type=Path, required=True)
    parser.add_argument("--ci-report-sha256", required=True)
    parser.add_argument("--ci-run-id", required=True)
    parser.add_argument("--ci-server", type=Path, required=True)
    parser.add_argument("--sdk", type=Path, required=True)
    parser.add_argument("--devices", nargs=2, required=True)
    parser.add_argument("--output", type=Path, required=True,
                        help="New private directory outside the checkout; kept only after actual Android acceptance")
    parser.add_argument("--package-output", type=Path,
                        help="Optional new outside-checkout release ZIP; invoke strict packer only after actual acceptance")
    a = parser.parse_args()
    require(SHA.fullmatch(a.commit) and HASH.fullmatch(a.owner_certificate_sha256))
    require(len(set(a.devices)) == 2 and all(re.fullmatch(r"emulator-\d+", x) for x in a.devices))
    phase("verify-clean-source")
    tree = require_checkout(a.commit)
    protocol = native_protocol_version()
    build = (ROOT/"build.gradle").read_text(encoding="utf-8")
    version = int(exact_property(build, "appVersionCode"))
    min_sdk = int(exact_property(build, "appAndroidMinSDK"))
    output = a.output.absolute()
    require(output.parent.is_dir() and output.parent.resolve() == output.parent
            and ROOT != output and ROOT not in output.parents and not output.exists() and not output.is_symlink())
    if a.package_output is not None:
        phase("verify-package-destination")
    package_output = package_destination(a.package_output, output, a.owner_key_dir)
    sdk = a.sdk.resolve(strict=True)
    sdk_tools(sdk)
    require(sys.platform.startswith("linux") and (sdk/"platform-tools"/"adb").is_file()
            and os.access(sdk/"platform-tools"/"adb", os.X_OK))
    phase("verify-ci-report-and-owner-identity")
    server = real_file(a.ci_server)
    ci_report(a.ci_report, a.ci_report_sha256, a.ci_run_id, a.commit, tree, server)
    require(key_fingerprint(a.owner_key_dir) == a.owner_certificate_sha256)
    # Owner signing material is neither passed to Gradle nor to Android.
    env = {k:v for k,v in os.environ.items()
           if k not in (PASS_ENV,"GRADLE_OPTS","JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS")
           and not k.startswith(("TPD_NATIVE_","ORG_GRADLE_PROJECT_"))}
    env.update(ANDROID_HOME=str(sdk), ANDROID_SDK_ROOT=str(sdk),
               PATH=str(sdk/"platform-tools")+os.pathsep+os.environ.get("PATH",os.defpath))
    app_dir = ROOT/"android/build/outputs/apk/coopRelease"
    test_dir = ROOT/"android/build/outputs/apk/androidTest/coopRelease"
    require(not (ROOT/"android/build").exists() and not (ROOT/"android/libs").exists()
            and not (ROOT/"core/build").exists() and not (ROOT/".gradle").exists())
    with tempfile.TemporaryDirectory(prefix="tpd-owner-android-private-") as tmp:
        private = Path(tmp)
        env["GRADLE_USER_HOME"] = str(private/"gradle-home")
        phase("build-pinned-unsigned-and-test-apks")
        with (private/"gradle.log").open("xb") as log:
            subprocess.run(["bash", "./gradlew", ":core:verifyMessageEncoding", ":android:assembleCoopRelease",
                            ":android:assembleCoopReleaseAndroidTest", "-PcoopReleaseInstrumentation=true",
                            "--no-build-cache", "--rerun-tasks", "--no-daemon", "--console=plain",
                            "--no-problems-report"],cwd=ROOT,env=env,stdout=log,stderr=subprocess.STDOUT,check=True)
        apps, tests = list(app_dir.glob("*-unsigned.apk")), list(test_dir.glob("*.apk"))
        require(len(apps) == len(tests) == 1 and require_checkout(a.commit) == tree)
        unsigned, unsigned_test = real_file(apps[0]), real_file(tests[0])
        app, test = private/"owner-coop.apk", private/"owner-android-test.apk"
        phase("sign-both-apks-with-persistent-owner-key")
        fp, _ = sign(a.owner_key_dir, sdk, unsigned, app, digest(unsigned), version)
        require(fp == a.owner_certificate_sha256)
        signed_test(unsigned_test, test, sdk, a.owner_key_dir, fp)
        verify_apks(unsigned, app, test, sdk, fp, build)
        hashes = {"unsignedApkSha256": digest(unsigned), "apkSha256": digest(app),
                  "testApkSha256": digest(test), "serverSha256": digest(server)}
        measurement = private/"new-raw-android-probe.json"
        phase("actually-run-two-nondebuggable-android-instances")
        subprocess.run([sys.executable, str(ROOT/"scripts/coop_android_dual_smoke.py"),
                        "--commit", a.commit, "--apk", str(app), "--test-apk", str(test),
                        "--server", str(server), "--sdk", str(sdk), "--devices", *a.devices,
                        "--receipt", str(measurement), "--variant", "coop-release",
                        "--owner-signer-sha256", fp], cwd=ROOT, env=env, check=True)
        phase("verify-new-measurements-and-bind-exact-artifacts")
        _, raw = read_receipt(measurement)
        require(require_checkout(a.commit) == tree and key_fingerprint(a.owner_key_dir) == fp)
        ci_report(a.ci_report, a.ci_report_sha256, a.ci_run_id, a.commit, tree, server)
        require(hashes == {"unsignedApkSha256": digest(unsigned), "apkSha256": digest(app),
                           "testApkSha256": digest(test), "serverSha256": digest(server)})
        receipt = owner_measurement(raw, a.commit, tree, protocol, fp, a.ci_run_id,
                                    a.ci_report_sha256, hashes, min_sdk)
        # Only after actual passing tests persist the exact bytes in an owner
        # private directory. Test APK and source unsigned APK are verification
        # inputs, not end-user deliverables. No key material is copied.
        phase("publish-private-verified-inputs")
        output.mkdir(mode=0o700)
        try:
            for src, name in ((unsigned,"unsigned-coop.apk"),(app,"owner-coop.apk"),
                              (test,"owner-android-test.apk"),(a.ci_report,"ci-build-report.json")):
                copy_private(src, output/name)
            require({k:digest(output/n) for k,n in (("unsignedApkSha256","unsigned-coop.apk"),
                     ("apkSha256","owner-coop.apk"),("testApkSha256","owner-android-test.apk"))}
                    == {k:v for k,v in hashes.items() if k != "serverSha256"})
            require(digest(output/"ci-build-report.json") == a.ci_report_sha256)
            fd = os.open(output/"acceptance.json", os.O_CREAT|os.O_EXCL|os.O_WRONLY, 0o600)
            with os.fdopen(fd, "w", encoding="utf-8") as f:
                json.dump(receipt, f, indent=2, allow_nan=False); f.write("\n"); f.flush(); os.fsync(f.fileno())
        except BaseException:
            for name in ("unsigned-coop.apk","owner-coop.apk","owner-android-test.apk","ci-build-report.json","acceptance.json"):
                (output/name).unlink(missing_ok=True)
            output.rmdir()
            raise
    print("PASS exact persistent-owner-signed APK on two real API33 emulators. Physical phones not tested; no deployment.", flush=True)
    if package_output is not None:
        phase("package-exact-accepted-release")
        # Bind the original actual measured receipt and persisted bytes again;
        # the strict packer independently checks all source/artifact/receipt
        # requirements and privacy before publishing the requested ZIP.
        require(package_destination(package_output, output, a.owner_key_dir) == package_output)
        _, published_receipt = read_receipt(output/"acceptance.json")
        require(published_receipt == receipt and digest(server) == hashes["serverSha256"]
                and digest(output/"ci-build-report.json") == a.ci_report_sha256
                and digest(output/"unsigned-coop.apk") == hashes["unsignedApkSha256"]
                and digest(output/"owner-coop.apk") == hashes["apkSha256"]
                and digest(output/"owner-android-test.apk") == hashes["testApkSha256"])
        package_env = dict(env)
        package_env.pop("GRADLE_USER_HOME", None)
        subprocess.run(accepted_package_command(a.commit, output, package_output, sdk, server, fp),
                       cwd=ROOT, env=package_env, check=True)


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, RuntimeError, subprocess.SubprocessError, zipfile.BadZipFile, KeyError, TypeError) as e:
        if PHASE == "package-exact-accepted-release":
            print("Local packaging did not pass; verified private Android inputs remain for manual retry:",
                  type(e).__name__, flush=True)
        else:
            print("Owner-local Android acceptance did not pass:", PHASE, type(e).__name__, flush=True)
        raise SystemExit(1)
