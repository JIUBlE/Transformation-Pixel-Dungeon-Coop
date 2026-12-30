#!/usr/bin/env python3
"""Installable debug diagnostic receipt, never release or deploy approval."""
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

from coop_build_verify import ROOT, digest, native_protocol_version, probe_distribution, verify_archive
from coop_make_handoff import git, require_checkout, source_snapshot
from coop_portable_handoff import PROVENANCE_NAME

STATUS = "installable-debug-diagnostic-built-not-release"


def run_text(args: list[str]) -> str:
    return subprocess.check_output(args, cwd=ROOT, stderr=subprocess.STDOUT, text=True, encoding="utf-8")


def exact_property(build: str, name: str) -> str:
    found = re.findall(r"^\s*" + re.escape(name) + r"\s*=\s*(?:'([^']+)'|(\d+))\s*(?://.*)?$", build, flags=re.M)
    if len(found) != 1:
        raise ValueError("Cannot identify exact Gradle property " + name)
    return found[0][0] or found[0][1]


def badging_fields(badging: str, signing: str, build: str) -> dict:
    def field(pattern: str) -> str:
        matches = re.findall(pattern, badging, flags=re.M)
        if len(matches) != 1:
            raise ValueError("Missing or ambiguous APK metadata")
        return matches[0]

    package = field(r"^package: name='([^']+)'")
    version_code = field(r"^package: [^\n]*versionCode='([^']+)'")
    version_name = field(r"^package: [^\n]*versionName='([^']+)'")
    min_sdk = field(r"^sdkVersion:'(\d+)'$")
    target_sdk = field(r"^targetSdkVersion:'(\d+)'$")
    activity = field(r"^launchable-activity: name='([^']+)'")
    native_line = field(r"^native-code: (.+)$")
    abis = sorted(re.findall(r"'([^']+)'", native_line))
    certs = re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([a-fA-F0-9]{64})\s*$", signing, flags=re.M)
    if (package != exact_property(build, "appPackageName") + ".indev"
            or version_code != exact_property(build, "appVersionCode")
            or version_name != exact_property(build, "appVersionName") + "-INDEV"
            or min_sdk != exact_property(build, "appAndroidMinSDK")
            or target_sdk != exact_property(build, "appAndroidTargetSDK")
            or not activity.endswith(".AndroidLauncher") or len(certs) != 1
            or "application-debuggable" not in badging.splitlines()
            or "uses-permission: name='android.permission.INTERNET'" not in badging.splitlines()
            or not {"arm64-v8a", "armeabi-v7a", "x86_64", "x86"}.issubset(abis)):
        raise ValueError("APK metadata, debug package, runtime ABIs or signer does not match the pinned source")
    return {"package": package, "versionCode": int(version_code), "versionName": version_name,
            "minSdk": int(min_sdk), "targetSdk": int(target_sdk), "launchActivity": activity,
            "abis": abis, "debugSigned": True, "certificateSha256": certs[0].lower()}


def verify_apk(apk: Path, sdk: Path) -> dict:
    verify_archive(apk, False)
    tools = sdk / "build-tools" / "33.0.1"
    aapt, apksigner = tools / "aapt", tools / "apksigner"
    if not aapt.is_file() or not apksigner.is_file():
        raise ValueError("Android build-tools 33.0.1 required")
    badging = run_text([str(aapt), "dump", "badging", str(apk)])
    signing = run_text([str(apksigner), "verify", "--verbose", "--print-certs", str(apk)])
    info = badging_fields(badging, signing, (ROOT / "build.gradle").read_text(encoding="utf-8"))
    with zipfile.ZipFile(apk) as archive:
        names = set(archive.namelist())
        if len(names) != len(archive.namelist()):
            raise ValueError("Duplicate APK archive entry")
        for abi in info["abis"]:
            for lib in ("libgdx.so", "libgdx-freetype.so"):
                if f"lib/{abi}/{lib}" not in names:
                    raise ValueError("APK missing native runtime: " + abi + "/" + lib)
    return info


def tracked_file(commit: str, filename: str) -> bytes:
    return git("show", commit + ":" + filename)


def new_text(path: Path, text: str) -> None:
    with path.open("x", encoding="utf-8", newline="\n") as f:
        f.write(text)


