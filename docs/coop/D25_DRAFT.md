# D25 native encounter: experimental integration draft

**Not compiled, tested, release-ready, or approved for deployment.** This branch starts from the last
verified D15 checkpoint `d97112c41300ee68c911fdc004002622934f6aa0`. The local executor disconnected during D20 work; its pending
changes must be recovered and verified separately. Do not replace or force-push coop/development.

## Changes under review
- Real HallsBossLevel geometry and level lock; both non-lost seats must enter and be active.
- Spawn registered original Yog actor and fists on valid, unoccupied cells, without moving players.
- Retain native 700/400/100 HP thresholds and enhanced paired-fist summons. Clamp effective HP loss
  before the original Char damage and statistics pipeline, not after a phase gate.
- Use a real active player's position for beam aim, persist the actor ID alongside existing ray endpoints,
  defer fire only if that warned living seat is rooted, calculate the actual footprint,
  and interrupt threatened players' personal queued input. Each possible escape is checked against
  the warning footprint (does not yet prove simultaneous escape or account for every movement buff).
- Original beam hit/terrain changes, actual hero Reason/Panic, Light exemptions, both floor locks.
- Fist targeting, authority-only graphics guards, light/dark half-health health loss gate,
  actual Yog proximity, shared room-wide blindness/light effects.
- Headless original GreatImp registration; optional return challenge is intentionally not callable in
  coop pending team-confirmed design. No new original game assets or music.

## Acceptance blockers — not optional
1. Recover and verify D20 changes; check the integration diff against that commit.
2. Compile and run required AGENTS.md encoding tests:
   `./gradlew :core:verifyMessageEncoding :core:test --tests '*MessageEncodingRegressionTest' --no-problems-report --console=plain`.
   The disconnected executor could not run this command for this branch.
3. Add a native D25 actor smoke suite (normal/enhanced/harsh/extreme, seeds covering all six fists):
   actual both-seat entrance; initially invulnerable; second-seat sight starts fight; source-attributed true
   700/400/100 floors; fist immunity near actual Yog; same-two-seat pressure; final phase only after all
   fists die; real original minions with all rendering disabled; no duplicate reward or ash.
4. Cross-process persistence in all phases, including stored beam endpoints, rooted target, queued fist
   actor time, deferred Rusted Fist damage and original rotating summon lists. Validate actor registry
   and reserved positions after restoration. Audit Rusted/Rotting deferred damage source accounting
   against the recovered D20 scoped stats implementation.
5. Draft integration now projects boss phase and shield, personally visible Yog/Eye/Ripper warning cells,
   original sprite atlas variants and client validation. No target actor ID leaves the authority.
   Evaluate simultaneous escape, haste, slowed movement, rooted/downed/disconnected target; don't let
   unrelated seats hold the warning. Test no repeated warning stacking, no ghost warnings, and
   synchronized animation events (currently the draft renders warning cells, not a native beam animation).
6. Review YogRipper/YogEye/YogScorpio headless variants and all native fist effects (fire/toxic gas,
   grass, light, ranged spells, summoning and death). Ensure actor occupancy, original behavior and
   success of the registered fist spawn on saturated maps; prevent phase advance if no legal spawn.
7. Actual D26 amulet pickup and coordinated ascension/return route, optional ChaosDisciples and
   GreatDemon encounters; ensure compatible transition and team victory/defeat/reward lifecycle.
   GreatImp optional challenge is presently withheld in coop, not finished.
8. Original Android/desktop graphical client build and two real clients completing the entire native
   run; singleplayer regression. Only thereafter package deployment instructions and builds.

No VPS access, deployment, port/firewall changes, credentials, or production binaries are involved.
This draft must not be presented as a playable release.

## Second draft checkpoint (still uncompiled)
The original authority BossHealthBar is explicitly registered when Yog notices either seat. D20's
pending protocol bit 65536 is reserved; Yog=131072, YogEye=262144, YogRipper=524288. Merge
the D20 projection/driver/client changes by hand instead of choosing either file wholesale.
Protocol negotiation/version must be consolidated before building the release; current draft
retains existing wire version and is not compatible with older clients at this boss.

New fixture-assisted regression source takes a genuine D24 room checkpoint (from the native
D20-integrated run), descends by the original transition, checks entrance wait, phase and shield,
effective loss, both visible warning projections, warning checkpoint and TCP reconnect. Direct fist
death fixtures cover the phase lifecycle only; not normal fist combat, Rusted/Rotting deferred
damage accounting, every challenge variation, or the full graphical-client acceptance.
Once the executor and checkpoint are available, run:

```sh
./gradlew :core:runCoopYogBossDraftSmoke -PcoopD24Room=/path/to/real-d24-room --console=plain
```

Run the mandatory encoding check and the complete native/singleplayer regressions as well.
This task is not yet part of the full acceptance script because it requires the D24 checkpoint.
No tests in this second draft were executed; no deploy instructions or credentials are published.
