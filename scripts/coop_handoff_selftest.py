#!/usr/bin/env python3
"""Candidate packaging regression checks, no real service, network or secrets."""
import copy
import json
from pathlib import Path
import sys
import tempfile
import unittest
import zipfile

from coop_make_handoff import (ARTIFACTS, REQUIRED_STEPS, CI_CHECKS, ci_receipt, check_report,
                              digest, source_snapshot, write_candidate, require_checkout)


class CandidatePackageTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.commit, self.tree = "a" * 40, "b" * 40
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
        snapshot = self.root / "source.zip"
        with zipfile.ZipFile(snapshot, "w") as z:
            z.writestr("tpd-source/fixture.txt", "synthetic")
        out = self.root / "candidate.zip"
        write_candidate(out, self.commit, self.tree, self.report, files, snapshot, {})
        with zipfile.ZipFile(out) as z:
            manifest = json.loads(z.read("MANIFEST.json"))
            self.assertFalse(manifest["releaseReady"])
            self.assertFalse(manifest["deploymentAllowed"])
            self.assertEqual(manifest["commit"], self.commit)
            self.assertEqual(len(z.namelist()), 7)
            self.assertIsNone(z.testzip())
        # Catch change made after the original artifact check.
        files["native-server"].write_bytes(b"changed after verification")
        with self.assertRaises(ValueError):
            write_candidate(self.root / "changed.zip", self.commit, self.tree,
                            self.report, files, snapshot, {})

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
            source_snapshot(commit, snapshot)
            print("PASS full pinned Git source snapshot, bytes =", snapshot.stat().st_size)
    else:
        unittest.main()
