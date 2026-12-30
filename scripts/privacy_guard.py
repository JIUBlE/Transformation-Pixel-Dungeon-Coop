"""Reject known private paths and obvious credentials without printing contents."""

import argparse
from pathlib import PurePosixPath
import subprocess
import sys


PRIVATE_NAMES = {
    "admin_console.py", "challenge_analysis.json",
    "cumulative_win_rate_analysis.json", "talent-cloud-admin.service",
    "talent-cloud-snapshot.service", "talent-cloud-snapshot.timer",
    "fetch_cloud_db_readonly.py", "inspect_cloud_rankings.py",
    "create_challenge_excel.mjs", "verify_challenge_excel.mjs",
}
PRIVATE_DIRECTORIES = {
    ".private", "node_modules", "__pycache__", "cloud_data", "cloud_snapshots",
    "deployment_reports", ".codex-artifacts", ".playwright-cli", ".superpowers",
    ".codex-tmp", ".gradle", "output", "build", "__macosx",
}
ENCODING_TEST = (
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/"
    "messages/MessageEncodingRegressionTest.java"
)
# Public co-op fixtures and user-facing documentation explicitly published in this fork.
# Exact-path allowlist only; new files require review. The tracked-content secret
# scan and the private-directory/history rejection remain independent.
PUBLIC_COOP_PATHS = frozenset({
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopLostPackCliGateSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedLandingSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedAscentSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedProductionSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopUnblessedProductionNetworkSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalWondrousWeaponFizzleSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalWondrousReturnSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalWondrousDisguiseSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalUnblessedSmoke.java",
    "scripts/coop_unblessed_graphical_smoke.py",
    "scripts/coop_start_release_server.py",
    "scripts/coop_release_launcher_smoke.py",
    "android/src/coopReleaseProbe/AndroidManifest.xml",
    "android/src/androidTest/java/com/shatteredpixel/shatteredpixeldungeon/android/CoopAndroidProbeMailbox.java",
    "scripts/coop_android_release_probe.py",
    "scripts/coop_pack_accepted_release.py",
    "scripts/coop_pack_accepted_release_selftest.py",
    "scripts/coop_android_owner_acceptance.py",
    ".github/workflows/coop-android-release-diagnostic.yml",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopUnblessedAscentNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopChaosTowerLifecycleSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopConnectionCodeSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopTowerSpecialSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopTowerSpecialNetworkSmoke.java",

    "docs/coop/V80_RECOVERY_CHECKLIST.md",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopDamageGearSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopDamageGearNetworkSmoke.java",
    "docs/coop/DAMAGE_GEAR_REMOTE_PROBE.md",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopTattekiLoadSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopFreemanContractSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopFreemanContractNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopFreerunnerSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopFreerunnerNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopResourceBudgetSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopPotionEconomySmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopDartSearchSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopContainerSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopBuffDetailsSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalBuffSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalRescueSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalRecallSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalFollowSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalBrawlerSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalAnkhSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopSewerHazardsSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopSewerBossSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalSeatSmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalJourneySmoke.java",
    "desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopSoloSaveSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopAscentSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopBlobExtentRegressionTest.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopChainsSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopTalismanSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopArmbandSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopRuntimeMobSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopClericSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopCombatStatsSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopConsumableSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopExoticScrollSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnknownScrollSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopD24IsolatedFixture.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopDM300Smoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopDuelistSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousMetamorphSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousGlyphSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousReturnSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousWeaponSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopCloneMultiplicitySmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopCloneMultiplicityNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousDomainSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousDomainNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopOvergrowthSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopGlyphAuraSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopOvergrowthNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousWeaponNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopNovaReturnCrossSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopNovaReturnEntranceSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousReturnSaveRejectSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousReturnNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousGlyphNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousMetamorphNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopDwarfKingRecoverySmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopEconomyAudit.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopEndgameSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopEquipmentSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopFirstShopSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopGeneratedRunSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopHuntressBossSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopHuntressPersistenceSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopHuntressSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWaterWellSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopMagicFeatherSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopOrdinaryTowerMigrationSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopTattekiEnchantSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopTattekiEnchantNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/mobs/tmobs/CoopObscuraRevivalSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopItemTransferSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopMainlineArrivalSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopMissileFamiliesSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopMissilePersistenceSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopMissileSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopOriginalActorSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopPartyFloorSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopRecallSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopRecoverySyncSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopRescueSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopRogueBossSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopRogueSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopRoomPersistenceSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopTenguSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopTransitionSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWandAreaSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWandSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopYogBossSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/scenes/CoopNativeProjectionSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopChainsNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopTalismanNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopArmbandNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopClericNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopDM300NetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopDuelistNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopDwarfKingNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopEndgameNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopHuntressBossNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopHuntressNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWaterWellNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopLatencySmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopMissileNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopNativeNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopRescueNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopUnknownScrollNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopNativeRestartSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopNativeTlsSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopRogueBossNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopRogueNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopChaliceNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopCapeNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopHourglassNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopHornNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWandBlastNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWandFireNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWandNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWandRegrowthNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWandSupportNetworkSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWireSmoke.java",
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopYogBossNetworkSmoke.java",
    "docs/coop/ACCEPTANCE_MATRIX.md",
    "docs/coop/AGENT_PROMPT.md",
    "docs/coop/ASCENT_DRAFT.md",
    "docs/coop/CI_RECOVERY.md",
    "docs/coop/D25_DRAFT.md",
    "docs/coop/DEPLOYMENT.md",
    "docs/coop/DESIGN.md",
    "docs/coop/ECONOMY.md",
    "docs/coop/ENDGAME_DRAFT.md",
    "docs/coop/FINAL_DELIVERY_CONTRACT.md",
    "docs/coop/LOCAL_BUILD_HANDOFF.md",
    "docs/coop/MULTITURN_AND_VIEW_SYNC.md",
    "docs/coop/JOURNEY_CI_NOTES.md",
    "docs/coop/NATIVE_PROTOCOL.md",
    "docs/coop/NATIVE_SERVER_RUNTIME.md",
    "docs/coop/ORIGINAL_ENGINE_PORT.md",
    "docs/coop/ROOM_PERSISTENCE.md",
    "docs/coop/START_HERE.md",
    "docs/coop/WAND_AUTHORITY.md",
    "server/coop/test_coop_server.py",
})
ROOT_DOCUMENTS = {"AGENTS.md", "README.md", "PRIVACY.md"}
SCRATCH_NAMES = {
    "%tmp", "customkeys.txt", "items_changed_zh.txt", "items_missing_ko.txt",
    "missing.json", "SyncRaidGrassAtlas.java", "RepackFloorSmallIcons.java",
    "CLOUD_SYNC_PROTOCOL.md",
}
SECRET_PATTERN = (
    r"github_pat_[A-Za-z0-9_]{30,}|gh[pousr]_[A-Za-z0-9]{30,}|"
    r"-----BEGIN (RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----|"
    r"^[[:space:]]*ADMIN_ACCOUNTS[[:space:]]*="
)


