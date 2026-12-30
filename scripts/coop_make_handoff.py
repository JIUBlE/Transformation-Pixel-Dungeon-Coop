#!/usr/bin/env python3
"""Create an offline SOURCE-INPUT or verified SOURCE + BUILD candidate, never a deployment package.

A green automated report is necessary but not sufficient for release. This tool
has no option to promote a candidate, access SSH, or authorize deployment.
"""
from __future__ import annotations

import argparse
import base64
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import subprocess
import sys
import tempfile
import zipfile

from coop_build_verify import (ROOT, digest, verify_archive, one, COMBINED_NATIVE_STEP,
                               SPECIAL_GRAPHICAL_STEPS)
from coop_portable_handoff import (PROVENANCE_NAME, PORTABLE_NAME, PORTABLE_DOC, PLAN_NAME,
                                   CONFIG_NAME, UNIT_NAME, PREFLIGHT_NAME, SOURCE_INPUT_NAME, verify_provenance,
                                   verify_source_archive, verify_package)

ARTIFACTS = {
    "android-debug": ".apk",
    "desktop-debug": ".jar",
    "native-server": ".zip",
}
REQUIRED_STEPS = {
    "java-version", "gradle-version", "message-encoding", "core-tests",
    "native-gameplay", "native-network", "native-d20-to-d24", "native-late-game",
    "build-artifacts", "standalone-native-probe", "graphical-runtime-classpath",
    "two-real-desktop-clients", "assisted-full-dungeon", "native-solo-graphical-save",
    "native-friendly-fire-seat0", "native-friendly-fire-seat1", "native-alchemy-seat0",
    "native-alchemy-seat1", "native-alchemy-toolkit0", "native-alchemy-toolkit1",
    "native-friar-admission", "native-friar-seat0", "native-friar-seat1",
    "native-princess-admission", "native-princess-seat0", "native-princess-seat1",
    COMBINED_NATIVE_STEP, *SPECIAL_GRAPHICAL_STEPS,
}
DOCS = (
    "START_HERE.md", "AGENT_PROMPT.md", "LOCAL_BUILD_HANDOFF.md",
    "FINAL_DELIVERY_CONTRACT.md", "ACCEPTANCE_MATRIX.md", "NATIVE_SERVER_RUNTIME.md",
)
CI_CHECKS = {
    "source-input", "combined-native-integration", "economy", "late-game", "full-regressions", "privacy", "build-artifacts",
    "standalone-native-probe", "graphical-runtime-classpath",
    "two-real-desktop-clients", "assisted-full-dungeon", "native-solo-graphical-save",
    "native-friendly-fire-seat0", "native-friendly-fire-seat1", "native-alchemy-seat0",
    "native-alchemy-seat1", "native-alchemy-toolkit0", "native-alchemy-toolkit1",
    "native-friar-admission", "native-friar-seat0", "native-friar-seat1",
    "native-princess-admission", "native-princess-seat0", "native-princess-seat1",
}
SHA = re.compile(r"[a-f0-9]{40}")
HASH = re.compile(r"[a-f0-9]{64}")


def git(*args: str) -> bytes:
    return subprocess.check_output(["git", *args], cwd=ROOT)


def require_checkout(commit: str) -> str:
    if not SHA.fullmatch(commit) or git("rev-parse", "HEAD").decode().strip() != commit:
        raise ValueError("Check out the exact published commit before packaging")
    if git("status", "--porcelain", "--untracked-files=normal"):
        raise ValueError("Packaging requires a clean, separate checkout")
    return git("rev-parse", "HEAD^{tree}").decode().strip()


