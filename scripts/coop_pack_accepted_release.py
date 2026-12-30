#!/usr/bin/env python3
"""Package an already accepted owner-signed local co-op release.

Never creates or promotes an acceptance receipt, signs, deploys, or writes
inside a checkout. Independently verify the public Actions run and pin the
stable owner signing certificate. Receipts are evidence, not signed attestations.
"""
from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile

from coop_android_dual_smoke import RELEASE_PACKAGE, RUNNER, paired, validate
from coop_build_verify import ROOT, digest, native_protocol_version, verify_archive
from coop_installable_candidate import exact_property
from coop_make_handoff import ARTIFACTS, CI_CHECKS, HASH, SHA, git, require_checkout, safe_report, source_snapshot
from coop_portable_handoff import PROVENANCE_NAME, regular_zip
from coop_release_signing import sdk_tools
from coop_start_release_server import RELEASE_STATUS

PROJECT = "JIUBlE/Transformation-Pixel-Dungeon-Coop"
OWNER_STATUS = "accepted-owner-signed-two-android-local"
CI_STATUS = "ci-candidate-passed-awaiting-manual-acceptance"
CI_KEYS = {"schema", "commit", "tree", "status", "ciRunId", "project", "checks",
           "releaseReady", "deploymentAllowed", "artifacts"}
ANDROID_KEYS = {"schema", "commit", "tree", "protocol", "status", "ciRunId",
                "actionsReceiptSha256", "variant", "appPackage", "nonDebuggable",
                "signerCertificateSha256", "unsignedApkSha256", "apkSha256",
                "testApkSha256", "serverSha256", "mailboxTransport", "androidApi",
                "androidDeviceKind", "independentAndroidInstances", "devicesDistinct",
                "twoPhysicalAndroidDeviceAcceptance", "releaseReady", "deploymentAllowed",
                "onboardingViaRealMenu", "tlsPinned", "bothNativeWaitCommitted", "pairedReleaseAcknowledged",
                "readySeats", "seats"}
REQUIRED_ABIS = {"arm64-v8a", "armeabi-v7a", "x86_64", "x86"}
MAX_RECEIPT = 2 * 1024 * 1024
LAUNCHERS = {"coop_connection_codes.py", "coop_start_local_server.py", "coop_start_release_server.py"}
ACTIONS_RECEIPT = "ACTIONS_ACCEPTANCE.json"
ANDROID_RECEIPT = "ANDROID_ACCEPTANCE.json"
MANIFEST = "MANIFEST.json"
SUMS = "SHA256SUMS.txt"


def sha_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def json_bytes(data: dict) -> bytes:
    return (json.dumps(data, ensure_ascii=False, indent=2, sort_keys=True, allow_nan=False) + "\n").encode("utf-8")


def hash_value(value) -> bool:
    return isinstance(value, str) and HASH.fullmatch(value) is not None


def expect_file(path: Path, suffix: str) -> Path:
    if path.is_symlink() or not path.is_file() or path.suffix.lower() != suffix or path.stat().st_size <= 0:
        raise ValueError("Missing, empty or unsafe input " + suffix)
    return path.resolve(strict=True)


def read_receipt(path: Path) -> tuple[bytes, dict]:
    path = expect_file(path, ".json")
    if path.stat().st_size > MAX_RECEIPT:
        raise ValueError("Receipt is too large")
    raw = path.read_bytes()
    if len(raw) > MAX_RECEIPT:
        raise ValueError("Receipt is too large")

    def no_duplicates(pairs):
        out = {}
        for key, value in pairs:
            if key in out:
                raise ValueError("Duplicate receipt key")
            out[key] = value
        return out

    def invalid_constant(_):
        raise ValueError("Non-finite receipt number")

    data = json.loads(raw.decode("utf-8"), object_pairs_hook=no_duplicates, parse_constant=invalid_constant)
    if not isinstance(data, dict):
        raise ValueError("Expected a receipt object")
    return raw, data


