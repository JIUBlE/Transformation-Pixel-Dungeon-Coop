#!/usr/bin/env python3
"""Verify, unpack and optionally build a pinned co-op candidate without Git."""
from __future__ import annotations

import argparse
import base64
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import subprocess
import sys
import tempfile
import zipfile

SHA1 = re.compile(r"[a-f0-9]{40}")
SHA256 = re.compile(r"[a-f0-9]{64}")
PROVENANCE_NAME = "SOURCE_PROVENANCE.json"
SOURCE_INPUT_NAME = "SOURCE_INPUT.json"
PORTABLE_NAME = "coop_portable_handoff.py"
PORTABLE_DOC = "agent/LOCAL_BUILD_HANDOFF.md"
PLAN_NAME = "agent/coop_deployment_plan.py"
CONFIG_NAME = "agent/private-deployment.example.json"
UNIT_NAME = "agent/tpd-coop-native.service"
PREFLIGHT_NAME = "agent/tpd-coop-native-preflight.sh"


def digest(path: Path) -> str:
    with path.open("rb") as stream:
        h = hashlib.sha256()
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
        return h.hexdigest()


def object_sha(kind: bytes, data: bytes) -> str:
    return hashlib.sha1(kind + b" " + str(len(data)).encode("ascii") + b"\0" + data).hexdigest()


def safe_path(name: str) -> str:
    # Treat paths uniformly on Windows, macOS and Linux. No aliases/traversal.
    if (not isinstance(name, str) or not name or "\\" in name or ":" in name
            or any(ord(c) < 32 for c in name)
            or any(p in ("", ".", "..") or p.endswith((".", " "))
                   or p.split(".")[0].upper() in ("CON", "PRN", "AUX", "NUL",
                       *(f"COM{i}" for i in range(1, 10)), *(f"LPT{i}" for i in range(1, 10)))
                   for p in name.split("/"))):
        raise ValueError("Unsafe archive relative path")
    return name


def verify_provenance(manifest: dict, expected_commit: str) -> dict[str, tuple[str, str]]:
    if not isinstance(manifest, dict) or set(manifest) != {"schema", "commit", "tree", "commitObject", "files"}:
        raise ValueError("Invalid source provenance schema")
    if manifest["schema"] != 1 or not SHA1.fullmatch(expected_commit) or manifest["commit"] != expected_commit:
        raise ValueError("Provenance commit mismatch")
    raw = base64.b64decode(manifest["commitObject"], validate=True)
    tree = manifest["tree"]
    if (not isinstance(tree, str) or not SHA1.fullmatch(tree)
            or object_sha(b"commit", raw) != expected_commit
            or not raw.startswith(b"tree " + tree.encode("ascii") + b"\n")):
        raise ValueError("Raw commit does not bind the expected source tree")

    # Construct Git's canonical recursive tree object from each tracked file.
    # The commit and all directories are verified independently of ZIP metadata.
    entries: dict[str, tuple[str, str]] = {}
    root = {}
    aliases = set()
    if not isinstance(manifest["files"], list):
        raise ValueError("Missing provenance entries")
    for row in manifest["files"]:
        if not isinstance(row, dict) or set(row) != {"path", "mode", "blob"}:
            raise ValueError("Malformed source entry")
        name = safe_path(row["path"])
        if (name.lower().split("/")[0] == ".git" or name.casefold() in aliases
                or row["mode"] not in ("100644", "100755")
                or not isinstance(row["blob"], str) or not SHA1.fullmatch(row["blob"])):
            raise ValueError("Unsafe, duplicate or malformed tracked file")
        aliases.add(name.casefold())
        value = (row["mode"], row["blob"])
        entries[name] = value
        node = root
        parts = name.split("/")
        for part in parts[:-1]:
            node = node.setdefault(part, {})
            if not isinstance(node, dict):
                raise ValueError("File/directory path conflict")
        if parts[-1] in node:
            raise ValueError("Duplicate source file/directory")
        node[parts[-1]] = value

    def tree_sha(node: dict) -> str:
        rows = []
        folded = set()
        for name, value in node.items():
            if name.casefold() in folded:
                raise ValueError("Case-ambiguous source directory")
            folded.add(name.casefold())
            key = name.encode("utf-8")
            if isinstance(value, dict):
                mode, sha = "40000", tree_sha(value)
                sort = key + b"/"
            else:
                mode, sha = value
                sort = key
            rows.append((sort, mode.encode("ascii") + b" " + key + b"\0" + bytes.fromhex(sha)))
        return object_sha(b"tree", b"".join(row for _, row in sorted(rows)))

    if not entries or tree_sha(root) != tree:
        raise ValueError("Source manifest does not reconstruct the exact Git tree")
    return entries