def pack(commit: str, apk: Path, server: Path, sdk: Path, java: str) -> Path:
    tree = require_checkout(commit)
    subprocess.run([sys.executable, str(ROOT / "scripts" / "privacy_guard.py"), "--revision", commit], cwd=ROOT, check=True)
    if any(p.is_symlink() or not p.is_file() for p in (apk, server)):
        raise ValueError("Build artifacts must be real regular files")
    if (apk.resolve().parent != (ROOT / "android/build/outputs/apk/debug").resolve()
            or server.resolve().parent != (ROOT / "core/build/distributions").resolve()):
        raise ValueError("Use the current exact checkout's APK and server distribution")
    protocol = native_protocol_version()
    info = verify_apk(apk, sdk)
    verify_archive(server, True)
    root = ROOT / "build" / "coop-installable"
    root.mkdir(parents=True, exist_ok=True)
    out = root / commit[:12]
    if out.exists() or out.is_symlink():
        raise ValueError("Refuse overwrite of a diagnostic package")
    with tempfile.TemporaryDirectory(prefix=".installable-", dir=root) as temp:
        work = Path(temp) / "package"
        work.mkdir()
        # The actual server ZIP is launched and both clients authenticate with
        # the exact source protocol; no substituted server is permitted.
        probe_distribution(server, java, os.environ.copy(), Path(temp) / "native-probe.log")
        apk_name = f"TPD-coop-DEBUG-{commit[:12]}.apk"
        server_name = f"TPD-coop-native-{commit[:12]}.zip"
        shutil.copyfile(apk, work / apk_name)
        shutil.copyfile(server, work / server_name)
        if digest(apk) != digest(work / apk_name) or digest(server) != digest(work / server_name):
            raise ValueError("A binary changed during packaging")
        provenance = source_snapshot(commit, work / "source.zip")
        new_text(work / PROVENANCE_NAME, json.dumps(provenance, ensure_ascii=False, indent=2) + "\n")
        for name in ("coop_connection_codes.py", "coop_start_local_server.py"):
            (work / name).write_bytes(tracked_file(commit, "scripts/" + name))
        (work / "LICENSE.txt").write_bytes(tracked_file(commit, "LICENSE.txt"))
        (work / "NATIVE_SERVER_RUNTIME.md").write_bytes(tracked_file(commit, "docs/coop/NATIVE_SERVER_RUNTIME.md"))
        new_text(work / "START_LOCAL_SERVER.sh", '#!/usr/bin/env bash\nset -e\ncd -- "$(dirname -- "$0")"\nexec python3 coop_start_local_server.py "$@"\n')
        new_text(work / "START_LOCAL_SERVER.cmd", '@echo off\ncd /d "%~dp0"\nwhere py >nul 2>nul\nif errorlevel 1 (\n  python coop_start_local_server.py %*\n) else (\n  py -3 coop_start_local_server.py %*\n)\npause\n')
        new_text(work / "START_HERE.txt", f"""蜕变地牢 · 双人联机 debug 安装诊断包（未正式发布）
固定提交：{commit}
协议：{protocol}

1. 核对下载来源与 SHA256SUMS.txt，APK 签名证书 SHA-256：{info['certificateSha256']}。
2. 将 {apk_name} 复制到两台 Android 设备并安装。独立包名 {info['package']}，不覆盖正式单人版本。
   每次 CI 可生成不同 debug 签名；签名不同时旧 debug 包无法原位升级。先备份旧 debug 数据，不要盲目卸载。
3. 安装 Java 17 和 Python 3；解压本包，运行 START_LOCAL_SERVER.cmd（Windows）或 bash START_LOCAL_SERVER.sh（Linux/macOS）。
   新房间默认普通（共享视野、探索及物品鉴定信息）；--hardcore 创建各自探索及鉴定的硬核房间。已有房间模式不可更改，改用新的 --state-dir。
   仅绑定 127.0.0.1，生成并保留两个私有测试身份与独立房间；不启用外部监听、SSH 或修改路由。
4. 本地双手机 USB 测试：ADB 由使用者安装并授权。对两个确认过的设备分别执行 adb -s <设备序列> reverse tcp:27182 tcp:27182。
   主菜单 → 双人联机 → 粘贴联机码 → 确认，按各自席位使用启动器私有邀请。不要把凭证发到公开群聊。
   手机 127.0.0.1 只有经上述 USB 反向转发才能连接电脑的测试服。
5. 停服 Ctrl+C；重启仍用同一私有房间与身份。公网部署、证书和端口映射需要另行验收与授权。

本包仅证明精确提交 debug APK 构建、签名/包名/SDK/ABI 检查，同版 Java authority 双席回环握手。
尚未证明双 Android 端到端联机、完整机制验收、全部回归或正式签名；可控夹具必须真实执行被测原版机制，测试玩家战斗胜负不是发布门禁。安装探针另有独立 CI 结果，未写入本收据。
源码与许可证：source.zip、{PROVENANCE_NAME}、LICENSE.txt。
""")
        rows = []
        for path in sorted(work.iterdir()):
            if not path.is_file() or path.is_symlink():
                raise ValueError("Unexpected diagnostic file")
            rows.append({"path": path.name, "bytes": path.stat().st_size, "sha256": digest(path)})
        manifest = {"schema": 1, "status": STATUS, "commit": commit, "tree": tree,
                    "workflowRunId": os.environ.get("GITHUB_RUN_ID", ""),
                    "workflowRunAttempt": os.environ.get("GITHUB_RUN_ATTEMPT", ""),
                    "protocol": protocol, "buildPerformed": True, "releaseReady": False,
                    "deploymentAllowed": False, "androidDeviceAcceptance": False,
                    "androidInstallStatus": "not-run-in-this-build-receipt",
                    "standaloneServerProbe": "passed-two-authenticated-loopback-clients",
                    "apk": {"path": apk_name, **info}, "nativeServer": {"path": server_name}, "files": rows}
        new_text(work / "MANIFEST.json", json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
        new_text(work / "SHA256SUMS.txt", "".join(f"{digest(p)}  {p.name}\n" for p in sorted(work.iterdir())))
        if require_checkout(commit) != tree:
            raise ValueError("Pinned tree changed during packaging")
        work.rename(out)
    return out


def selftest() -> None:
    build = "\n".join(["appPackageName = 'com.Transform.Transformpixeldungeon'", "appVersionCode = 1006",
                         "appVersionName = '0.3.2fix1'", "appAndroidMinSDK = 14", "appAndroidTargetSDK = 34"])
    badging = "\n".join(["package: name='com.Transform.Transformpixeldungeon.indev' versionCode='1006' versionName='0.3.2fix1-INDEV'",
                           "sdkVersion:'14'", "targetSdkVersion:'34'", "launchable-activity: name='example.AndroidLauncher'",
                           "application-debuggable", "uses-permission: name='android.permission.INTERNET'",
                           "native-code: 'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'"])
    signing = "Signer #1 certificate SHA-256 digest: " + "a" * 64
    # Parser text fixtures only: no synthetic APK or fake build receipt.
    assert badging_fields(badging, signing, build)["minSdk"] == 14
    for bad, sig in [(badging.replace(".indev", ""), signing), (badging.replace("'x86_64'", ""), signing),
                     (badging.replace("application-debuggable", ""), signing), (badging, "not verified")]:
        try:
            badging_fields(bad, sig, build)
        except ValueError:
            pass
        else:
            raise AssertionError("Invalid debug package metadata fixture accepted")
    print("PASS metadata parser and rejection fixtures; no APK build claimed")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--commit")
    parser.add_argument("--apk", type=Path)
    parser.add_argument("--server", type=Path)
    parser.add_argument("--sdk", type=Path)
    parser.add_argument("--java", default="java")
    parser.add_argument("--selftest", action="store_true")
    args = parser.parse_args()
    try:
        if args.selftest:
            selftest()
            return 0
        if not args.commit or not re.fullmatch(r"[a-f0-9]{40}", args.commit) or not all((args.apk, args.server, args.sdk)):
            raise ValueError("Pin exact commit, SDK and current build APK and server ZIP")
        print(pack(args.commit, args.apk.absolute(), args.server.absolute(), args.sdk.resolve(), args.java))
        return 0
    except (ValueError, RuntimeError, OSError, zipfile.BadZipFile, subprocess.CalledProcessError) as exc:
        print("Diagnostic package stopped:", str(exc).splitlines()[0], file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