def validate_actions(report: dict, commit: str, tree: str, server_sha: str, server_size: int) -> str:
    # Raw Actions receipt or exact sanitized candidate ZIP report. No arbitrary
    # free-form machine/device data copied.
    keys = set(report)
    if keys == CI_KEYS | {"manualAcceptance"}:
        if report["manualAcceptance"] != safe_report(report, commit, tree)["manualAcceptance"]:
            raise ValueError("Unexpected handoff message")
    elif keys != CI_KEYS:
        raise ValueError("Invalid Actions receipt schema")
    checks = report["checks"]
    if (type(report["schema"]) is not int or report["schema"] != 2
            or report["status"] != CI_STATUS or report["commit"] != commit or report["tree"] != tree
            or report["project"] != PROJECT or report["releaseReady"] is not False
            or report["deploymentAllowed"] is not False
            or not isinstance(report["ciRunId"], str) or not re.fullmatch(r"[0-9]{1,20}", report["ciRunId"])
            or not isinstance(checks, dict) or set(checks) != CI_CHECKS
            or any(value != "success" for value in checks.values())):
        raise ValueError("Actions prerequisite missing, failed or wrong exact source")
    rows = report["artifacts"]
    if not isinstance(rows, list) or len(rows) != len(ARTIFACTS):
        raise ValueError("Missing Actions artifact evidence")
    kinds, names = set(), set()
    for row in rows:
        if not isinstance(row, dict) or set(row) != {"type", "filename", "bytes", "sha256"}:
            raise ValueError("Invalid Actions artifact row")
        kind, name = row["type"], row["filename"]
        if (not isinstance(kind, str) or kind not in ARTIFACTS or kind in kinds
                or not isinstance(name, str) or not re.fullmatch(r"[A-Za-z0-9_.-]{1,160}", name)
                or not name.endswith(ARTIFACTS[kind]) or name.casefold() in names
                or type(row["bytes"]) is not int or row["bytes"] <= 0 or not hash_value(row["sha256"])):
            raise ValueError("Unexpected, duplicate or invalid Actions artifact")
        kinds.add(kind)
        names.add(name.casefold())
        if kind == "native-server" and (row["sha256"] != server_sha or row["bytes"] != server_size):
            raise ValueError("Native server differs from successful Actions artifact")
    return report["ciRunId"]


def validate_android(report: dict, commit: str, tree: str, protocol: int, min_sdk: int,
                     owner: str, run_id: str, actions_sha: str, artifact_hashes: dict) -> None:
    if set(report) != ANDROID_KEYS:
        raise ValueError("Expected complete owner acceptance schema 3, never debug/disposable")
    if (type(report["schema"]) is not int or report["schema"] != 3 or report["status"] != OWNER_STATUS
            or report["commit"] != commit or report["tree"] != tree
            or type(report["protocol"]) is not int or report["protocol"] != protocol
            or report["ciRunId"] != run_id or report["actionsReceiptSha256"] != actions_sha
            or report["variant"] != "coop-release" or report["appPackage"] != RELEASE_PACKAGE
            or report["nonDebuggable"] is not True or not hash_value(owner)
            or report["signerCertificateSha256"] != owner
            or report["mailboxTransport"] != "test-provider-shell-stdin"
            or report["releaseReady"] is not True or report["deploymentAllowed"] is not False
            or report["onboardingViaRealMenu"] is not True or report["tlsPinned"] is not True
            or report["bothNativeWaitCommitted"] is not True or report["pairedReleaseAcknowledged"] is not True or report["devicesDistinct"] is not True
            or type(report["independentAndroidInstances"]) is not int or report["independentAndroidInstances"] != 2):
        raise ValueError("Exact owner-signed two-Android acceptance is incomplete")
    kind, api = report["androidDeviceKind"], report["androidApi"]
    if (kind not in ("emulator", "physical") or type(api) is not int or not min_sdk <= api <= 100
            or (kind == "emulator" and api != 33)
            or report["twoPhysicalAndroidDeviceAcceptance"] is not (kind == "physical")):
        raise ValueError("Android instance type/API and physical acceptance must be explicit and consistent")
    if set(artifact_hashes) != {"unsignedApkSha256", "apkSha256", "testApkSha256", "serverSha256"}:
        raise ValueError("Missing actual input artifacts")
    for field, value in artifact_hashes.items():
        if not hash_value(value) or report[field] != value:
            raise ValueError("Android receipt differs from actual " + field)
    # Same real probe validator, including exact authority WAIT commit records.
    ready, committed = report["readySeats"], report["seats"]
    for observations, state in ((ready, "ready"), (committed, "wait-committed")):
        if not isinstance(observations, list) or len(observations) != 2:
            raise ValueError("Missing two Android seat observations")
        for slot, data in enumerate(observations):
            if not isinstance(data, dict):
                raise ValueError("Invalid seat observation")
            validate(data, slot, protocol, state)
        paired(*observations)
    first = ready[0]["dueSlot"]
    if first not in (0, 1) or ready[1]["dueSlot"] != first:
        raise ValueError("Seats disagree on authority turn order")
    for old, new in zip(ready, committed):
        if (any(old[k] != new[k] for k in ("stream", "epoch", "generation", "actor", "peer"))
                or new["beforeSequence"] != old["sequence"]
                or new["beforeRevision"] < old["revision"] or new["beforeNextTime"] < old["nextTime"]):
            raise ValueError("Wait observation is not bound to initial real room")
    if committed[1-first]["commitRevision"] <= committed[first]["commitRevision"]:
        raise ValueError("Both real WAIT actions must commit in observed authority order")


