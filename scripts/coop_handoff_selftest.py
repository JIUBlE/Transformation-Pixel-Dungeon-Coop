#!/usr/bin/env python3
"""Candidate packaging regression checks, no real service, network or secrets."""
import base64
import copy
import hashlib
import subprocess
import json
from pathlib import Path
import re
import shlex
import sys
import tempfile
import unittest
import zipfile

from coop_build_verify import (COMBINED_NATIVE_TASKS, COMBINED_NATIVE_STEP, SPECIAL_GRAPHICAL_FIXTURES,
                               SPECIAL_GRAPHICAL_STEPS, STEPS)
from coop_make_handoff import (ARTIFACTS, REQUIRED_STEPS, CI_CHECKS, ci_receipt, check_report,
                              digest, source_snapshot, write_candidate, require_checkout, DOCS)
from coop_portable_handoff import (PROVENANCE_NAME, SOURCE_INPUT_NAME, PORTABLE_NAME, PLAN_NAME, CONFIG_NAME,
                                    UNIT_NAME, PREFLIGHT_NAME, verify_source_checkout, unpack_package,
                                    verify_provenance, verify_source_archive, verify_package)
from coop_deployment_plan import make_plan


class CandidatePackageTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        repo = self.root / "source-fixture"
        repo.mkdir()
        def git(*args):
            return subprocess.check_output(["git", "-C", str(repo), *args])
        git("init", "-q")
        self.docs = {name: ("fixture " + name).encode() for name in DOCS}
        paths = {"docs/coop/" + name: contents for name, contents in self.docs.items()}
        mapping = {PORTABLE_NAME: "scripts/" + PORTABLE_NAME,
                   PLAN_NAME: "scripts/coop_deployment_plan.py",
                   CONFIG_NAME: "ops/private-deployment.example.json",
                   UNIT_NAME: "ops/tpd-coop-native.service",
                   PREFLIGHT_NAME: "ops/tpd-coop-native-preflight.sh"}
        self.portable = {name: ("fixture " + name).encode() for name in mapping}
        paths.update({source: self.portable[name] for name, source in mapping.items()})
        paths["fixture.txt"] = b"actual blob contents"
        for name, data in paths.items():
            f = repo / name
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_bytes(data)
        git("add", ".")
        git("-c", "user.name=Fixture", "-c", "user.email=fixture@example.invalid",
            "-c", "commit.gpgsign=false", "commit", "-qm", "candidate fixture")
        self.commit, self.tree = [git("rev-parse", ref).decode().strip() for ref in ("HEAD", "HEAD^{tree}")]
        rows = []
        for line in git("ls-tree", "-r", "-z", "HEAD").split(b"\0"):
            if not line:
                continue
            meta, name = line.split(b"\t")
            mode, _, blob = meta.decode().split()
            rows.append({"path": name.decode(), "mode": mode, "blob": blob})
        self.provenance = {"schema": 1, "commit": self.commit, "tree": self.tree,
                           "commitObject": base64.b64encode(git("cat-file", "commit", "HEAD")).decode(),
                           "files": rows}
        self.snapshot = self.root / "source.zip"
        self.snapshot.write_bytes(git("archive", "--format=zip", "--prefix=tpd-source/", "HEAD"))
        self.report = {
            "schema": 1, "commit": self.commit, "tree": self.tree,
            "status": "automated-build-passed-awaiting-manual-acceptance",
            "releaseReady": False, "deploymentAllowed": False, "finishedUtc": "fixture",
            "steps": [{"name": s, "status": "passed"} for s in sorted(REQUIRED_STEPS)],
            "artifacts": [],
        }
        for kind, suffix in ARTIFACTS.items():
            path = self.root / (kind + suffix)
            path.write_bytes(kind.encode())
            self.report["artifacts"].append({"type": kind, "filename": path.name,
                                             "bytes": path.stat().st_size, "sha256": digest(path)})

    def validate(self, report=None):
        # Archive shape verification is tested against actual APK/JAR/server
        # artifacts in build_verify; synthetic fixture bytes are not binaries.
        return check_report(report or self.report, self.commit, self.tree,
                            self.root, check_archive=lambda path, native: None)

    def test_candidate_receipt_and_payload(self):
        files = self.validate()
        snapshot = self.snapshot
        out = self.root / "candidate.zip"
        write_candidate(out, self.commit, self.tree, self.report, files, snapshot,
                        self.docs, self.provenance, self.portable)
        with zipfile.ZipFile(out) as z:
            manifest = json.loads(z.read("MANIFEST.json"))
            self.assertFalse(manifest["releaseReady"])
            self.assertFalse(manifest["deploymentAllowed"])
            self.assertEqual(manifest["commit"], self.commit)
            self.assertIn(PROVENANCE_NAME, z.namelist())
            self.assertIn(PORTABLE_NAME, z.namelist())
            self.assertIn(PLAN_NAME, z.namelist())
            self.assertIsNone(z.testzip())
        # Catch change made after the original artifact check.
        files["native-server"].write_bytes(b"changed after verification")
        with self.assertRaises(ValueError):
            write_candidate(self.root / "changed.zip", self.commit, self.tree,
                            self.report, files, snapshot, self.docs, self.provenance, self.portable)

    def test_exact_offline_source_and_tamper(self):
        out = self.root / "candidate.zip"
        write_candidate(out, self.commit, self.tree, self.report, self.validate(), self.snapshot,
                        self.docs, self.provenance, self.portable)
        root = unpack_package(out, self.root / "unpacked", self.commit, digest(out))
        provenance = root.parent / PROVENANCE_NAME
        self.assertFalse((root / ".git").exists())
        self.assertEqual(verify_source_checkout(root, provenance, self.commit), self.tree)
        (root / "build").mkdir()
        (root / "build" / "output.txt").write_text("generated", encoding="utf-8")
        self.assertEqual(verify_source_checkout(root, provenance, self.commit, generated=True), self.tree)
        with self.assertRaises(ValueError):
            verify_source_checkout(root, provenance, self.commit)
        (root / "unexpected.java").write_text("extra", encoding="utf-8")
        with self.assertRaises(ValueError):
            verify_source_checkout(root, provenance, self.commit, generated=True)
        (root / "unexpected.java").unlink()
        (root / "fixture.txt").write_bytes(b"tampered")
        with self.assertRaises(ValueError):
            verify_source_checkout(root, provenance, self.commit, generated=True)
        with self.assertRaises(ValueError):
            unpack_package(out, self.root / "another", self.commit, "0" * 64)
        forged = copy.deepcopy(self.provenance)
        forged["files"][0]["blob"] = "0" * 40
        with self.assertRaises(ValueError):
            verify_provenance(forged, self.commit)
        # ZIP contents must match original blob hashes, not just path names.
        tampered = self.root / "tampered-source.zip"
        with zipfile.ZipFile(self.snapshot) as original, zipfile.ZipFile(tampered, "w") as target:
            for info in original.infolist():
                data = original.read(info)
                target.writestr(info, b"tampered bytes" if info.filename.endswith("/fixture.txt") else data)
        with self.assertRaises(ValueError):
            verify_source_archive(tampered, self.provenance, self.commit)
        # Reject duplicate/path traversal archive members before writing to disk.
        unsafe = self.root / "unsafe-source.zip"
        with zipfile.ZipFile(unsafe, "w") as z:
            z.writestr("../outside.txt", "unsafe")
        with self.assertRaises(ValueError):
            verify_source_archive(unsafe, self.provenance, self.commit)

    def test_source_input_is_not_a_build(self):
        source_input = self.root / "TPD-coop-SOURCE-INPUT-fixture.zip"
        write_candidate(source_input, self.commit, self.tree, None, {}, self.snapshot, self.docs,
                        self.provenance, self.portable)
        with zipfile.ZipFile(source_input) as z:
            manifest = verify_package(z, self.commit)
            receipt = json.loads(z.read(SOURCE_INPUT_NAME))
            self.assertEqual(manifest["packageType"], "source-input")
            self.assertFalse(manifest["releaseReady"])
            self.assertFalse(manifest["deploymentAllowed"])
            self.assertFalse(receipt["buildPerformed"])
            self.assertEqual(receipt["artifacts"], [])
            self.assertNotIn("build-report.json", z.namelist())
            self.assertFalse(any(name.startswith("artifacts/") for name in z.namelist()))
        extracted = unpack_package(source_input, self.root / "source-only", self.commit, digest(source_input))
        self.assertEqual(verify_source_checkout(extracted, extracted.parent / PROVENANCE_NAME, self.commit), self.tree)
        with self.assertRaises(ValueError):
            write_candidate(self.root / "with-stale-binaries.zip", self.commit, self.tree,
                            None, self.validate(), self.snapshot, self.docs, self.provenance, self.portable)
        # Even with a consistently rewritten payload hash list, the strict
        # source-input type refuses a bogus artifact or fake build receipt.
        for name, data in (("artifacts/old.apk", b"old candidate binary"),
                           ("build-report.json", b"{}"), ("other.apk", b"hidden old binary")):
            bad = self.root / ("bad-" + name.replace("/", "-") + ".zip")
            with zipfile.ZipFile(source_input) as original, zipfile.ZipFile(bad, "w") as target:
                for info in original.infolist():
                    if info.filename != "MANIFEST.json":
                        target.writestr(info, original.read(info))
                manifest = json.loads(original.read("MANIFEST.json"))
                manifest["files"].append({"path": name, "bytes": len(data),
                                          "sha256": hashlib.sha256(data).hexdigest()})
                target.writestr(name, data)
                target.writestr("MANIFEST.json", json.dumps(manifest))
            with zipfile.ZipFile(bad) as z, self.assertRaises(ValueError):
                verify_package(z, self.commit)

    def test_private_plan_never_deploys(self):
        config = {"sshHost": "ssh.example.invalid", "sshPort": 22001, "sshUser": "operator",
                  "sshIdentityFile": None, "gameHost": "game.example.invalid", "gameExternalPort": 22002,
                  "gameInternalPort": 27182, "seed": 123456789, "hero0": "WARRIOR", "hero1": "MAGE"}
        plan = make_plan(config, self.commit)
        self.assertFalse(plan["releaseReady"])
        self.assertFalse(plan["deploymentAllowed"])
        self.assertIn("StrictHostKeyChecking=yes", plan["sshPreflightArgvAfterApproval"])
        for seat in ("hero0", "hero1"):
            for hero in ("FRIAR", "PRINCESS"):
                class_plan = make_plan(dict(config, **{seat: hero}), self.commit)
                self.assertFalse(class_plan["releaseReady"])
                self.assertFalse(class_plan["deploymentAllowed"])
        for change in ({"sshPort": 0}, {"gameInternalPort": 22}, {"sshUser": "-unsafe"},
                       {"sshHost": "bad host"}, {"rootPassword": "synthetic-secret"}):
            with self.assertRaises(ValueError):
                make_plan(dict(config, **change), self.commit)

    def test_reject_incomplete_or_invalid_reports(self):
        for mutate in (
            lambda r: r.update(commit="c" * 40),
            lambda r: r.update(tree="c" * 40),
            lambda r: r.update(releaseReady=True),
            lambda r: r.update(deploymentAllowed=True),
            lambda r: r.update(status="failed"),
            lambda r: r["steps"].pop(),
            lambda r: r["steps"].append(r["steps"][0]),
            lambda r: r["steps"][0].update(status="failed"),
            lambda r: r["artifacts"][0].update(filename="../outside.apk"),
            lambda r: r["artifacts"][0].update(sha256="0" * 64),
            lambda r: r["artifacts"][0].update(type="native-server"),
        ):
            with self.subTest(mutate=mutate):
                bad = copy.deepcopy(self.report)
                mutate(bad)
                with self.assertRaises(ValueError):
                    self.validate(bad)

    def test_ci_gate_requires_all_actual_checks(self):
        env = {"GITHUB_ACTIONS": "true", "GITHUB_SHA": self.commit,
               "GITHUB_REPOSITORY": "JIUBlE/Transformation-Pixel-Dungeon-Coop",
               "GITHUB_JOB": "candidate-build", "GITHUB_RUN_ID": "123",
               "TPD_COOP_CI_CHECKS": json.dumps({k: "success" for k in CI_CHECKS})}
        self.assertEqual(ci_receipt(self.commit, env)[0], "123")
        for key, value in (("GITHUB_ACTIONS", "false"), ("GITHUB_SHA", "c"*40),
                           ("GITHUB_JOB", "another"), ("TPD_COOP_CI_CHECKS", "{}")):
            with self.subTest(key=key), self.assertRaises(ValueError):
                ci_receipt(self.commit, dict(env, **{key: value}))

    def test_combined_gate_keeps_local_and_ci_requirements_in_sync(self):
        root = Path(__file__).resolve().parents[1]
        work = root / ".github" / "workflows"
        combined = (work / "coop-v80-remote-integration.yml").read_text(encoding="utf-8")
        full = (work / "coop-draft-verification.yml").read_text(encoding="utf-8")
        self.assertIn("workflow_call:", combined)
        self.assertIn("uses: ./.github/workflows/coop-v80-remote-integration.yml", full)
        candidate_needs = re.search(r"(?m)^  candidate-build:\n    needs: \[([^\]]+)\]", full)
        self.assertIsNotNone(candidate_needs)
        self.assertIn("combined-native-integration", candidate_needs[1].split(", "))
        self.assertIn("source-input", candidate_needs[1].split(", "))
        self.assertEqual(set(re.findall(r":core:(runCoop\w+)", combined)), set(COMBINED_NATIVE_TASKS))
        # All independent write/recover/read artifact custody cohorts
        # must remain inside the required combined-native candidate gate.
        # The global parity test alone cannot detect dropping both sides.
        for scope, task in (
            ("artifact-lost-recovery", "runCoopArtifactLostRecoverySmoke"),
            ("cohort-artifact-lost-rebind", "runCoopArtifactLostRebindSmoke"),
            ("packed-artifact-lost-rebind", "runCoopPackedArtifactLostSmoke"),
            ("holy-tome-packed", "runCoopPackedHolyTomeLossSmoke"),
        ):
            self.assertEqual(COMBINED_NATIVE_TASKS.count(task), 1)
            self.assertEqual(combined.count(f'- scope: {scope}\n            tasks: ":core:{task}"'), 1)
            self.assertIn(f"tasks.register('{task}')", (root / "core" / "build.gradle").read_text(encoding="utf-8"))
        # Crown admission is distinct from preselected clone commands, and
        # the original Smoke Bomb native/TCP regression must also remain.
        for task in ("runCoopBaseCloneCrownSmoke","runCoopRogueSmokeBombSmoke",
                     "runCoopShadowCloneSmoke","runCoopProductionProgressionRestoreSmoke"):
            self.assertEqual(COMBINED_NATIVE_TASKS.count(task), 1)
            self.assertIn(":core:"+task, combined)
        self.assertEqual(combined.count('- scope: base-clone-crown\n            tasks: ":core:runCoopBaseCloneCrownSmoke"'), 1)
        self.assertIn("tasks.register('runCoopBaseCloneCrownSmoke')", (root / "core" / "build.gradle").read_text(encoding="utf-8"))
        fixtures = re.findall(r'(?m)^          - scope: ([-\w]+)\n            fixture: "([^"]+)"$', combined)
        self.assertEqual(tuple((scope, tuple(shlex.split(args))) for scope, args in fixtures),
                         SPECIAL_GRAPHICAL_FIXTURES)
        self.assertEqual(dict(STEPS)[COMBINED_NATIVE_STEP], [":core:" + task for task in COMBINED_NATIVE_TASKS])
        self.assertIn(COMBINED_NATIVE_STEP, REQUIRED_STEPS)
        self.assertTrue(SPECIAL_GRAPHICAL_STEPS.issubset(REQUIRED_STEPS))
        for scope in ("normal0","normal1","hardcore0","hardcore1"):
            name="base-clone-crown-"+scope
            self.assertEqual(SPECIAL_GRAPHICAL_FIXTURES.count((name,("--base-clone-crown-fixture",scope))), 1)
            step="native-special-graphics-"+name
            self.assertIn(step, REQUIRED_STEPS)
            missing_crown=copy.deepcopy(self.report)
            missing_crown["steps"]=[s for s in missing_crown["steps"] if s["name"]!=step]
            with self.assertRaises(ValueError):
                self.validate(missing_crown)
        ci_env = re.search(r"(?m)^          TPD_COOP_CI_CHECKS: >-\n            (.+)$", full)
        self.assertIsNotNone(ci_env)
        checks = json.loads(ci_env[1])
        self.assertEqual(set(checks), CI_CHECKS)
        self.assertEqual(checks["source-input"], "${{ needs['source-input'].result }}")
        self.assertEqual(checks["combined-native-integration"],
                         "${{ needs['combined-native-integration'].result }}")
        missing_native = copy.deepcopy(self.report)
        missing_native["steps"] = [step for step in missing_native["steps"]
                                   if step["name"] != COMBINED_NATIVE_STEP]
        with self.assertRaises(ValueError):
            self.validate(missing_native)
        missing_graphics = copy.deepcopy(self.report)
        missing_graphics["steps"] = [step for step in missing_graphics["steps"]
                                     if step["name"] != "native-special-graphics-war-command"]
        with self.assertRaises(ValueError):
            self.validate(missing_graphics)
        checks = {key: "success" for key in CI_CHECKS}
        checks["combined-native-integration"] = "failure"
        env = {"GITHUB_ACTIONS": "true", "GITHUB_SHA": self.commit,
               "GITHUB_REPOSITORY": "JIUBlE/Transformation-Pixel-Dungeon-Coop",
               "GITHUB_JOB": "candidate-build", "GITHUB_RUN_ID": "123",
               "TPD_COOP_CI_CHECKS": json.dumps(checks)}
        with self.assertRaises(ValueError):
            ci_receipt(self.commit, env)

    def test_missing_or_tampered_binary(self):
        f = self.root / self.report["artifacts"][0]["filename"]
        f.write_bytes(b"tampered")
        with self.assertRaises(ValueError):
            self.validate()
        f.unlink()
        with self.assertRaises(ValueError):
            self.validate()


if __name__ == "__main__":
    # Optional real source check is run on the CI checkout below, never by
    # generating or copying untracked files from a user's development tree.
    if len(sys.argv) == 3 and sys.argv[1] == "--source":
        commit = sys.argv[2]
        require_checkout(commit)
        with tempfile.TemporaryDirectory() as directory:
            snapshot = Path(directory) / "source.zip"
            provenance = source_snapshot(commit, snapshot)
            print("PASS full pinned Git source snapshot and original commit/blob/tree provenance, bytes =", snapshot.stat().st_size)
            source = Path(directory) / "source"
            source.mkdir()
            verify_source_archive(snapshot, provenance, commit, source)
            manifest = Path(directory) / PROVENANCE_NAME
            manifest.write_text(json.dumps(provenance, ensure_ascii=False), encoding="utf-8")
            assert verify_source_checkout(source, manifest, commit) == provenance["tree"]
            print("PASS exact offline extraction and source checkout validation (without .git)")
    else:
        unittest.main()
