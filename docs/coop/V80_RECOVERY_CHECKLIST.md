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

## Verified stable 2ed2eb0 and next integration

- The exact candidate 2ed2eb062ad1991f4e4f386a7b2436a43ecffbc9 passed the [combined native run](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52631451789) (230 PASS lines, plus 4 isolated DM400 persistence PASS lines), [full regression and build](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52631451687) (11 jobs successful including Android, desktop and Java authority candidate, genuine graphical and assisted native tests) and privacy, and was fast-forwarded to coop/development. Candidate archive artifact id 18193600435 is a local testing candidate, NOT deployment authorization.
- [Nature's Power real choice and native effects](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52634126544), 4fff975e6a66961ef575b80ce1e78b4d4038582e: genuine physical crown unlock and authenticated production choice, true starting charge 50, actual personal class armor and independent talents, fractional bow/movement, natural five plant outcomes and persisted extension cap. 61 PASS lines including cold/cloud effects and original Spectral Blades. Spirit Hawk remains closed.
- [Champion shortcut/time-control verification](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52632752345), fad42376148c99de0e5d05cfc667b351aae9eb1a: native Tag and binding, conscious personal Hourglass freeze zero-time action, exact absolute stasis expiry, physical empty secondary/primary, personal charge, new JVM and dual TCP. Original Champion/Feint/Hourglass regressions passed. Swiftthistle TimeBubble and unrelated controls retain existing conservative gate.
- [Native Tower entry](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52632750156), bc3cde02a22b5caa0c652e1cdb88ecc49babf53e: true generated Tower, original occupyCell/seal, actual controller and army launch, first-wave original core and shadow army, real short WAIT; headless audio dispatch fixed without bypassing native gameplay. Tower remains **closed**: second spectator seat/lease, command/loan/reward ownership, remaining stages, persistence and security require verification.

- [Dual native Tower protected seat](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52635549408), 99432fa897d8ab9e685116812e085602a07be008: actual generated Tower, unchanged original two seats/formation and core positions, separate companion seat, role ID and native immunity leases, no cross-ownership. Real three-wave native transitions through DUEL and new-JVM restoration of actor time and IDs, alternate seed and native leave cleanup. 58 PASS lines including prior cloud and native Tower tests. Still diagnostic only: no production branch admission; command, equipment-loan, final stages, reward attribution, pending-resolution persistence and protocol remain to audit.
