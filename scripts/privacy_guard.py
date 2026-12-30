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
    # Reviewed test-only vision fixture: no credentials, addresses or user data.
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopVisionFixture.java",
    # Reviewed isolated CLI fixture: temporary room, loopback and newly generated tokens.
    "core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopLostPackCliGateSmoke.java",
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
# Historical-only fixture objects classified in public diagnostic run 52721745767.
# Exact path AND immutable blob: changed or reintroduced current files stay blocked.
# Recheck the same test content against the classifier before accepting a historical object.
HISTORICAL_FIXTURE_BLOBS = frozenset({
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopCloneMultiplicitySmoke.java", "402e41197e372e4bc0d917a10982df00717dcf25"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopGlyphAuraSmoke.java", "b13d8c8f7263168b345bf056a80e7a56e30ad725"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopNovaReturnCrossSmoke.java", "0ca90a47814e564cc1d2ea6d98c7172e59ee6b45"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopNovaReturnEntranceSmoke.java", "29da5e30d01bde5dd0eae1401b9a180eccc5d96d"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopOvergrowthSmoke.java", "79e9fad11853558658709c6362b29146b84b3907"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedAscentSmoke.java", "3da6fe8bcaf29d28f45935ffbeac534754206824"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedAscentSmoke.java", "e235df69dcb026928066cbbfd379cdf27b2a2140"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedLandingSmoke.java", "226e8c63aad0669377cc960c28cd6b1c3f12ff4d"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedProductionSmoke.java", "722c896096e904b8c6d8ea3a85a89fdae4054689"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedProductionSmoke.java", "8737f0cff4d3bbc017a5c69516b0f5f65664a66c"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopUnblessedProductionSmoke.java", "a4260850c4adde7ca241b0a02821df44cc4f066d"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousDomainSmoke.java", "59bfb8e532e72817a2c3414a55de483a4aabc1f9"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousDomainSmoke.java", "9ec36b73d604cd3da434c3bb6bc5c8b963a44b2f"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousGlyphSmoke.java", "3902c23409e31430788a2f787191c8e427a64caa"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousMetamorphSmoke.java", "87ad22de6863be0397811b1d2ac2322179beded4"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousReturnSaveRejectSmoke.java", "4cc0101b00c4fd97034268e2630b9d60c26bd6b0"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousReturnSaveRejectSmoke.java", "ad0f01d7266fd1e75e0a1464360b79866f2cf870"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousReturnSmoke.java", "41e6cb1dcea32a9ef437d202358806fc29756c20"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/actors/CoopWondrousWeaponSmoke.java", "d52d68ba40607652f53c5a7124cae020e817e6b7"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopCloneMultiplicityNetworkSmoke.java", "849bf7fc6e56f44a9037b3cd92b953a8e7866453"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopOvergrowthNetworkSmoke.java", "ed24aa40525a21cd2a291b4a6a03f456d1e882a5"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopUnblessedAscentNetworkSmoke.java", "bb16b1773b8e205386088714ab0a64848d5584fe"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopUnblessedProductionNetworkSmoke.java", "4f1675afc2fec33fd892b6a6a3748b8b79c22d9c"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousDomainNetworkSmoke.java", "5cce99a4effae4b00c6e90796c42e84b15b4940d"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousDomainNetworkSmoke.java", "f1a15a5dc22041b3dafdef72a70c88385094879f"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousGlyphNetworkSmoke.java", "4ad188a0104b7c5f0ae6ac6e3c3bc925efff9a08"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousMetamorphNetworkSmoke.java", "0775bf1073b2874858a48ddfbdd269e5775b38b5"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousReturnNetworkSmoke.java", "83a6fcf209a5bb3eb48b26d211f9f00ddfec7e0f"),
    ("core/src/test/java/com/shatteredpixel/shatteredpixeldungeon/services/coop/CoopWondrousWeaponNetworkSmoke.java", "4dc7663f85cf3d3cd3a3ef775f8fd299a06784e5"),
    ("desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalUnblessedSmoke.java", "8bb708e7361d8f7bb33c7011e8d4c7c1710d4333"),
    ("desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalWondrousDisguiseSmoke.java", "c1e0f2c7c0c755a6a5fee8cf8a1f5c3890a1eeac"),
    ("desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalWondrousReturnSmoke.java", "8b5ece232411872a46ac15f087ce5d88b1aa62c4"),
    ("desktop/src/test/java/com/shatteredpixel/shatteredpixeldungeon/desktop/CoopGraphicalWondrousWeaponFizzleSmoke.java", "0d7ab49c88f69cacf32da0f07e0e5d78efa06a52"),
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


def reviewed_history_fixture(path, oid):
    if (path, oid) not in HISTORICAL_FIXTURE_BLOBS:
        return False
    sys.dont_write_bytecode = True
    from coop_history_fixture_audit import classify
    if git("cat-file", "-t", oid).strip() != b"blob":
        return False
    if int(git("cat-file", "-s", oid)) > 2*1024*1024:
        return False
    return not classify(path, git("cat-file", "blob", oid))


# Two exact, reviewed, credential-free historical design-note versions.
# Neither admits a docs path into the current tracked tree nor endorses the
# historical note as the current gameplay/implementation contract.
HISTORICAL_DESIGN_NOTES = {
    ("docs/coop-fractional-action-ledger.md", "26c752b9107d0d84e756a738c0f547e3899c4f68"):
        (1517, "2fbd9273476b4ed369822b03952aa24ba827f740637cfba175db80efd539113b"),
    ("docs/coop-fractional-action-ledger.md", "8164533e6c812f995fc4e240cbce5d6ea9bfd130"):
        (2538, "da8cb7226a9765a890e2da24d5a559d2358fafd2235d5eb2cd891417f0241ab4"),
}


def reviewed_history_design_note(path, oid):
    expected = HISTORICAL_DESIGN_NOTES.get((path, oid))
    if expected is None:
        return False
    if git("cat-file", "-t", oid).strip() != b"blob":
        return False
    if int(git("cat-file", "-s", oid)) != expected[0]:
        return False
    import hashlib
    return hashlib.sha256(git("cat-file", "blob", oid)).hexdigest() == expected[1]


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
            if reviewed_history_fixture(path, oid) or reviewed_history_design_note(path, oid):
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