def forbidden_path(path):
    parts = PurePosixPath(path.replace("\\", "/")).parts
    lowered = tuple(part.lower() for part in parts)
    if not lowered:
        return False
    name = lowered[-1]
    if "/".join(parts) in PUBLIC_COOP_PATHS:
        return False
    if len(parts) == 1 and name.endswith(".md") and parts[0] not in ROOT_DOCUMENTS:
        return True
    if name.endswith((".log", ".tmp", ".temp", ".hprof", ".dmp")):
        return True
    if parts[-1] in SCRATCH_NAMES or name.startswith(("items_changed_", "items_missing_")):
        return True
    if lowered[0].startswith((".tmp", ".gradle-", ".codex-build-")):
        return True
    normalized = "/".join(parts)
    if ("src/test/" in normalized and normalized != ENCODING_TEST
            and not ENCODING_TEST.startswith(normalized + "/")):
        return True
    if lowered[0] in {"scripts", "server"} and name.startswith("test_"):
        return True
    if any(part in PRIVATE_DIRECTORIES for part in lowered):
        return True
    if name in PRIVATE_NAMES or (name.startswith(".env") and name != ".env.example"):
        return True
    if name.endswith((".sqlite", ".sqlite3", ".db", ".pyc", ".pyo", ".jks", ".keystore")):
        return True
    if any(marker in name for marker in (".sqlite3-", ".sqlite-", ".db-")):
        return True
    if lowered[0] in {"docs", "tool", "tools", "pixel-art", ".idea", "tmp", "pw_stage"}:
        return True
    if lowered[0] == "server" and name.startswith(("deploy_", "analyze_")):
        return True
    return "agentmin" in lowered and "training" in lowered and "logs" in lowered


def git(*arguments):
    return subprocess.check_output(["git", "-c", "core.quotePath=false", *arguments])


def scan(revision=None, history=False):
    if history:
        lines = git("rev-list", "--objects", "--all").decode("utf-8", "surrogateescape").splitlines()
        # rev-list --objects also emits tree paths (not only tracked files).
        # Accept an actual tree only when it is an ancestor of a reviewed file;
        # all child blobs still undergo the same exact-path checks.
        public_trees = {parent.as_posix() for path in PUBLIC_COOP_PATHS
                        for parent in PurePosixPath(path).parents}
        paths = []
        for line in lines:
            oid, sep, path = line.partition(" ")
            if not sep:
                continue
            if path in public_trees and git("cat-file", "-t", oid).strip() == b"tree":
                continue
            paths.append(path)
    else:
        arguments = ("ls-tree", "-r", "--name-only", "-z", revision) if revision else ("ls-files", "--cached", "-z")
        paths = git(*arguments).decode("utf-8", "surrogateescape").split("\0")
    violations = sorted({path for path in paths if path and forbidden_path(path)})
    if not history:
        arguments = ["git", "grep", "-l", "-I", "-E"]
        if not revision:
            arguments.append("--cached")
        arguments.extend(["-e", SECRET_PATTERN])
        if revision:
            arguments.append(revision)
        arguments.append("--")
        result = subprocess.run(arguments, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        if result.returncode not in (0, 1):
            raise RuntimeError("Unable to check tracked contents for credentials")
        violations.extend(result.stdout.decode("utf-8", "replace").splitlines())
    return sorted(set(violations))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--index", action="store_true")
    mode.add_argument("--revision")
    mode.add_argument("--history", action="store_true")
    arguments = parser.parse_args()
    try:
        violations = scan(arguments.revision, arguments.history)
    except (subprocess.CalledProcessError, RuntimeError) as error:
        print("Privacy check could not run: " + str(error), file=sys.stderr)
        return 2
    if violations:
        print("Blocked: private paths or credentials are present in Git:", file=sys.stderr)
        for path in violations:
            print("  " + path, file=sys.stderr)
        return 1
    print("Privacy check passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