def regular_zip(zip_path: Path | zipfile.ZipFile) -> dict[str, zipfile.ZipInfo]:
    if not isinstance(zip_path, zipfile.ZipFile):
        with zipfile.ZipFile(zip_path) as z:
            return regular_zip(z)
    results = {}
    folded = set()
    for info in zip_path.infolist():
        name = info.filename.rstrip("/") if info.is_dir() else info.filename
        safe_path(name)
        mode = (info.external_attr >> 16) & 0xFFFF
        kind = stat.S_IFMT(mode)
        if kind and kind not in (stat.S_IFREG, stat.S_IFDIR):
            raise ValueError("Archive contains a link or special file")
        if name.casefold() in folded:
            raise ValueError("Duplicate or aliased archive member")
        folded.add(name.casefold())
        if not info.is_dir():
            results[name] = info
    return results


def verify_source_archive(path: Path, provenance: dict, commit: str,
                          destination: Path | None = None) -> None:
    entries = verify_provenance(provenance, commit)
    with zipfile.ZipFile(path) as z:
        members = regular_zip(z)
        if set(members) != {"tpd-source/" + name for name in entries}:
            raise ValueError("Source archive does not match pinned tree members")
        for name, (mode, blob) in entries.items():
            data = z.read(members["tpd-source/" + name])
            if object_sha(b"blob", data) != blob:
                raise ValueError("Tracked source file changed: " + name)
            if destination is not None:
                output = destination / name
                output.parent.mkdir(parents=True, exist_ok=True)
                with output.open("xb") as stream:
                    stream.write(data)
                if os.name != "nt":
                    output.chmod(0o755 if mode == "100755" else 0o644)


def verify_source_checkout(root: Path, manifest: Path, commit: str,
                           *, generated: bool = False) -> str:
    provenance = json.loads(manifest.read_text(encoding="utf-8"))
    entries = verify_provenance(provenance, commit)
    # No .git fabrication. The original commit bytes and tree bind the
    # immutable snapshot; generated files may be present only after building.
    if (root / ".git").exists() or (root / ".git").is_symlink():
        raise ValueError("Offline snapshot must not have a Git checkout")
    for name, (mode, blob) in entries.items():
        f = root / name
        if (f.is_symlink() or not f.is_file() or not f.resolve().is_relative_to(root.resolve())
                or object_sha(b"blob", f.read_bytes()) != blob):
            raise ValueError("Pinned source changed: " + name)
        if os.name != "nt" and bool(f.stat().st_mode & stat.S_IXUSR) != (mode == "100755"):
            raise ValueError("Pinned source executable bit changed: " + name)
    allowed_dirs = {d for name in entries for d in PurePosixPath(name).parents}
    modules = {"android", "core", "desktop", "ios", "SPD-classes", "services",
               "services/news", "services/updates", "services/news/debugNews",
               "services/news/shatteredNews", "services/updates/debugUpdates", "services/updates/githubUpdates",
               "services/updates/marketUpdates", "services/updates/noneUpdates"}
    generated_dirs = {".gradle", "build", "scripts/__pycache__", "android/libs"}
    generated_dirs.update(m + "/build" for m in modules)
    for current, dirs, files in os.walk(root, followlinks=False):
        for directory in dirs[:]:
            subdir = Path(current) / directory
            relative = subdir.relative_to(root).as_posix()
            if subdir.is_symlink():
                raise ValueError("Unexpected linked source directory: " + relative)
            if relative in generated_dirs and generated:
                dirs.remove(directory)
                continue
            if PurePosixPath(relative) not in allowed_dirs:
                raise ValueError("Unexpected directory in offline checkout: " + relative)
        for file in files:
            p = Path(current) / file
            relative = p.relative_to(root).as_posix()
            if relative not in entries and not (generated and relative == "local.properties" and not p.is_symlink()):
                raise ValueError("Unexpected file in offline checkout: " + relative)
    return provenance["tree"]


