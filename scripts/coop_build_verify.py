#!/usr/bin/env python3
"""Build the pinned native co-op checkout; NEVER deploy or certify gameplay."""
from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import socket
import shutil
import subprocess
import sys
import tempfile
import time
import zipfile

ROOT = Path(__file__).resolve().parents[1]
NETWORK_TASKS = [
    "runCoopNativeNetworkSmoke", "runCoopConnectionCodeSmoke", "runCoopNativeTlsSmoke", "runCoopLatencySmoke",
    "runCoopNativeProjectionSmoke", "runCoopNativeRestartSmoke",
    "runCoopWandNetworkSmoke", "runCoopWandSupportNetworkSmoke",
    "runCoopWandFireNetworkSmoke", "runCoopWandCursedNetworkSmoke",
    "runCoopWandBlastNetworkSmoke", "runCoopWandRegrowthNetworkSmoke",
    "runCoopHuntressNetworkSmoke", "runCoopRogueNetworkSmoke",
    "runCoopMissileNetworkSmoke", "runCoopChainsNetworkSmoke", "runCoopBeaconNetworkSmoke", "runCoopKeyNetworkSmoke", "runCoopFriendlyFireNetworkSmoke", "runCoopAlchemyNetworkSmoke", "runCoopAdvancedAlchemyNetworkSmoke", "runCoopToolkitNetworkSmoke", "runCoopTalismanNetworkSmoke", "runCoopEyeNetworkSmoke", "runCoopArmbandNetworkSmoke", "runCoopArmbandShopNetworkSmoke", "runCoopDuelistNetworkSmoke", "runCoopClericNetworkSmoke", "runCoopRogueBossNetworkSmoke", "runCoopDM300NetworkSmoke", "runCoopHuntressBossNetworkSmoke", "runCoopDwarfKingNetworkSmoke",
]
GAMEPLAY_TASKS = [
    "runCoopCoreSmoke", "runCoopRoomPersistenceSmoke", "runCoopResourceBudgetSmoke", "runCoopDartSearchSmoke", "runCoopContainerSmoke", "runCoopWandSmoke",
    "runCoopWandAreaSmoke", "runCoopHuntressSmoke", "runCoopRogueSmoke",
    "runCoopMissileSmoke", "runCoopDuelistSmoke", "runCoopClericSmoke", "runCoopTenguSmoke", "runCoopRogueBossSmoke", "runCoopDM300Smoke", "runCoopHuntressBossSmoke", "runCoopDwarfKingRecoverySmoke",
]
# The standalone local verifier must exercise the same targeted tasks as the
# reusable combined CI. Keep the older native regression lists above intact.
# Gradle de-duplicates task dependencies within this invocation.
COMBINED_NATIVE_TASKS = (
    "runCoopDamageGearSmoke", "runCoopDM400GasSmoke", "runCoopNinjaCloudSmoke",
    "runCoopNinjaProductionPathSmoke", "runCoopNinjaProductionNetworkSmoke",
    "runCoopNaturesPowerSmoke", "runCoopBattlemageAttributionSmoke", "runCoopRogueSmokeBombSmoke",
    "runCoopFeintSmoke", "runCoopSpectralBladesSmoke", "runCoopChampionSmoke",
    "runCoopExtraFractionalClockSmoke", "runCoopExplorationPhaseSmoke", "runCoopDeathMarkSmoke",
    "runCoopChampionShortcutSmoke", "runCoopNativeProjectionSmoke", "runCoopHourglassNetworkSmoke",
    "runCoopColdWarProtectionSmoke", "runCoopNativeWarEntrySmoke", "runCoopShadowCloneSmoke",
    "runCoopShadowCloneGearSmoke", "runCoopCloneMultiplicitySmoke", "runCoopShadowCloneMoreGearSmoke", "runCoopChallengeSmoke",
    "runCoopElementalStrikeSmoke", "runCoopSpiritHawkSmoke", "runCoopDM400AdmissionSmoke",
    "runCoopDM400OtherArmorSmoke", "runCoopShadowCloneThirdGearSmoke", "runCoopShadowCloneOrdinaryGearSmoke",
    "runCoopShadowClonePositiveFinishSmoke", "runCoopShadowCloneCurseSmoke", "runCoopShadowCloneAreaCurseSmoke",
    "runCoopElementalFlameSmoke", "runCoopElementalIceSmoke", "runCoopElementalDotSmoke",
    "runCoopFrozenBottleSmoke", "runCoopWaterskinSmoke", "runCoopWaterWellSmoke",
    "runCoopExpandedPackFrameSmoke", "runCoopWarWireSmoke", "runCoopShadowCloneDisplacementSmoke",
    "runCoopShadowCloneCommandSmoke", "runCoopElementalPhysicalSmoke", "runCoopElementalBloomSmoke",
    "runCoopElementalBasicCurseSmoke",
    "runCoopAnkhSmoke", "runCoopTowerConstructionSmoke", "runCoopObscuraRevivalSmoke",
    "runCoopMagicFeatherSmoke", "runCoopTattekiEnchantSmoke", "runCoopConnectionCodeSmoke",
    "runCoopElementalFatalSmoke", "runCoopShadowCloneBurstCurseSmoke", "runCoopOrdinaryTowerMigrationSmoke",
    "runCoopLostPackSmoke", "runCoopKeptItemsSmoke", "runCoopUnblessedSmoke", "runCoopUnblessedCustodySmoke", "runCoopUnblessedArenaSmoke", "runCoopLostPackCliGateSmoke", "runCoopUnblessedPrisonSmoke", "runCoopUnblessedCavesSmoke", "runCoopUnblessedCitySmoke", "runCoopUnblessedLandingSmoke", "runCoopUnblessedHallsSmoke", "runCoopUnblessedAscentSmoke", "runCoopUnblessedProductionSmoke", "runCoopProductionProgressionRestoreSmoke", "runCoopShurikenLossSmoke",
    "runCoopArtifactLostRecoverySmoke", "runCoopArtifactLostRebindSmoke", "runCoopPackedArtifactLostSmoke", "runCoopPackedHolyTomeLossSmoke",
    "runCoopElementalLootSmoke", "runCoopElementalWitnessSmoke", "runCoopElementalExplosiveSmoke", "runCoopElementalDisplacementSmoke", "runCoopElementalSweepingSmoke", "runCoopElementalElasticSmoke", "runCoopElementalPressureSmoke", "runCoopElementalUnstablePoolSmoke", "runCoopElementalWondrousAreaSmoke", "runCoopElementalWondrousPoolAuditSmoke", "runCoopElementalWondrousImpactSmoke", "runCoopElementalWondrousTemperatureSmoke", "runCoopElementalWondrousIdentitySmoke", "runCoopElementalWondrousSpawnSmoke", "runCoopElementalWondrousEquipmentSmoke", "runCoopElementalWondrousSelfSmoke", "runCoopElementalWondrousForestSmoke", "runCoopElementalWondrousSinkSmoke", "runCoopElementalWondrousGoldenSmoke", "runCoopElementalWondrousGravitySmoke", "runCoopWondrousGravityResumeSmoke", "runCoopWondrousGlyphSmoke", "runCoopElementalWondrousNovaSmoke", "runCoopWondrousMetamorphSmoke", "runCoopWondrousReturnSmoke", "runCoopWondrousWeaponSmoke", "runCoopWondrousDomainSmoke", "runCoopWondrousTransferSmoke", "runCoopWondrousPlacementSmoke", "runCoopPhysicalGlyphSmoke", "runCoopTowerSpecialSmoke", "runCoopChaosTowerLifecycleSmoke", "runCoopTowerPotionCustodySmoke", "runCoopTowerFuryBurnFreezeSmoke", "runCoopTowerFuryPuritySmoke", "runCoopTowerFuryGasSmoke",
    "runCoopVisionModeSmoke", "runCoopKnowledgeModeSmoke",
)
SPECIAL_GRAPHICAL_FIXTURES = (
    ("war-command", ("--war-fixture",)),
    ("war-return-seat0", ("--war-escrow-fixture", "seat0")),
    ("war-return-seat1", ("--war-escrow-fixture", "seat1")),
    ("clone-seat0", ("--shadow-command-fixture", "seat0")),
    ("clone-seat1", ("--shadow-command-fixture", "seat1")),
    ("ninja-starter-normal0", ("--ninja-starter-fixture", "normal0")),
    ("ninja-starter-normal1", ("--ninja-starter-fixture", "normal1")),
    ("ninja-starter-hardcore0", ("--ninja-starter-fixture", "hardcore0")),
    ("ninja-starter-hardcore1", ("--ninja-starter-fixture", "hardcore1")),
    ("vision-mode-normal0", ("--vision-mode-fixture", "normal0")),
    ("vision-mode-normal1", ("--vision-mode-fixture", "normal1")),
    ("vision-mode-hardcore0", ("--vision-mode-fixture", "hardcore0")),
    ("vision-mode-hardcore1", ("--vision-mode-fixture", "hardcore1")),
    ("wondrous-weapon-fizzle-seat0", ("--wondrous-weapon-fizzle-fixture", "seat0")),
    ("wondrous-weapon-fizzle-seat1", ("--wondrous-weapon-fizzle-fixture", "seat1")),
    ("wondrous-return-accept-seat0", ("--wondrous-return-fixture", "accept0")),
    ("wondrous-return-accept-seat1", ("--wondrous-return-fixture", "accept1")),
    ("wondrous-return-peer-decline-seat0", ("--wondrous-return-fixture", "peer-decline0")),
    ("wondrous-return-peer-decline-seat1", ("--wondrous-return-fixture", "peer-decline1")),
    ("wondrous-return-owner-decline-seat0", ("--wondrous-return-fixture", "owner-decline0")),
    ("wondrous-return-owner-decline-seat1", ("--wondrous-return-fixture", "owner-decline1")),
    ("wondrous-disguise-seat0", ("--wondrous-disguise-fixture", "seat0")),
    ("wondrous-disguise-seat1", ("--wondrous-disguise-fixture", "seat1")),
    ("unblessed-seat0", ("--unblessed-fixture", "seat0")),
    ("unblessed-seat1", ("--unblessed-fixture", "seat1")),
    ("hawk-seat0", ("--hawk-fixture", "seat0")),
    ("hawk-seat1", ("--hawk-fixture", "seat1")),
    ("ankh-seat0", ("--ankh-fixture", "seat0")),
    ("ankh-seat1", ("--ankh-fixture", "seat1")),
    ("champion-seat0", ("--champion-fixture", "seat0")),
    ("champion-seat1", ("--champion-fixture", "seat1")),
)
COMBINED_NATIVE_STEP = "combined-native-special-regressions"
SPECIAL_GRAPHICAL_STEPS = {
    "native-special-graphics-" + scope for scope, _ in SPECIAL_GRAPHICAL_FIXTURES
}
STEPS = [
    ("gradle-version", ["--version"]),
    ("message-encoding", [":core:verifyMessageEncoding", ":core:test", "--tests", "*MessageEncodingRegressionTest"]),
    ("core-tests", [":core:test"]),
    ("native-gameplay", [":core:" + task for task in GAMEPLAY_TASKS]),
    ("native-network", [":core:" + task for task in NETWORK_TASKS]),
    ("assisted-full-dungeon", [":core:runCoopAssistedEndToEndSmoke"]),
    ("native-friar-admission", [":core:runCoopFriarAdmissionSmoke", ":core:runCoopFriarTerminalSmoke"]),
    ("native-princess-admission", [":core:runCoopPrincessAdmissionSmoke"]),
    (COMBINED_NATIVE_STEP, [":core:" + task for task in COMBINED_NATIVE_TASKS]),
    ("build-artifacts", [":android:assembleDebug", ":desktop:debugJar", ":core:coopNativeServerDist"]),
]