def check_report(report: dict, commit: str, tree: str, directory: Path,
                 check_archive=verify_archive) -> dict[str, Path]:
    if (report.get("schema") != 1 or report.get("commit") != commit
            or report.get("tree") != tree
            or report.get("status") != "automated-build-passed-awaiting-manual-acceptance"
            or report.get("releaseReady") is not False
            or report.get("deploymentAllowed") is not False
            or not report.get("finishedUtc")):
        raise ValueError("Expected the completed candidate report from this exact commit/tree")
    steps = report.get("steps")
    if not isinstance(steps, list) or not all(isinstance(s, dict) for s in steps):
        raise ValueError("Missing step evidence")
    names = [s.get("name") for s in steps]
    if (len(names) != len(set(names)) or not REQUIRED_STEPS.issubset(names)
            or any(s.get("status") != "passed" or s.get("returncode", 0) != 0 for s in steps)):
        raise ValueError("A required step is missing, duplicated, failed, or not executed")
    files = report.get("artifacts")
    if not isinstance(files, list) or len(files) != len(ARTIFACTS):
        raise ValueError("Expected exactly the three candidate binaries")
    result: dict[str, Path] = {}
    paths: set[str] = set()
    for row in files:
        kind, name = row.get("type"), row.get("filename")
        if kind not in ARTIFACTS or kind in result or not isinstance(name, str):
            raise ValueError("Unrecognized or repeated artifact")
        if (not re.fullmatch(r"[A-Za-z0-9_.-]{1,160}", name)
                or name in {".", ".."} or not name.endswith(ARTIFACTS[kind])
                or name.casefold() in paths):
            raise ValueError("Unsafe or repeated artifact name")
        paths.add(name.casefold())
        f = directory / name
        if f.is_symlink() or not f.is_file() or f.resolve().parent != directory.resolve():
            raise ValueError("Candidate artifact missing or outside its report directory")
        expected = row.get("sha256")
        if (not isinstance(expected, str) or not HASH.fullmatch(expected)
                or type(row.get("bytes")) is not int or f.stat().st_size != row["bytes"]
                or digest(f) != expected):
            raise ValueError("Candidate artifact does not match recorded size and SHA-256")
        check_archive(f, kind == "native-server")
        result[kind] = f
    return result


def source_snapshot(commit: str, destination: Path) -> dict:
    # Include tracked source only, not local Git config, room files, log files,
    # ignored files, credentials, or unrelated branches. No old Git history.
    rows = git("ls-tree", "-r", "--full-tree", "-z", commit).split(b"\0")
    expected = set()
    entries = []
    for row in rows:
        if not row:
            continue
        meta, name = row.split(b"\t", 1)
        if not (meta.startswith(b"100644 blob ") or meta.startswith(b"100755 blob ")):
            raise ValueError("Source contains a symlink, submodule, or non-regular Git entry")
        path = name.decode("utf-8")
        p = PurePosixPath(path)
        if p.is_absolute() or ".." in p.parts or "\\" in path:
            raise ValueError("Unsafe source entry")
        expected.add("tpd-source/" + path)
        mode, _, blob = meta.decode("ascii").split()
        entries.append({"path": path, "mode": mode, "blob": blob})
    if not expected:
        raise ValueError("Empty source tree")
    subprocess.run(["git", "archive", "--format=zip", "--prefix=tpd-source/",
                    "--output=" + str(destination), commit], cwd=ROOT, check=True)
    with zipfile.ZipFile(destination) as z:
        regular = [i.filename for i in z.infolist() if not i.is_dir()]
        if len(regular) != len(set(regular)) or set(regular) != expected or z.testzip() is not None:
            raise ValueError("Source archive does not match the complete pinned Git tree")
    provenance = {"schema": 1, "commit": commit, "tree": git("rev-parse", commit+"^{tree}").decode().strip(),
                  "commitObject": base64.b64encode(git("cat-file", "commit", commit)).decode("ascii"),
                  "files": entries}
    verify_provenance(provenance, commit)
    verify_source_archive(destination, provenance, commit)
    return provenance