def verify_package(archive: zipfile.ZipFile, expected_commit: str) -> dict:
    members = regular_zip(archive)
    manifest = json.loads(archive.read("MANIFEST.json"))
    if (manifest.get("schema") != 1 or manifest.get("commit") != expected_commit
            or manifest.get("releaseReady") is not False or manifest.get("deploymentAllowed") is not False):
        raise ValueError("Candidate manifest does not match commit or local-only status")
    if not isinstance(manifest.get("files"), list):
        raise ValueError("Missing package payload manifest")
    paths = set()
    payload_rows = {}
    for row in manifest["files"]:
        name = safe_path(row["path"])
        if name == "MANIFEST.json" or name in paths or name not in members:
            raise ValueError("Missing or duplicate package member")
        paths.add(name)
        payload_rows[name] = (row.get("bytes"), row.get("sha256"))
        if (not isinstance(row.get("sha256"), str) or not SHA256.fullmatch(row["sha256"])
                or type(row.get("bytes")) is not int or members[name].file_size != row["bytes"]):
            raise ValueError("Invalid member size/hash: " + name)
        with archive.open(name) as stream:
            h = hashlib.sha256()
            for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                h.update(chunk)
        if h.hexdigest() != row["sha256"]:
            raise ValueError("Candidate member hash mismatch: " + name)
    if set(members) != paths | {"MANIFEST.json"}:
        raise ValueError("Unexpected package member")
    required = {"source.zip", PROVENANCE_NAME, PORTABLE_NAME, PORTABLE_DOC,
                PLAN_NAME, CONFIG_NAME, UNIT_NAME, PREFLIGHT_NAME, "START_HERE.txt"}
    required.update("agent/" + name for name in (
        "START_HERE.md", "AGENT_PROMPT.md", "FINAL_DELIVERY_CONTRACT.md",
        "ACCEPTANCE_MATRIX.md", "NATIVE_SERVER_RUNTIME.md"))
    if not required <= paths:
        raise ValueError("Missing portable handoff components")
    package_type = manifest.get("packageType")
    if package_type == "source-input":
        # A source-only bundle carries no report (even a failed one) and cannot
        # smuggle in binaries or other unexpected payload.
        if paths != required | {SOURCE_INPUT_NAME}:
            raise ValueError("SOURCE-INPUT cannot contain binaries, build evidence or unexpected files")
        receipt = json.loads(archive.read(SOURCE_INPUT_NAME))
        if receipt != {"schema": 1, "commit": expected_commit, "tree": manifest.get("tree"),
                       "status": "source-input-not-built", "releaseReady": False,
                       "deploymentAllowed": False, "buildPerformed": False, "artifacts": []}:
            raise ValueError("Invalid SOURCE-INPUT status; no build success may be represented")
    elif package_type == "tested-candidate":
        report = json.loads(archive.read("build-report.json"))
        if (report.get("commit") != expected_commit or report.get("tree") != manifest.get("tree")
                or report.get("releaseReady") is not False or report.get("deploymentAllowed") is not False):
            raise ValueError("Build report does not match candidate manifest")
        artifacts = report.get("artifacts")
        kinds = {"android-debug": ".apk", "desktop-debug": ".jar", "native-server": ".zip"}
        if not isinstance(artifacts, list) or len(artifacts) != len(kinds):
            raise ValueError("Candidate report lacks the three committed artifacts")
        artifact_paths = {}
        for row in artifacts:
            kind = row["type"]
            name = row["filename"]
            if kind not in kinds or not isinstance(name, str) or not name.endswith(kinds.pop(kind)) or "/" in name:
                raise ValueError("Invalid package artifact row")
            path = safe_path("artifacts/" + name)
            if path in artifact_paths:
                raise ValueError("Duplicate package artifact")
            artifact_paths[path] = (row["bytes"], row["sha256"])
        if artifact_paths != {p: row for p, row in payload_rows.items() if p.startswith("artifacts/")}:
            raise ValueError("Build receipt differs from packaged artifact hashes")

        if paths != required | {"build-report.json"} | set(artifact_paths):
            raise ValueError("Unexpected tested candidate payload")
    else:
        raise ValueError("Unrecognized package type")
    provenance = json.loads(archive.read(PROVENANCE_NAME))
    verify_provenance(provenance, expected_commit)
    if provenance["tree"] != manifest["tree"]:
        raise ValueError("Package manifest does not match source tree")
    # All copied executable/docs must be exactly the tracked source versions.
    entries = verify_provenance(provenance, expected_commit)
    mapping = {PORTABLE_NAME: "scripts/" + PORTABLE_NAME, PORTABLE_DOC: "docs/coop/LOCAL_BUILD_HANDOFF.md",
               PLAN_NAME: "scripts/coop_deployment_plan.py", CONFIG_NAME: "ops/private-deployment.example.json",
               UNIT_NAME: "ops/tpd-coop-native.service", PREFLIGHT_NAME: "ops/tpd-coop-native-preflight.sh"}
    for name in paths:
        if name.startswith("agent/") and name.endswith(".md") and name not in mapping:
            mapping[name] = "docs/coop/" + name.split("/")[-1]
    for name, source in mapping.items():
        if source not in entries or object_sha(b"blob", archive.read(name)) != entries[source][1]:
            raise ValueError("Handoff tool/document differs from tracked source: " + name)
    return manifest


