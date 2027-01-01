#!/usr/bin/env python3
"""Package the exact tested native server and APK for local installation only."""
from __future__ import annotations

import argparse
import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import zipfile

from coop_build_verify import ROOT, digest, git, native_protocol_version, verify_archive


def validate_receipt(receipt, commit, protocol, apk, test_apk, server):
    fields = {"schema", "commit", "protocol", "coverage", "releaseReady", "deploymentAllowed",
              "apkSha256", "testApkSha256", "serverSha256", "initialCells", "finalCells"}
    if (not isinstance(receipt, dict) or set(receipt) != fields or receipt["schema"] != 1
            or receipt["commit"] != commit or receipt["protocol"] != protocol
            or receipt["coverage"] not in ("two-android-api33-emulators-native-map-tap-and-hud",
                                           "two-android-api33-emulators-routed-tls-clipboard-invite-ui-map-tap-and-hud")
            or receipt["releaseReady"] is not False or receipt["deploymentAllowed"] is not False):
        raise ValueError("invalid or incomplete paired Android receipt")
    for key, path in (("apkSha256", apk), ("testApkSha256", test_apk), ("serverSha256", server)):
        if receipt[key] != digest(path):
            raise ValueError("tested input hash changed")
    start, end = receipt["initialCells"], receipt["finalCells"]
    for cells in (start, end):
        if (not isinstance(cells, list) or len(cells) != 2
                or any(type(c) is not int or c < 0 for c in cells) or len(set(cells)) != 2):
            raise ValueError("invalid native cell pair")
    if any(a == b for a, b in zip(start, end)):
        raise ValueError("both seats did not commit actual movement")


def selftest():
    with tempfile.TemporaryDirectory() as temp:
        paths = [Path(temp) / n for n in ("app.apk", "test.apk", "server.zip")]
        for i, path in enumerate(paths):
            path.write_bytes(bytes([i]))
        commit = "a" * 40
        receipt = dict(schema=1, commit=commit, protocol=91,
                       coverage="two-android-api33-emulators-native-map-tap-and-hud",
                       releaseReady=False, deploymentAllowed=False,
                       apkSha256=digest(paths[0]), testApkSha256=digest(paths[1]),
                       serverSha256=digest(paths[2]), initialCells=[9, 10], finalCells=[8, 11])
        validate_receipt(receipt, commit, 91, *paths)
        validate_receipt(dict(receipt,coverage="two-android-api33-emulators-routed-tls-clipboard-invite-ui-map-tap-and-hud"),commit,91,*paths)
        for patch in ({"releaseReady": True}, {"commit": "b" * 40}, {"protocol": 90},
                      {"apkSha256": "0" * 64}, {"testApkSha256": "0" * 64},
                      {"finalCells": [9, 11]}, {"finalCells": [8, 8]},
                      {"initialCells": [False, 10]}, {"coverage": "anything"}):
            try:
                validate_receipt(dict(receipt, **patch), commit, 91, *paths)
            except ValueError:
                continue
            raise AssertionError("accepted invalid installable package evidence")
    print("PASS paired Android candidate packaging evidence rejection tests")