def safe_report(report: dict, commit: str, tree: str) -> dict:
    # Copy only structured evidence, not freeform machine-specific logs/paths.
    common = {
        "commit": commit, "tree": tree,
        "releaseReady": False, "deploymentAllowed": False,
        "manualAcceptance": "Physical Android and remaining two-client feature acceptance remain required. Assisted end-to-end evidence is functional, not an unassisted victory.",
        "artifacts": [{k: a[k] for k in ("type", "filename", "bytes", "sha256")}
                      for a in report["artifacts"]],
    }
    if report["schema"] == 2:
        common.update(schema=2, status="ci-candidate-passed-awaiting-manual-acceptance",
                      ciRunId=report["ciRunId"], project=report["project"],
                      checks=report["checks"])
    else:
        common.update(schema=1, status="automated-build-passed-awaiting-manual-acceptance",
                      steps=[{"name": n, "status": "passed"} for n in sorted(REQUIRED_STEPS)])
    return common


def sha_bytes(b: bytes) -> str:
    return hashlib.sha256(b).hexdigest()


def write_candidate(destination: Path, commit: str, tree: str, report: dict | None,
                    files: dict[str, Path], snapshot: Path, docs: dict[str, bytes],
                    provenance: dict, portable: dict[str, bytes]) -> None:
    source_only = report is None
    if source_only and files:
        raise ValueError("SOURCE-INPUT cannot contain any prebuilt binaries")
    package_type = "source-input" if source_only else "tested-candidate"
    readme = (("蜕变地牢双人联机 MOD —— SOURCE-INPUT：仅源码，尚未构建、未验收，没有 APK 或服务端二进制\n"
               if source_only else "蜕变地牢双人联机 MOD —— 本地构建候选，不是正式版\n") +

        "固定 Git 提交: " + commit + "\n"
        "源码: source.zip（完整固定提交的跟踪文件；无 Git 历史）。\n"
        "离线重建: 先通过外部可信 SHA-256 校验整包；解出 coop_portable_handoff.py，"
        "参照 agent/LOCAL_BUILD_HANDOFF.md 验证原始提交、Git 树和每个文件后自动本地构建。\n"
        "在线复现: git clone https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop.git tpd-coop\n"
        "随后 git -C tpd-coop switch --detach " + commit + "\n"
        "在干净检出中运行 python scripts/coop_build_verify.py --commit " + commit + " --graphics\n"
        "阅读 agent/AGENT_PROMPT.md 和 agent/ACCEPTANCE_MATRIX.md。\n"
        "本包仅供本地测试。受控原版功能链与自然无辅助压力测试独立；Android 实机及剩余功能仍须验收。\n"
        "禁止登录 VPS、部署公网、自动生成正式连接凭据或声称发布完成。\n"
        "不含私有 VPS 配置、房间存档、完整构建日志、TLS 私钥或席位密钥。\n"
        "MANIFEST.json 中的 SHA-256 检查包内文件完整性；它不是发布签名。\n"
    ).encode("utf-8")
    payload: dict[str, Path | bytes] = {
        "START_HERE.txt": readme, "source.zip": snapshot,
        PROVENANCE_NAME: (json.dumps(provenance, ensure_ascii=False, indent=2) + "\n").encode("utf-8"),
    }
    if source_only:
        payload[SOURCE_INPUT_NAME] = (json.dumps({
            "schema": 1, "commit": commit, "tree": tree,
            "status": "source-input-not-built", "releaseReady": False,
            "deploymentAllowed": False,
            "buildPerformed": False, "artifacts": []
        }, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
    else:
        payload["build-report.json"] = (json.dumps(safe_report(report, commit, tree),
                                                  ensure_ascii=False, indent=2) + "\n").encode("utf-8")
    for kind in sorted(files):
        p = files[kind]
        payload["artifacts/" + p.name] = p
    for name, contents in docs.items():
        if name not in DOCS:
            raise ValueError("Unexpected public document")
        payload["agent/" + name] = contents
    if set(portable) != {PORTABLE_NAME, PLAN_NAME, CONFIG_NAME, UNIT_NAME, PREFLIGHT_NAME}:
        raise ValueError("Portable handoff tools not complete")
    payload.update(portable)
    manifest = {
        "schema": 1, "commit": commit, "tree": tree,
        "packageType": package_type, "releaseReady": False, "deploymentAllowed": False,
        "files": [{"path": name, "bytes": value.stat().st_size if isinstance(value, Path) else len(value),
                   "sha256": digest(value) if isinstance(value, Path) else sha_bytes(value)}
                  for name, value in sorted(payload.items())],
    }
    binary_rows = {r["path"]: (r["bytes"], r["sha256"]) for r in manifest["files"]
                   if r["path"].startswith("artifacts/")}
    if binary_rows != {"artifacts/" + a["filename"]: (a["bytes"], a["sha256"])
                       for a in ([] if source_only else report["artifacts"])}:
        raise ValueError("Candidate binaries changed since the build report")
    with zipfile.ZipFile(destination, "x", compression=zipfile.ZIP_DEFLATED, compresslevel=3) as archive:
        for name, value in sorted(payload.items()):
            if isinstance(value, Path):
                archive.write(value, name)
            else:
                archive.writestr(name, value)
        archive.writestr("MANIFEST.json", json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
    # Streaming verification catches both a bad copy and artifacts changing
    # during packaging. In particular, no re-read of a 200 MB ZIP into memory.
    with zipfile.ZipFile(destination) as archive:
        names = archive.namelist()
        if len(names) != len(set(names)) or set(names) != set(payload) | {"MANIFEST.json"}:
            raise ValueError("Unexpected handoff payload")
        for row in manifest["files"]:
            h = hashlib.sha256()
            with archive.open(row["path"]) as stream:
                for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                    h.update(chunk)
            if archive.getinfo(row["path"]).file_size != row["bytes"] or h.hexdigest() != row["sha256"]:
                raise ValueError("Handoff verification failed: " + row["path"])
        verify_package(archive, commit)


def make_candidate(commit: str, report_path: Path, destination: Path | None) -> Path:
    tree = require_checkout(commit)
    report_path = report_path.resolve(strict=True)
    allowed = (ROOT / "build" / "coop-handoff").resolve()
    if report_path.name != "build-report.json" or not report_path.is_relative_to(allowed):
        raise ValueError("Select the local build-report.json created by coop_build_verify.py")
    report = json.loads(report_path.read_text(encoding="utf-8"))
    files = check_report(report, commit, tree, report_path.parent)
    out = destination or (report_path.parent / f"TPD-coop-CANDIDATE-{commit[:12]}.zip")
    return publish_candidate(commit, tree, report, files, out)


def ci_receipt(commit: str, env: dict[str, str]) -> tuple[str, dict[str, str]]:
    # A CI candidate records actual workflow check outcomes (not a forged
    # local-build report). This is not a cryptographic attestation; verify the
    # linked public run independently. No release status can be inferred.
    if (env.get("GITHUB_ACTIONS") != "true" or env.get("GITHUB_SHA") != commit
            or env.get("GITHUB_REPOSITORY", "").lower() != "jiuble/transformation-pixel-dungeon-coop"
            or env.get("GITHUB_JOB") != "candidate-build"):
        raise ValueError("CI mode is restricted to the candidate-build workflow")
    run_id = env.get("GITHUB_RUN_ID", "")
    if not re.fullmatch(r"[0-9]{1,20}", run_id):
        raise ValueError("Missing CI run ID")
    checks = json.loads(env.get("TPD_COOP_CI_CHECKS", "{}"))
    if (not isinstance(checks, dict) or set(checks) != CI_CHECKS
            or any(value != "success" for value in checks.values())):
        raise ValueError("Missing or failed CI prerequisite; no candidate package")
    return run_id, checks


def make_ci_candidate(commit: str, destination: Path | None) -> Path:
    tree = require_checkout(commit)
    run_id, checks = ci_receipt(commit, os.environ)
    # These three files come directly from the actual Gradle build step.
    files = {
        "android-debug": one("android/build/outputs/apk/debug/*.apk"),
        "desktop-debug": one("desktop/build/libs/*-debug.jar"),
        "native-server": one("core/build/distributions/tpd-coop-native-*.zip"),
    }
    rows = []
    for kind, path in files.items():
        if path.is_symlink():
            raise ValueError("CI artifact is a symlink")
        verify_archive(path, kind == "native-server")
        rows.append({"type": kind, "filename": path.name, "bytes": path.stat().st_size,
                     "sha256": digest(path)})
    report = {"schema": 2, "commit": commit, "tree": tree,
              "status": "ci-candidate-passed-awaiting-manual-acceptance",
              "ciRunId": run_id, "project": "JIUBlE/Transformation-Pixel-Dungeon-Coop",
              "checks": checks, "releaseReady": False, "deploymentAllowed": False,
              "artifacts": rows}
    directory = ROOT / "build" / "coop-handoff" / ("ci-" + run_id)
    directory.mkdir(parents=True, exist_ok=True)
    return publish_candidate(commit, tree, report, files,
                             destination or directory / f"TPD-coop-CANDIDATE-{commit[:12]}.zip")


def publish_candidate(commit: str, tree: str, report: dict | None,
                      files: dict[str, Path], destination: Path) -> Path:
    subprocess.run([sys.executable, str(ROOT / "scripts" / "privacy_guard.py"),
                    "--revision", commit], cwd=ROOT, check=True)
    out = destination.resolve()
    if out.suffix.lower() != ".zip" or out.exists() or out.is_symlink() or not out.parent.is_dir():
        raise ValueError("Output must be a new ZIP in an existing directory")
    with tempfile.TemporaryDirectory(prefix=".tpd-handoff-", dir=out.parent) as temp:
        tempdir = Path(temp)
        snapshot = tempdir / "source.zip"
        provenance = source_snapshot(commit, snapshot)
        docs = {name: git("show", commit + ":docs/coop/" + name) for name in DOCS}
        package = tempdir / "candidate.zip"
        portable = {PORTABLE_NAME: git("show", commit + ":scripts/" + PORTABLE_NAME),
                    PLAN_NAME: git("show", commit + ":scripts/coop_deployment_plan.py"),
                    CONFIG_NAME: git("show", commit + ":ops/private-deployment.example.json"),
                    UNIT_NAME: git("show", commit + ":ops/tpd-coop-native.service"),
                    PREFLIGHT_NAME: git("show", commit + ":ops/tpd-coop-native-preflight.sh")}
        write_candidate(package, commit, tree, report, files, snapshot, docs, provenance, portable)
        # The source tree should not have changed. Creating an untracked
        # temporary directory inside the repository would fail this test, so
        # use the ignored build output path (default) or an external directory.
        if require_checkout(commit) != tree:
            raise ValueError("Source changed during packaging")
        # Same filesystem, atomic no-overwrite publication.
        os.link(package, out)
    return out


def make_source_input(commit: str, destination: Path | None) -> Path:
    """Source preparation only. No report, artifact, or fabricated build evidence."""
    tree = require_checkout(commit)
    directory = ROOT / "build" / "coop-handoff" / ("source-" + commit[:12])
    directory.mkdir(parents=True, exist_ok=True)
    output = destination or directory / f"TPD-coop-SOURCE-INPUT-{commit[:12]}.zip"
    # Preserve the visible distinction even if a custom filename is requested.
    if "SOURCE-INPUT" not in output.name:
        raise ValueError("Source preparation ZIP filename must visibly include SOURCE-INPUT")
    return publish_candidate(commit, tree, None, {}, output)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--commit", required=True)
    modes = parser.add_mutually_exclusive_group(required=True)
    modes.add_argument("--report", type=Path)
    modes.add_argument("--ci-candidate", action="store_true")
    modes.add_argument("--source-input", action="store_true", help="Only exact source and handoff tools; no build result")
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    try:
        if args.source_input:
            p = make_source_input(args.commit, args.output)
            label = "SOURCE-INPUT (not built; no artifacts)"
        else:
            p = (make_ci_candidate(args.commit, args.output) if args.ci_candidate
                 else make_candidate(args.commit, args.report, args.output))
            label = "Candidate (automated checks only)"
        print(f"{label}: {p}\nSHA-256: {digest(p)}\nNOT RELEASE READY; NO DEPLOYMENT.")
        return 0
    except (ValueError, OSError, RuntimeError, subprocess.CalledProcessError, zipfile.BadZipFile) as exc:
        print(f"Candidate packaging stopped: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