def sdk_text(args: list) -> str:
    result = subprocess.run([str(a) for a in args], stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                            timeout=180, check=False)
    if result.returncode:
        raise ValueError("Android SDK artifact verification failed")
    return result.stdout.decode("utf-8", "strict")


def signer(apksigner: Path, apk: Path, owner: str) -> None:
    output = sdk_text([apksigner, "verify", "--verbose", "--print-certs", apk])
    found = re.findall(r"(?m)^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]{64})\s*$", output)
    if len(found) != 1 or found[0].lower() != owner:
        raise ValueError("APK has no unique verified stable owner certificate")


def signature_metadata(name: str) -> bool:
    return bool(re.fullmatch(r"META-INF/(?:MANIFEST\.MF|[^/]+\.(?:SF|RSA|DSA|EC)|SIG-[^/]+)", name,
                             flags=re.IGNORECASE))


def zip_stream_hash(archive: zipfile.ZipFile, member: zipfile.ZipInfo) -> str:
    h = hashlib.sha256()
    with archive.open(member) as reader:
        for chunk in iter(lambda: reader.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def apk_payload(apk: Path, *, unsigned: bool) -> dict:
    with zipfile.ZipFile(apk) as archive:
        members = regular_zip(archive)
        if unsigned and any(signature_metadata(name) for name in members):
            raise ValueError("Expected original unsigned build, not previously signed APK")
        return {name: (info.file_size, zip_stream_hash(archive, info)) for name, info in members.items()
                if not signature_metadata(name)}


def extract_metadata(badging: str, build: str, owner: str, native_names: set[str]) -> dict:
    def field(pattern: str) -> str:
        matches = re.findall(pattern, badging, flags=re.M)
        if len(matches) != 1:
            raise ValueError("Missing or ambiguous release metadata")
        return matches[0]

    package = field(r"^package: name='([^']+)'")
    code = field(r"^package: [^\n]*versionCode='([^']+)'")
    version = field(r"^package: [^\n]*versionName='([^']+)'")
    minimum = field(r"^sdkVersion:'(\d+)'$")
    target = field(r"^targetSdkVersion:'(\d+)'$")
    activity = field(r"^launchable-activity: name='([^']+)'")
    abis = set(re.findall(r"'([^']+)'", field(r"^native-code: (.+)$")))
    if (package != RELEASE_PACKAGE or package != exact_property(build, "appPackageName") + ".coop"
            or code != exact_property(build, "appVersionCode")
            or version != exact_property(build, "appVersionName") + "-COOP"
            or minimum != exact_property(build, "appAndroidMinSDK")
            or target != exact_property(build, "appAndroidTargetSDK")
            or not activity.endswith(".AndroidLauncher") or abis != REQUIRED_ABIS
            or any(line.startswith("application-debuggable") for line in badging.splitlines())
            or "uses-permission: name='android.permission.INTERNET'" not in badging.splitlines()):
        raise ValueError("Release package/version/SDK/activity/ABI/debug metadata does not match pinned source")
    for abi in abis:
        for library in ("libgdx.so", "libgdx-freetype.so"):
            if f"lib/{abi}/{library}" not in native_names:
                raise ValueError("Missing native Android runtime")
    return {"package": package, "versionCode": int(code), "versionName": version,
            "minSdk": int(minimum), "targetSdk": int(target), "launchActivity": activity,
            "abis": sorted(abis), "nonDebuggable": True, "signerCertificateSha256": owner}


def check_instrumentation(tree: str) -> None:
    lines = [line.expandtabs(8) for line in tree.splitlines()]
    if not any(re.fullmatch(r" *N: android=http://schemas\.android\.com/apk/res/android *", line) for line in lines):
        raise ValueError("Missing compiled instrumentation namespace")
    starts = [(i, len(m[1])) for i, line in enumerate(lines)
              if (m := re.fullmatch(r"( *)E: instrumentation(?: \(line=\d+\))? *", line))]
    if len(starts) != 1:
        raise ValueError("Expected one actual compiled instrumentation element")
    start, indent = starts[0]
    attrs = {}
    for line in lines[start+1:]:
        if not line.strip():
            continue
        if len(line)-len(line.lstrip(" ")) <= indent or line.lstrip(" ").startswith("E:"):
            break
        item = re.fullmatch(r' *A: android:(name|targetPackage)(?:\(0x[0-9a-fA-F]+\))?="([^"\r\n]+)"(?: \(Raw: "([^"\r\n]*)"\))? *', line)
        if item:
            name, value, raw = item.groups()
            if name in attrs or (raw is not None and raw != value):
                raise ValueError("Ambiguous instrumentation identity")
            attrs[name] = value
    if attrs != {"name": RUNNER, "targetPackage": RELEASE_PACKAGE}:
        raise ValueError("Instrumentation does not target exact co-op application")


def verify_apks(unsigned: Path, apk: Path, test: Path, sdk: Path, owner: str, build: str) -> dict:
    aapt, apksigner = sdk_tools(sdk)
    for file in (unsigned, apk, test):
        verify_archive(file, False)
        regular_zip(file)
    unsigned_signature = subprocess.run([str(apksigner), "verify", str(unsigned)], stdout=subprocess.DEVNULL,
                                        stderr=subprocess.DEVNULL, check=False, timeout=180)
    if unsigned_signature.returncode == 0:
        raise ValueError("Original source-built APK is not unsigned")
    signer(apksigner, apk, owner)
    signer(apksigner, test, owner)
    original = apk_payload(unsigned, unsigned=True)
    if original != apk_payload(apk, unsigned=False):
        raise ValueError("Signed APK payload differs from exact unsigned build")
    metadata = extract_metadata(sdk_text([aapt, "dump", "badging", apk]), build, owner, set(original))
    test_badging = sdk_text([aapt, "dump", "badging", test])
    if re.findall(r"(?m)^package: name='([^']+)'", test_badging) != [RELEASE_PACKAGE + ".test"]:
        raise ValueError("Wrong instrumentation package")
    check_instrumentation(sdk_text([aapt, "dump", "xmltree", test, "AndroidManifest.xml"]))
    return metadata


def tracked(commit: str, name: str) -> bytes:
    return git("show", commit + ":" + name)


def describe_bytes_or_file(payload: bytes | Path) -> tuple[int, str]:
    if isinstance(payload, bytes):
        return len(payload), sha_bytes(payload)
    return payload.stat().st_size, digest(payload)


def manifest_for(commit: str, tree: str, protocol: int, files: dict[str, bytes | Path], app: dict,
                 android: dict, actions_sha: str, android_sha: str) -> dict:
    apk_name = f"TPD-coop-RELEASE-{commit[:12]}.apk"
    native_name = f"TPD-coop-native-{commit[:12]}.zip"
    return {"schema": 1, "status": RELEASE_STATUS, "commit": commit, "tree": tree, "protocol": protocol,
            "releaseReady": True, "deploymentAllowed": False, "buildPerformed": True,
            "androidApk": {"path": apk_name, **app}, "nativeServer": {"path": native_name},
            "acceptance": {"androidDeviceKind": android["androidDeviceKind"], "androidApi": android["androidApi"],
                           "twoPhysicalAndroidDeviceAcceptance": android["twoPhysicalAndroidDeviceAcceptance"],
                           "independentAndroidInstances": 2, "ciRunId": android["ciRunId"],
                           "actionsReceiptSha256": actions_sha, "androidReceiptSha256": android_sha,
                           "unsignedApkSha256": android["unsignedApkSha256"],
                           "testApkSha256": android["testApkSha256"]},
            "files": [dict(path=name, bytes=size, sha256=sha)
                      for name, payload in sorted(files.items())
                      for size, sha in (describe_bytes_or_file(payload),)]}


def sums_for(manifest: dict, raw: bytes) -> bytes:
    rows = {row["path"]: row["sha256"] for row in manifest["files"]}
    rows[MANIFEST] = sha_bytes(raw)
    return "".join(f"{rows[name]}  {name}\n" for name in sorted(rows)).encode("ascii")


START_SH = b'''#!/usr/bin/env bash
set -e
cd -- "$(dirname -- "$0")"
exec python3 coop_start_release_server.py --choose-heroes "$@"
'''
START_CMD = b'''@echo off
cd /d "%~dp0"
where py >nul 2>nul
if errorlevel 1 (
  python coop_start_release_server.py --choose-heroes %*
) else (
  py -3 coop_start_release_server.py --choose-heroes %*
)
pause
'''.replace(b"\n", b"\r\n")


def readme(commit: str, android: dict) -> bytes:
    kind = ("两台独立 Android API 33 模拟器；未承诺两台物理手机实测"
            if android["androidDeviceKind"] == "emulator"
            else f'两台独立物理 Android 设备（API {android["androidApi"]}）')
    return (f"""蜕变地牢双人联机版 —— 本地已验收安装包
固定源码提交：{commit}
Android 实测范围：{kind}，真正的联机菜单、证书固定 TLS、双方原版等待动作由同版权威服务端提交。
固定提交的 Actions 检查与双端收据见 ACTIONS_ACCEPTANCE.json 和 ANDROID_ACCEPTANCE.json。不能据此保证所有机型和游戏场景均无错误。

1. 在电脑解压整个 ZIP。安装 Java 17（包含 keytool）及 Python 3.10 或以上，放入 PATH。
2. 两台手机安装同一个 TPD-coop-RELEASE-{commit[:12]}.apk。此 APK 独立使用 .coop 包名和持久的所有者签名。
   更新旧联机版前请先备份存档；签名不同不能直接更新，不要为解决安装冲突而盲目卸载。
3. Windows 双击 START_SERVER.cmd；macOS/Linux 在此目录运行 bash START_SERVER.sh。
   新房间提示房间模式和两个职业并生成随机种子；默认普通（共享视野、探索及物品鉴定信息），硬核为各自视野、探索及物品鉴定信息。
   创建后模式不可更改；再次启动保留模式和进度。非交互方式可用 --normal 或 --hardcore；新模式使用新的 --state 目录。
   电脑与两部手机在同一个可信私有局域网。
   仅在需要时通过 --lan-host 指定电脑的私有 IPv4；默认自动检测。
4. 启动器给出私有邀请文件位置。分别复制两席的联机码，在手机游戏内通过双人联机菜单加入。
   邀请和房间文件属于私密状态，不能公开。正常停服使用 Ctrl+C；再次运行保留房间、身份及 TLS 证书。
5. 若使用 USB 调试测试，运行 START_SERVER.cmd --usb 或 bash START_SERVER.sh --usb；
   另需使用 ADB 为每部设备建立与启动器实际端口相同的 adb reverse tcp:端口 tcp:端口，不能把回环地址当作公网地址。
6. 包内 SHA256SUMS.txt 可用 sha256sum -c 核对所有文件；Windows 可用 Get-FileHash -Algorithm SHA256。
   整包哈希由交付方另行提供。MANIFEST.json 是完整性清单，不是数字签名；
   需在独立可信来源核对 Actions 运行与所有者证书指纹，不能仅凭 JSON 声称已验证。

本包仅供本地私有联机，禁止自动部署 VPS、修改防火墙、路由器或系统设置。无个人设备标识、日志、
房间、邀请、密码、签名私钥或测试 APK。源码与许可证一同提供。
""").encode("utf-8")


def verify_package(archive_path: Path, manifest: dict, raw: bytes, expected_sums: bytes) -> None:
    with zipfile.ZipFile(archive_path) as archive:
        members = regular_zip(archive)
        hashes = {row["path"]: row for row in manifest["files"]}
        if (len(hashes) != len(manifest["files"]) or set(hashes) & {MANIFEST, SUMS}
                or set(members) != set(hashes) | {MANIFEST, SUMS}
                or archive.read(MANIFEST) != raw or archive.read(SUMS) != expected_sums):
            raise ValueError("Release archive manifest or files differ")
        for name, row in hashes.items():
            info = members[name]
            if info.file_size != row["bytes"] or zip_stream_hash(archive, info) != row["sha256"]:
                raise ValueError("Release archive entry failed size/hash check")


def publish_archive(staged: Path, output: Path) -> None:
    created = False
    try:
        with staged.open("rb") as src, output.open("xb") as dst:
            created = True
            shutil.copyfileobj(src, dst)
        if digest(staged) != digest(output):
            raise ValueError("Release output changed while writing")
    except BaseException:
        if created:
            output.unlink(missing_ok=True)
        raise


def pack(args) -> Path:
    commit = args.commit
    if not SHA.fullmatch(commit) or not hash_value(args.owner_certificate_sha256):
        raise ValueError("Specify exact source commit and independently pinned stable owner certificate SHA-256")
    tree = require_checkout(commit)
    build = tracked(commit, "build.gradle").decode("utf-8")
    protocol = native_protocol_version()
    min_sdk = int(exact_property(build, "appAndroidMinSDK"))
    paths = {"unsignedApkSha256": expect_file(args.unsigned_apk, ".apk"),
             "apkSha256": expect_file(args.apk, ".apk"),
             "testApkSha256": expect_file(args.test_apk, ".apk"),
             "serverSha256": expect_file(args.server, ".zip")}
    if len(set(paths.values())) != len(paths):
        raise ValueError("Unsigned, owner-signed, instrumentation and server inputs must be distinct")
    hashes = {k: digest(v) for k, v in paths.items()}
    if len(set(hashes.values())) != len(hashes):
        raise ValueError("Input artifacts must be distinct")
    actions_raw, actions = read_receipt(args.actions_receipt)
    android_raw, android = read_receipt(args.android_receipt)
    actions_sha, android_sha = sha_bytes(actions_raw), sha_bytes(android_raw)
    run_id = validate_actions(actions, commit, tree, hashes["serverSha256"], paths["serverSha256"].stat().st_size)
    validate_android(android, commit, tree, protocol, min_sdk, args.owner_certificate_sha256,
                     run_id, actions_sha, hashes)
    verify_archive(paths["serverSha256"], True)
    regular_zip(paths["serverSha256"])
    app = verify_apks(paths["unsignedApkSha256"], paths["apkSha256"], paths["testApkSha256"],
                      args.sdk, args.owner_certificate_sha256, build)
    if any(digest(path) != hashes[key] for key, path in paths.items()):
        raise ValueError("An input changed during verification")
    subprocess.run([sys.executable, str(ROOT / "scripts/privacy_guard.py"), "--revision", commit],
                   cwd=ROOT, check=True)
    output = args.output
    if output.exists() or output.is_symlink() or output.suffix.lower() != ".zip" or not output.parent.is_dir():
        raise ValueError("Output must be a new ZIP in an existing outside-checkout directory")
    output = output.resolve()
    if output.is_relative_to(ROOT.resolve()):
        raise ValueError("Release package must be written outside pinned checkout")

    with tempfile.TemporaryDirectory(prefix=".tpd-accepted-release-", dir=output.parent) as temp:
        temporary = Path(temp)
        source = temporary / "source.zip"
        provenance = source_snapshot(commit, source)
        if provenance["tree"] != tree:
            raise ValueError("Source snapshot tree mismatch")
        files = {"START_HERE.txt": readme(commit, android), "START_SERVER.sh": START_SH,
                 "START_SERVER.cmd": START_CMD, "source.zip": source,
                 PROVENANCE_NAME: json_bytes(provenance), ACTIONS_RECEIPT: actions_raw,
                 ANDROID_RECEIPT: android_raw, "LICENSE.txt": tracked(commit, "LICENSE.txt"),
                 "NATIVE_SERVER_RUNTIME.md": tracked(commit, "docs/coop/NATIVE_SERVER_RUNTIME.md"),
                 f"TPD-coop-RELEASE-{commit[:12]}.apk": paths["apkSha256"],
                 f"TPD-coop-native-{commit[:12]}.zip": paths["serverSha256"]}
        files.update({name: tracked(commit, "scripts/" + name) for name in LAUNCHERS})
        manifest = manifest_for(commit, tree, protocol, files, app, android, actions_sha, android_sha)
        actual = {row["path"]: row["sha256"] for row in manifest["files"]}
        if (actual[manifest["androidApk"]["path"]] != hashes["apkSha256"]
                or actual[manifest["nativeServer"]["path"]] != hashes["serverSha256"]
                or actual[ACTIONS_RECEIPT] != actions_sha or actual[ANDROID_RECEIPT] != android_sha):
            raise ValueError("Packaged binary / receipt hashes changed")
        raw = json_bytes(manifest)
        sums = sums_for(manifest, raw)
        staged = temporary / "accepted.zip"
        with zipfile.ZipFile(staged, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
            for name, data in sorted(files.items()):
                if isinstance(data, Path):
                    archive.write(data, name, compress_type=zipfile.ZIP_STORED)
                else:
                    info = zipfile.ZipInfo(name)
                    info.compress_type = zipfile.ZIP_DEFLATED
                    info.external_attr = (0o100755 if name == "START_SERVER.sh" else 0o100644) << 16
                    archive.writestr(info, data)
            archive.writestr(MANIFEST, raw)
            archive.writestr(SUMS, sums)
        verify_package(staged, manifest, raw, sums)
        if require_checkout(commit) != tree:
            raise ValueError("Pinned checkout changed during packaging")
        publish_archive(staged, output)
    return output


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--commit", required=True)
    parser.add_argument("--unsigned-apk", type=Path, required=True)
    parser.add_argument("--apk", type=Path, required=True, help="Exact APK already signed by stable owner key")
    parser.add_argument("--test-apk", type=Path, required=True, help="Private instrumentation input; not packaged")
    parser.add_argument("--server", type=Path, required=True)
    parser.add_argument("--actions-receipt", type=Path, required=True)
    parser.add_argument("--android-receipt", type=Path, required=True)
    parser.add_argument("--owner-certificate-sha256", required=True, help="Independently verified stable owner certificate fingerprint")
    parser.add_argument("--sdk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    try:
        output = pack(args)
    except (OSError, ValueError, RuntimeError, TypeError, KeyError, OverflowError, subprocess.SubprocessError, zipfile.BadZipFile) as exc:
        # Never dump private paths or arbitrary tool/device logs.
        print("Local release packaging rejected:", type(exc).__name__, file=sys.stderr)
        return 1
    print("Accepted local (not public deployment) package:", output.name)
    print("SHA-256:", digest(output))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