def git(*args: str) -> str:
    return subprocess.check_output(["git", *args], cwd=ROOT).decode("utf-8").strip()


def digest(file: Path) -> str:
    with file.open("rb") as f:
        h = hashlib.sha256()
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def one(pattern: str) -> Path:
    files = sorted(p for p in ROOT.glob(pattern) if p.is_file())
    if len(files) != 1:
        raise RuntimeError(f"Expected exactly one output for {pattern}; found {len(files)}. Use a clean dedicated checkout.")
    return files[0]


def verify_archive(path: Path, native: bool) -> None:
    with zipfile.ZipFile(path) as archive:
        if archive.testzip() is not None:
            raise RuntimeError(f"Corrupt archive: {path.name}")
        names = set(archive.namelist())
        if native:
            library = [n for n in names if n.startswith("lib/") and n.endswith(".jar")]
            if not library or "LICENSE.txt" not in names or not any(n.startswith("assets/messages/") for n in names):
                raise RuntimeError("Native distribution missing runtime jars, license, or resources.")
            main = "com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopNativeServer.class"
            found = 0
            for n in library:
                # Inspect the nested jars rather than accepting a ZIP with arbitrary files.
                import io
                with zipfile.ZipFile(io.BytesIO(archive.read(n))) as jar:
                    found += int(main in jar.namelist())
            if found != 1:
                raise RuntimeError("Native distribution must contain exactly one authority entry point.")
            if any(n.startswith(("room/", "assets/music/", "assets/sounds/")) or n.lower().endswith((".p12", ".pem", ".key", ".jks", ".pfx", ".keystore")) for n in names):
                raise RuntimeError("Server archive contains a room, audio, or private key.")
        elif path.suffix == ".apk":
            if "AndroidManifest.xml" not in names or "classes.dex" not in names:
                raise RuntimeError("Invalid APK structure.")
        elif "com/shatteredpixel/shatteredpixeldungeon/desktop/DesktopLauncher.class" not in names:
            raise RuntimeError("Desktop launcher is missing.")



