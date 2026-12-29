# v80 fractional time, champion and cold-control integration candidate (not a release)

The source of truth for admission is the checked production code and the exact GitHub Actions workflow result. This checkpoint combines separately verified branches; do not distribute a new client/server until this commit passes the combined and full regression workflows.

## Original actor timing

- Fractional timing: [isolated run 52627583772](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52627583772), commit 9a016a338915370b1128b80685022d04dbc11e85. Native 0.25 attacks/moves, heavy armor 1.44, thrown cursed missile 1.1892121, food 1.5; two real clients and fresh JVM.
- Safe exploration: when both players actually submit ordinary exploration actions, align to the later native actor timestamp, without rounding or granting actions. A single action, personal standby, instant menu action, or an interrupted pair must not consume the other player's debt. In combat, retain real fractional speed; +12 haste fixture demonstrated 8–9 genuine movement actions per peer turn. Exact fractional actor debt is persisted.

## Champion and cold control

- [Champion run 52628435896](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52628435896), f4f52cafc1794af9bf2b60707eb392e331478ad0: physical main/offhand, one shared native charger, actual zero-time swap; native fixed talent set, eight audited skill families, dual TCP and fresh JVM. Protocol advances to 75; upgrade both clients and server together. Other weapon variants and alternative talents remain closed. Separate convenient ActionIndicator integration not yet included.
- [Cold control run 52627480946](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52627480946), 843acb2150a507ab580165bde09c732b82921d6e: real lethal downed bodies, actual freezing/snap-freeze, terrain/items, and fresh-process protection. Do not grant cold crowd-control/inventory mutation to protected bodies.
- [Controlled WarCommander protection run 52629220039](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52629220039), c4dda3f8fa6047a670985347aa75d4db7f47924f: real generated Tower, native commander/controller preparation and protection lease using a fixture Host. Native headless Tower seal still has GUI dependency; the Tower branch is NOT admitted by this test.

## Old regression failures and fixture repair

The preceding combination 5bc950f failed two assertion tests on legitimate zero damage with level-zero native weapons. Only isolated test fixture equipment is changed (+4 real starter weapons); the real native attack, armor, charge, time, effect and damage attribution remain required. Spectral Blades had three complete passing actor/fresh JVM/TCP cycles in run 52629320806. The wider fixture rerun and full combined regression are required before promotion. No production balance or class-gate bypass is added.

Nothing here accesses or deploys to a VPS or includes production credentials. Local graphics and final handoff remain separate acceptance gates.

## Native Death Mark and corrosion verification

- [Death Mark run 52630017432](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52630017432), 01f517875a1920bca67c2a712c25d880406eee8c: both actual Rogue seats, original zero-time charge and Double Mark, ownership, real deferred lethal source, expiry shield, fresh JVM and TCP rejoin; original Smoke Bomb still passes.
- [Corrosion run 52630285312](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52630285312), b19dea696b46a8aa39c0978f702504a09789f5fc: both seats original corrosive potion, actual mutual consent/revoke and real lethal downed bodies, continued native cloud diffusion and fresh JVM. WarCommander fixture expanded. Not full Tower admission.
- [Native damage fixture rerun 52629841606](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52629841606): both jobs passed; three full dual-seat Spectral cycles and four real OneSword kills per seat with original battle logic. 
- Trinkets remain unadmitted. Native ThirteenLeafClover damage modifier still has some legacy single-owner call sites; audit these before opening trinkets.