def main():
    p = argparse.ArgumentParser(__doc__)
    p.add_argument("--commit")
    p.add_argument("--selftest", action="store_true")
    for name in ("proof", "apk", "test-apk", "server", "output"):
        p.add_argument("--" + name, type=Path)
    a = p.parse_args()
    if a.selftest:
        selftest()
        return
    if not all((a.commit, a.proof, a.apk, a.test_apk, a.server, a.output)):
        p.error("commit, proof, APKs, server and output required")
    if not re.fullmatch(r"[a-f0-9]{40}", a.commit) or git("rev-parse", "HEAD") != a.commit:
        raise ValueError("pinned source checkout required")
    protocol = native_protocol_version()
    apk, test_apk, server = (f.resolve(strict=True) for f in (a.apk, a.test_apk, a.server))
    if apk == test_apk:
        raise ValueError("player and instrumentation APKs must be separate")
    verify_archive(apk, False)
    verify_archive(test_apk, False)
    verify_archive(server, True)
    proof = a.proof.resolve(strict=True)
    receipt = json.loads((proof / "PAIR-PASS.json").read_text(encoding="utf-8"))
    validate_receipt(receipt, a.commit, protocol, apk, test_apk, server)
    for seat in (0, 1):
        if not (proof / f"seat-{seat}.png").read_bytes().startswith(b"\x89PNG\r\n\x1a\n"):
            raise ValueError("actual seat framebuffer proof missing")
    out = a.output.resolve()
    out.mkdir(parents=True, exist_ok=False)
    files = {}
    for src, filename in ((apk, "TPD-coop-local.apk"), (server, "TPD-coop-native-server.zip"),
                          (proof / "PAIR-PASS.json", "PAIR-PASS.json"),
                          (proof / "seat-0.png", "seat-0.png"), (proof / "seat-1.png", "seat-1.png"),
                          (ROOT / "LICENSE.txt", "LICENSE.txt"),
                          (ROOT / "docs/coop/NATIVE_SERVER_RUNTIME.md", "NATIVE_SERVER_RUNTIME.md"),
                          (ROOT / "docs/coop/LOCAL_BUILD_HANDOFF.md", "LOCAL_BUILD_HANDOFF.md")):
        files[filename] = out / filename
        shutil.copyfile(src, files[filename])
    # Include the exact corresponding source for the distributable binaries.
    files["source.zip"] = out / "source.zip"
    subprocess.run(["git", "archive", "--format=zip", "--output=" + str(files["source.zip"]),
                    a.commit], cwd=ROOT, check=True)
    with zipfile.ZipFile(files["source.zip"]) as z:
        if z.testzip() is not None:
            raise ValueError("invalid pinned source archive")
    files["README.txt"] = out / "README.txt"
    files["README.txt"].write_text(
        "蜕变地牢双人联机本地安装候选包\n"
        f"源码提交 {a.commit}\n协议 {protocol}\n\n"
        "此 APK 已由两个隔离 Android API 33 模拟器实际安装，同一原生服务端中两席完成移动与 HUD 验收。\n"
        + ("已另通过 Android 模拟器实际主菜单、剪贴板邀请码窗口、确认连接与路由 TLS 验收（无 ADB 端口转发）。\n"
           if "routed-tls-clipboard" in receipt["coverage"] else "")
        + "这是本地试玩版本，尚未完成全部原版机制、真实手机及公网正式发布验收。\n"
        "1. 两台设备安装 TPD-coop-local.apk，勿安装测试 APK（本包没有测试 APK）。\n"
        "2. 解压 TPD-coop-native-server.zip，使用 Java 17 或兼容版本。\n"
        "3. 按 NATIVE_SERVER_RUNTIME.md 生成独立席位令牌并启动本地权威服务。\n"
        "4. 按 LOCAL_BUILD_HANDOFF.md 使用 ADB reverse 及联机菜单接入。\n"
        "5. 仅使用本地独立测试房间；不得直接部署公网或覆盖既有存档。\n"
        "6. SHA256SUMS.txt 可核对文件完整性，PAIR-PASS.json 记录自动验收所用的精确制品哈希。\n",
        encoding="utf-8")
    if digest(files["TPD-coop-local.apk"]) != receipt["apkSha256"] or digest(files["TPD-coop-native-server.zip"]) != receipt["serverSha256"]:
        raise ValueError("packaged binaries differ from tested binaries")
    (out / "SHA256SUMS.txt").write_text("".join(f"{digest(path)}  {name}\n"
        for name, path in sorted(files.items())), encoding="utf-8")
    print("PASS local installation candidate contains exact tested APK and authority; no release claimed")


if __name__ == "__main__":
    main()