def native_protocol_version() -> int:
    # Match the pinned, built checkout. Never silently negotiate an older protocol.
    source = ROOT / "core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopNativeProtocol.java"
    match = re.search(r"\bpublic\s+static\s+final\s+int\s+VERSION\s*=\s*(\d+)\s*;", source.read_text(encoding="utf-8"))
    if not match or not 1 <= int(match[1]) <= 100:
        raise RuntimeError("Cannot determine native protocol version from pinned source.")
    return int(match[1])


def probe_distribution(path: Path, java: str, environment: dict[str, str], log_path: Path) -> None:
    """Run the actual standalone ZIP in disposable storage on an OS-assigned loopback port."""
    protocol = native_protocol_version()
    with tempfile.TemporaryDirectory(prefix="tpd-native-dist-") as tmp:
        root = Path(tmp)
        with zipfile.ZipFile(path) as archive:
            # Refuse absolute/traversal entries before extraction.
            for info in archive.infolist():
                target = (root / info.filename).resolve()
                if not target.is_relative_to(root.resolve()):
                    raise RuntimeError("Unsafe server archive entry")
            archive.extractall(root)
        token0, token1 = secrets.token_hex(32), secrets.token_hex(32)
        env = dict(environment, TPD_NATIVE_SLOT0_TOKEN=token0, TPD_NATIVE_SLOT1_TOKEN=token1)
        command = [java, "-cp", "lib/*",
                   "com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer",
                   "assets", "room", "0", "123456789", "WARRIOR", "MAGE"]
        # Do not pass tokens as command-line arguments or print environment.
        with log_path.open("wb") as log:
            child = subprocess.Popen(command, cwd=root, env=env, stdout=log, stderr=subprocess.STDOUT)
            try:
                deadline = time.monotonic() + 45
                port = None
                while time.monotonic() < deadline:
                    if child.poll() is not None:
                        raise RuntimeError("Standalone authority stopped during initialization")
                    match = re.search(rb"native authority listening on 127\.0\.0\.1:(\d+) \(loopback plaintext\)", log_path.read_bytes())
                    if match:
                        port = int(match[1])
                        break
                    time.sleep(0.1)
                if port is None or not 0 < port <= 65535:
                    raise RuntimeError("Standalone authority did not report its local test port")
                with socket.create_connection(("127.0.0.1", port), timeout=10) as a, \
                        socket.create_connection(("127.0.0.1", port), timeout=10) as b:
                    a.settimeout(10)
                    b.settimeout(10)
                    with a.makefile("rb") as fa, b.makefile("rb") as fb:
                        def hello(sock, slot, token):
                            sock.sendall((json.dumps({"type": "hello", "protocol": protocol, "slot": slot, "token": token}) + "\n").encode("utf-8"))
                        def active_frame(incoming, slot):
                            welcomed = False
                            for _ in range(32):
                                line = incoming.readline(1024 * 1024 + 1)
                                if not line or len(line) > 1024 * 1024 or not line.endswith(b"\n"):
                                    raise RuntimeError("Standalone native authority sent invalid frame")
                                packet = json.loads(line)
                                if packet["type"] == "welcome":
                                    if packet["slot"] != slot or packet["protocol"] != protocol:
                                        raise RuntimeError("Incorrect authority welcome")
                                    welcomed = True
                                if packet["type"] == "snapshot" and not packet["paused"]:
                                    if not welcomed or packet["slot"] != slot or packet["depth"] != 1:
                                        raise RuntimeError("Incorrect standalone room projection")
                                    return packet
                            raise RuntimeError("No active dual-client projection from distribution")
                        hello(a, 0, token0)
                        hello(b, 1, token1)
                        frame0, frame1 = active_frame(fa, 0), active_frame(fb, 1)
                        if frame0["stream"] != frame1["stream"] or frame0["terrain"] != frame1["terrain"]:
                            raise RuntimeError("Standalone clients do not see the same dungeon")
            finally:
                child.terminate()
                try:
                    child.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    child.kill()
                    child.wait()