def build_preflight(graphics: bool) -> None:
    java = Path(os.environ["JAVA_HOME"]) / "bin" / ("java.exe" if os.name == "nt" else "java") if os.environ.get("JAVA_HOME") else shutil.which("java")
    if not java:
        raise RuntimeError("Missing JDK 17. Set JAVA_HOME and rerun; no automatic system installation.")
    result = subprocess.run([str(java), "-version"], capture_output=True, text=True, check=True)
    if not re.search(r'version "17(?:[."]|$)', result.stderr + result.stdout):
        raise RuntimeError("Use JDK 17 for the build. Set JAVA_HOME and rerun.")
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not sdk or not (Path(sdk) / "platforms/android-33/android.jar").is_file() or not (Path(sdk) / "build-tools/33.0.1").is_dir():
        raise RuntimeError("Set ANDROID_HOME or ANDROID_SDK_ROOT to Android SDK with platform 33/build-tools 33.0.1; rerun.")
    if os.name != "nt" and not shutil.which("bash"):
        raise RuntimeError("Missing bash for Gradle wrapper.")
    if graphics and sys.platform.startswith("linux") and not (os.environ.get("DISPLAY") or os.environ.get("WAYLAND_DISPLAY")):
        if not shutil.which("xvfb-run"):
            raise RuntimeError("No graphical display. Supply Xvfb (xvfb-run) before the graphical build.")
    print("Local tools detected. Gradle 8.13 and dependencies must be cached or available to this build; no VPS access.")


def unpack_package(package: Path, output: Path, commit: str, expected_sha256: str) -> Path:
    if not SHA256.fullmatch(expected_sha256) or digest(package) != expected_sha256:
        raise ValueError("Outer candidate SHA-256 differs from the independently supplied checksum")
    if output.exists() or output.is_symlink() or not output.parent.is_dir():
        raise ValueError("Choose a new output directory in an existing parent; no overwrite")
    with zipfile.ZipFile(package) as z:
        verify_package(z, commit)
        provenance = json.loads(z.read(PROVENANCE_NAME))
        # Stage on the same filesystem; never partially overwrite an existing handoff.
        with tempfile.TemporaryDirectory(prefix=".tpd-portable-", dir=output.parent) as tmp:
            staged = Path(tmp) / "package"
            staged.mkdir()
            for name in regular_zip(z):
                path = staged / name
                path.parent.mkdir(parents=True, exist_ok=True)
                with z.open(name) as inp, path.open("xb") as out:
                    shutil.copyfileobj(inp, out)
            source = staged / "tpd-source"
            source.mkdir()
            verify_source_archive(staged / "source.zip", provenance, commit, source)
            verify_source_checkout(source, staged / PROVENANCE_NAME, commit)
            if output.exists() or output.is_symlink():
                raise ValueError("Output appeared during extraction; stop.")
            staged.rename(output)
    return output / "tpd-source"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--package", required=True, type=Path)
    parser.add_argument("--sha256", required=True, help="Whole ZIP checksum from trusted handoff, not from inside ZIP")
    parser.add_argument("--commit", required=True, help="Exact trusted published SHA")
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--build", action="store_true", help="Run build and required desktop graphical tests on local extracted source")
    args = parser.parse_args()
    try:
        if args.build:
            build_preflight(graphics=True)
        output = args.output.absolute()
        source = unpack_package(args.package, output, args.commit, args.sha256)
        package_type = json.loads((output / "MANIFEST.json").read_text(encoding="utf-8"))["packageType"]
        print(f"Verified pinned offline snapshot ({package_type}): {source}\nNO Git history, NO VPS access, NOT A RELEASE.")
        if args.build:
            command = [sys.executable, str(source / "scripts/coop_build_verify.py"),
                       "--commit", args.commit, "--snapshot-provenance", str(output / PROVENANCE_NAME), "--graphics"]
            if sys.platform.startswith("linux") and not (os.environ.get("DISPLAY") or os.environ.get("WAYLAND_DISPLAY")):
                command = ["xvfb-run", "-a", "--server-args=-screen 0 1920x1080x24"] + command
            return subprocess.call(command, cwd=source)
        return 0
    except (ValueError, KeyError, TypeError, OSError, RuntimeError, subprocess.CalledProcessError, zipfile.BadZipFile) as exc:
        print("Portable handoff stopped:", exc, file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