def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--commit", required=True, help="Exact 40-character published Git commit")
    parser.add_argument("--probe-native-archive", type=Path, help="Only verify and probe a prebuilt native ZIP on loopback")
    parser.add_argument("--snapshot-provenance", type=Path,
                        help="Verify extracted exact source snapshot against original Git objects (no Git required)")
    parser.add_argument("--graphics", action="store_true", help="Also run real desktop co-op and original solo graphical smokes (requires a display)")
    args = parser.parse_args()
    if args.graphics and args.probe_native_archive is not None:
        parser.error("--graphics requires the full local build, not probe-only mode")
    expected = args.commit.lower()
    if not re.fullmatch(r"[a-f0-9]{40}", expected):
        parser.error("--commit must be an exact Git SHA, not a moving branch")
    if args.snapshot_provenance:
        sys.dont_write_bytecode = True
        from coop_portable_handoff import verify_source_checkout
        manifest = args.snapshot_provenance.resolve(strict=True)
        actual = expected
        tree = verify_source_checkout(ROOT, manifest, actual)
        def verify_pinned_source():
            if verify_source_checkout(ROOT, manifest, actual, generated=True) != tree:
                raise RuntimeError("Source tree changed during build")
    else:
        actual = git("rev-parse", "HEAD")
        tree = git("rev-parse", "HEAD^{tree}")
        if actual != expected:
            parser.error("HEAD differs from requested commit; use the pinned source checkout")
        if git("status", "--porcelain", "--untracked-files=normal"):
            parser.error("The checkout is not clean. Use a separate, clean worktree; do not discard existing changes.")
        def verify_pinned_source():
            if git("rev-parse", "HEAD") != actual or git("status", "--porcelain", "--untracked-files=normal"):
                raise RuntimeError("Source changed during the build; discard this candidate.")
    run_id = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%dT%H%M%S%fZ")
    out = ROOT / "build" / "coop-handoff" / f"{actual[:12]}-{run_id}"
    out.mkdir(parents=True, exist_ok=False)
    report = {
        "schema": 1, "commit": actual, "tree": tree,
        "sourceMode": "verified-offline-tree" if args.snapshot_provenance else "git-checkout",
        "startedUtc": dt.datetime.now(dt.timezone.utc).isoformat(),
        "status": "running", "releaseReady": False, "deploymentAllowed": False,
        "manualAcceptance": "Not performed: real desktop UI, assisted full functional acceptance, and physical Android compatibility.",
        "steps": [], "artifacts": [],
    }
    report_path = out / "build-report.json"

    def save() -> None:
        temporary = report_path.with_suffix(".tmp")
        temporary.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        temporary.replace(report_path)

    def execute(name: str, command: list[str], *, required_capture: Path | None = None) -> None:
        entry = {"name": name, "log": name + ".log", "status": "running"}
        report["steps"].append(entry)
        save()
        print(f"== {name} ==", flush=True)
        with (out / entry["log"]).open("wb") as log:
            process = subprocess.Popen(command, cwd=ROOT, env=environment, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
            assert process.stdout is not None
            try:
                for line in process.stdout:
                    log.write(line)
                    # Keep the original bytes in the log. Display decoding tolerates legacy Gradle output.
                    sys.stdout.write(line.decode("utf-8", errors="replace"))
                    sys.stdout.flush()
                rc = process.wait()
            except BaseException:
                process.terminate()
                process.wait()
                raise
        missing_capture = rc == 0 and required_capture is not None and not any(
            image.is_file() and image.stat().st_size > 0 for image in required_capture.glob("game-*.png")
        )
        entry.update(status="passed" if rc == 0 and not missing_capture else "failed", returncode=rc)
        if missing_capture:
            entry["failure"] = "No captured gameplay evidence"
        save()
        if rc:
            raise RuntimeError(f"{name} failed (exit {rc}); see {entry['log']}.")
        if missing_capture:
            raise RuntimeError(f"{name} produced no captured gameplay evidence")

    # Build/test only. Do not inherit native production credentials or TLS/bind variables.
    environment = {key: value for key, value in os.environ.items() if not key.startswith("TPD_NATIVE_")}
    java = Path(environment["JAVA_HOME"]) / "bin" / ("java.exe" if os.name == "nt" else "java") if environment.get("JAVA_HOME") else shutil.which("java")
    wrapper = ["cmd.exe", "/d", "/c", "gradlew.bat"] if os.name == "nt" else ["bash", "./gradlew"]
    save()
    try:
        if not java:
            raise RuntimeError("Java 17 not found; configure JAVA_HOME.")
        execute("java-version", [str(java), "-version"])
        if args.probe_native_archive is not None:
            archive = args.probe_native_archive.resolve(strict=True)
            verify_archive(archive, True)
            entry = {"name": "standalone-native-probe", "log": "standalone-native-probe.log", "status": "running"}
            report["steps"].append(entry)
            save()
            try:
                probe_distribution(archive, str(java), environment, out / entry["log"])
            except BaseException:
                entry["status"] = "failed"
                raise
            entry["status"] = "passed"
            report["artifacts"].append({"type": "native-server", "filename": archive.name, "bytes": archive.stat().st_size, "sha256": digest(archive)})
            report["status"] = "standalone-loopback-passed-not-release"
            print("PASS standalone native ZIP, pinned protocol, two loopback clients; NO deployment.")
            return 0
        for name, arguments in STEPS:
            # --version is a separate invocation; all actual tasks run without skipping tests.
            extra = [] if name == "gradle-version" else ["--no-problems-report", "--console=plain", "--rerun-tasks"]
            execute(name, wrapper + arguments + extra)
            if name == "native-network":
                room = out / "fixture-d24"
                execute("native-d20-to-d24", wrapper + [":core:runCoopD24NativeRecovery", "-PcoopD24Room=" + str(room)] + extra)
                execute("native-late-game", wrapper + [":core:runCoopYogBossDraftSmoke", ":core:runCoopEndgameDraftSmoke", ":core:runCoopAscentDraftSmoke", "-PcoopD24Room=" + str(room)] + extra)
        verify_pinned_source()
        paths = [
            ("android-debug", one("android/build/outputs/apk/debug/*.apk")),
            ("desktop-debug", one("desktop/build/libs/*-debug.jar")),
            ("native-server", one("core/build/distributions/tpd-coop-native-*.zip")),
        ]
        for kind, src in paths:
            verify_archive(src, kind == "native-server")
        probe_entry = {"name": "standalone-native-probe", "log": "standalone-native-probe.log", "status": "running"}
        report["steps"].append(probe_entry)
        save()
        try:
            probe_distribution(paths[-1][1], str(java), environment, out / probe_entry["log"])
        except BaseException:
            probe_entry["status"] = "failed"
            raise
        probe_entry["status"] = "passed"
        save()
        if args.graphics:
            execute("graphical-runtime-classpath", wrapper + [":desktop:writeCoopGraphicsClasspath", "--no-problems-report", "--console=plain"])
            cp = ROOT / "desktop" / "build" / "coop-graphics" / "classpath.txt"
            execute("two-real-desktop-clients", [sys.executable, str(ROOT / "scripts" / "coop_graphical_smoke.py"), "--server", str(paths[-1][1]), "--classpath", str(cp)])
            for initiator in ("seat0","seat1"):
                execute("native-friendly-fire-"+initiator, [sys.executable, str(ROOT / "scripts" / "coop_graphical_smoke.py"), "--friendly-fire-fixture", initiator, "--server", str(paths[-1][1]), "--classpath", str(cp)])
            for fixture in ("seat0","seat1","toolkit0","toolkit1"):
                execute("native-alchemy-"+fixture, [sys.executable, str(ROOT / "scripts" / "coop_graphical_smoke.py"), "--alchemy-fixture", fixture, "--server", str(paths[-1][1]), "--classpath", str(cp)])
            for seat in ("seat0","seat1"):
                execute("native-friar-"+seat, [sys.executable, str(ROOT / "scripts" / "coop_graphical_smoke.py"), "--friar-fixture", seat, "--server", str(paths[-1][1]), "--classpath", str(cp)])
            for seat in ("seat0","seat1"):
                execute("native-princess-"+seat, [sys.executable, str(ROOT / "scripts" / "coop_graphical_smoke.py"), "--princess-fixture", seat, "--server", str(paths[-1][1]), "--classpath", str(cp)])
            for scope, fixture_args in SPECIAL_GRAPHICAL_FIXTURES:
                step_name = "native-special-graphics-" + scope
                screenshots = out / "screenshots" / scope
                execute(step_name, [sys.executable, str(ROOT / "scripts" / "coop_graphical_smoke.py"),
                    "--server", str(paths[-1][1]), "--classpath", str(cp), *fixture_args,
                    "--screenshots", str(screenshots)], required_capture=screenshots)
            execute("native-solo-graphical-save", [sys.executable, str(ROOT / "scripts" / "coop_solo_graphical_smoke.py"), "--classpath", str(cp)])
            report["manualAcceptance"] = "Scripted D1 co-op GL, assisted generated D1-to-D26/return functional suite, controlled native-special graphical fixtures and original solo save/reload passed; persistent-owner-signed paired Android acceptance and remaining functional compatibility still need verification; physical phone compatibility is separately reported and not claimed. Natural unassisted journey is optional stress evidence."
            save()
        verify_pinned_source()
        for kind, src in paths:
            dst = out / src.name
            shutil.copyfile(src, dst)
            report["artifacts"].append({"type": kind, "filename": dst.name, "bytes": dst.stat().st_size, "sha256": digest(dst)})
        report["status"] = "automated-build-passed-awaiting-manual-acceptance"
        print("Automated build passed; REAL two-client acceptance is still required. NO VPS deployment authorized.")
        return 0
    except (Exception, KeyboardInterrupt) as exc:
        report["status"] = "failed"
        report["failure"] = str(exc)
        print(f"Build stopped: {exc}", file=sys.stderr)
        return 1
    finally:
        report["finishedUtc"] = dt.datetime.now(dt.timezone.utc).isoformat()
        save()
        print(f"Report: {report_path}")


if __name__ == "__main__":
    sys.exit(main())
