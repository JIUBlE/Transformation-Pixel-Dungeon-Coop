# Natural journey CI diagnostic checkpoint

Not a release; deploymentAllowed=false. This checkpoint changes the automatic
graphical journey test only; it does not give heroes items, change native
combat, bypass hidden map checks, or inject server fixtures.

Evidence:
- 52423473493: the previously verified native-scroll D1-D4 run was green.
- 52424116126: mandatory build, encoding and core regression passed; genuine
  D1-D3 journey ran both original heroes alive, then the planner reported no
  disclosed reachable frontier after one search. The printed map did not
  distinguish active traps or temporary hazards.
- 52424279459: privacy checks passed.
- 52424279467: mandatory encoding, core/network/rescue tests and graphical
  build passed. Genuine D1-D4 travel succeeded; the D6 attempt failed when
  both real characters were downed in D4 combat. This is not a successful
  first-region run. Resurrection network smoke independently uses a controlled
  native damage fixture and is not evidence of a successful natural campaign.

Next-run test-only changes:
- Print disclosed traps and active visible blob/hazard cells distinctly, and
  numeric neighboring tile, hazard, occupancy and reachability information
  when the planner cannot continue. Never read hidden authority state.
- Prefer safe known routes; when both heroes are healthy and all safe options
  are exhausted, permit a last-resort known active-trap route only by normal
  adjacent user clicks. Preserve original trap resolution. Brief bounded wait
  when dynamic visible hazards obstruct an otherwise safe explorer.
- Use only genuinely owned and identified staff and supported scrolls, and
  retreat while healing only when a legal disclosed nearby position is safe.
- No assertion relaxation or fake D6 completion. The natural run must still
  prove both independent windows reached D6, with actual native first boss
  defeat and ash, identity and inventory preservation and fresh movement.

Known gaps: natural first boss success not yet verified, later complete random
campaign not yet verified; unknown scroll selection unfinished. No VPS access.

## Follow-up: observed confusion-gas bottleneck
Run 52426045458 passed UTF-8, native/core/network regressions and graphical build.
Both real seats entered D3 alive. At the next failure the diagnostic showed
that every passable adjacent cell and the player's own cell were covered by
native ConfusionGas (mask 2097152), not a permanent trap corridor. The
planner's strict safety policy incorrectly considered this a permanent dead
end. The new bounded escape route permits only pure confusion gas (never
mixed or damaging hazards), still uses normal native movement, and avoids
permanent edge blacklisting for moves made under visible temporary hazards.
It attempts a disclosed safe boundary first and waits for temporary gas only
for a bounded number of decisions. Native actor, Buff and trap simulation
remain unchanged. D6 has not passed.

## Real authority failure exposed by confusion escape
Run 52427585791 passed encoding, native/core/network tests and graphical build.
Both native clients reached D3, then the authority failed on a real
Vertigo-redirection into a pit: Char.move -> Level.occupyCell ->
Chasm.heroFall -> solo graphical scene switch (no Game instance).
This is distinct from the earlier planner-only failure. Explicit co-op
steps already forbid crossing a pit because a lone player cannot change
the shared floor. Apply that same native legal-step predicate to the
randomly redirected step; preserve the original single random draw,
failed-movement time, supported live traps, and solo behavior.
The controlled confusion trap regression now also forces an actual native
pit draw for each seat and follows with a real scheduled move.
Independent co-op pitfall travel and the original special fall-room
transition remain unsupported; do not advertise this guard as full pit
adaptation. D6 still not verified.

## v9 curse actions and thief pile check
Run 52430588110 passed encoding and both seat-specific real Remove Curse
actions (including actual 2-unit cost, one read time, real spirit reward) and
the real dual TCP network smoke. The broader regression then failed inside
the existing D7 stolen-food recovery assertion. The previous fixture
selected the first published heap handle without proving that it actually
referenced the carried instance; native thief drops may include other loot.
The revised test explicitly inspects the controlled fixture's heap top
and uses real projected pickup actions, verifies observed food deltas, and
requires the original carried instance to disappear only via its own
pickup. It doesn't clear random loot or exempt legitimate failures.
This is a plausible fixture diagnosis, not yet a confirmed regression pass.

## Follow-up on Vertigo crash guard
Run 52429325452 passed the two explicit native Vertigo/pit tests (both
seats), core/network/encoding and server/graphical build. The natural
journey no longer hit the observed solo transition exception; both seats
entered D3 alive but cycled on the same explored position pair for
hundreds of attempted actions and hit the global journey deadline.
The new graphical test records from/target/notice and failed UI
submissions, keeps the timeout frame for map diagnostics, requires
current ready client frames (not merely an attempted action counter),
and temporarily avoids repeated exploration edges only while no new
tile, disclosed terrain, combat damage, loot or container progress is
observed. Temporary avoidance is lifted on genuine progress or bounded
exhaustion. No native gameplay, time or health rules changed.
D6 is still unverified.

The latest journey-only change reached D4 from D3 without the previous movement loop, but both heroes were downed on D4 (time 516.5/519.5, seed and complete job logs in run 52432155987). This is not a passing D6 journey. The client test now retains a bounded recent trace of actually disclosed frame events, HP, actor IDs, nearby visible hostiles and hazard masks; no game-rule changes or hidden world access are introduced. Direct mirror/teleport/retribution authority regressions passed on both seats in run 52433649537; the full journey and additional cross-JVM mirror combat remain separate acceptance gates.

Run 52433649537 separately reproduced a third-floor stall: the surviving client repeatedly issued RESCUE and received invalid-action feedback while native time stayed fixed. The board previously offered rescue regardless of potion, timing or eligibility. Protocol v10 exposes the exact recipient-private eligibility used by authority and the real GUI and journey agent now refrain from submitting an invalid rescue. A deliberate rejection still consumes no action time. No free potion, fallback resurrection, or extended bleedout was added.

Run 52434680787 passed cross-JVM mirror combat for both seats and compiled the client. Its actual D1→D4 journey then lost the mage beside two native Piranhas; the warrior had a native Frost effect and could not immediately rescue. The next journey planner does not voluntarily chase stationary aquatic enemies, marks their disclosed adjacent land and nearby water as unsafe for route choice, and logs the bounded recent frame trace at first downing rather than only after bleedout. This is test-driver behavior, not a nerf or new game movement rule. Run 52435677697 passed core/native direct and checkpoint tests and normal rescue/expire TCP cases for seat 0, but its new no-potion test incorrectly awaited a rejected admission ACK: a validly shaped request is admitted (queued=true) and then rejected by the native action predicate via `action_rejected`. The corrected test now explicitly requires both packets and unchanged native time.


Run 52438219863 (v11 Transmutation fixture corrected) passed mandatory encoding, all core/native scroll and consumable tests including Transmutation, and actual server and graphical client builds. The natural journey reached D3 but the warrior then died of native Burning while attempting repeatedly rejected movement around an explored area. The other seat reached the downed warrior but had no identified healing potion. The new test-driver response prioritizes nearby reachable disclosed safe water when Burning or Ooze appears, never reading hidden map or inventory, and waits on safe water if still Burning. Normal native behavior, damage and resource quantities are unchanged. v12 also adds actual both-seat authenticated TCP and separate-JVM unknown-scroll selection regressions. The full graphical journey is not yet accepted.


Run 52439972333 passed all mandatory encoding, core/wire and graphical build steps and both real clients naturally reached D4 alive. It then stopped on D4 with all passable nearby cells covered by native Freezing (mask 16). The first seat had no disclosed safe route; the planner incorrectly permitted bounded waiting only on harmless clear ground or ConfusionGas, not on an entire transient cold pool. The corrected planner allows bounded native wait for non-damaging control blobs (Freezing and ConfusionGas) only when no damaging mask or aquatic enemy risk is present; this does not change native cold, paralysis, health, map, or movement. Full D6 remains unverified.

2026-12-29 actual natural run 52441939185 (v12, cold-pool planner fix) failed differently from earlier hazard/navigation losses. Seat 0 was downed at D2, time 304, and the next world boundary stayed at time 305 for over 35,000 revisions (seat 1 in native wand recovery). No actor class is exposed in the recipient world frame, so the exact underlying native event cannot be inferred from the frame alone. This is a real authority starvation issue, not evidence that the original bleedout clock, damage or drop budget should be weakened.

The authority now fails closed on 64 consecutive zero-time continuations by the same still-due non-player actor. The terminal error contains the native class, actor ID, buff target class if relevant, depth, native time, cooldown and both life states; it never forces a synthetic tick, deletes the actor, limits real player zero-time input, or retries the partially settled boundary. The natural graphical journey fails on the actual terminal status rather than waiting for its full timeout. The finite four-event zero-time synthetic chain, stuck-actor fixture, both +12 haste/recovery checks, both natural scheduler bleedout fixtures, actual TCP and both pending-scroll reconnect regressions pass in the local compiled overlay. The synthetic stall test diagnoses the safety guard only; the original D2 actor remains to be identified and fixed from a new actual natural run.


## Root cause isolated: native D2 Red Sentry

The natural D2 stalls were reproduced with actual generated seed 123456789 (34×45 D2, native sentry at cell 596, actor ID 20). The controlled fixture positioned the two original heroes at the recorded cells 888/889 and applied native lethal damage to seat 0. No room/NPC was fabricated. The watchdog identified SentryRoom.Sentry continuously scheduling its next event with the suspended primary hero's zero cooldown. Both-active control progressed normally. In the corrected version the same diagnostic ran 3000 native events, the primary reached LOST, and world time exceeded 226. Both seats also independently passed 250-event generated D2 tests with the original enemies present, expiry and a surviving partner (19 native turns). Test HP was increased only in these isolation fixtures.

The fix preserves native room delay and damage but uses individual continuous exposure deadlines on the authority clock; haste can leave before expiry and each new entry gets a fresh charge. Native danger projection and red cast trace stay camera-clipped. Both simultaneous targets, either seat's native damage, and cross-JVM saved charge passed locally. This is not evidence of a successful natural D6 run. The next natural two-window CI must verify progression without the watchdog. In addition it opportunistically asserts the actual own-seat prone sprite/ember marker at a real downed frame if one occurs; no natural death is injected.


## Latest verified CI status before v16

The pre-sentry watchdog-only CI run 52445140293 succeeded in encoding, core/network tests and graphical build. Its natural journey reached D3, then both actual heroes were downed (PARTY_FAILED at revision 7525, native time 649), rather than demonstrating a complete region. This distinct failure was not a reproduced sentry zero-time continuation. The sentry/downed-art v15 CI run 52446851642 subsequently passed the mandatory encoding, core/network suite (including the new two-seat sentry tests) and graphical build; its natural journey had not completed at the time of this checkpoint. Neither result is full playthrough acceptance.

## Actual D4 downing and fish family authority

Run 52446851642 passed encoding, core/network and graphical build, then naturally progressed D1→D2→D3→D4 with both actual desktop clients and shared state. On D4 the warrior at cell 697 was hit by adjacent Piranhas and a Swarm while the mage stood six columns away, lost 25 HP, was downed at time 384.3311, and expired at 389.3311. The graphical own-body prone/armor/ember-marker assertion passed on that same natural downing. D6 did not pass; neither unlimited HP nor resurrection fixtures were used in the journey.

The next driver models two native-speed water moves and their shoreline using personally visible Piranhas and disclosed terrain; it avoids those routes, can escape an exposed bank without entering an active fire/trap, retreats at low health, and regroups before entering more unexplored ground. A small disclosed-frame route test checks the risk horizon, a safe escape, and no intelligence from hidden enemies. This is test-player decision logic only; fish damage, frequency, bleedout and drops are not weakened.

Independent of the planner, native Piranha, LandPiranha and both phantom variants now resolve fishing damage and phantom retaliation against the actual damage origin or scoped caster, not the primary hero. Phantom repositioning settles authoritative map coordinates without a sprite callback; normal native surprise handling recognizes either actual seat. Both fixture seats passed native damage amounts, caster-specific max fishing talent (including the original phantom double multiplier), teleport position/aggro, sleeping surprise and damage attribution. Local compiled overlay also passed original actor, party floor, contribution, rescue, multi-turn recovery, D7 guard/DM100/skeleton/thief and actual TCP authentication/reconnect checks. This does not fully port the shared world-generation implications of LAND_SWIMMING or establish whole-campaign acceptance. Full Gradle/desktop CI remains independently required.

Prismatic v16 CI run 52448137191 subsequently passed mandatory UTF-8, all native/regression/TCP steps and real graphical build. Its separate random-campaign journey failed at D2, time 281, after a genuine mob encirclement (both native heroes downed; no identified healing). The native scheduler did not stall; the same graphical prone/ember assertion passed. This fresh run confirms first-region acceptance is still open, not that v16 reached D4. The next branch includes the above water, surprise and formation changes, which must be tested again.


## v18 durability and native emergency splash checkpoint

Fish-v16 real GL run 52449474798 went D1→D2→D3 with both active, then timed out in D3 at revision 5162, native time 1338. Warlock-v17 run 52451256211 passed candidate Android Debug APK/desktop/Java authority, all core/network regressions, and a separate native solo GL save and cross-JVM reload. Its natural D1→D2→D3 run ended with the warrior lost at time 910; actual observed Burning remained active and hunger was only 12, so this was not starvation. Own prone/ember artwork again passed real GL. No natural D6 acceptance. v18 candidate build and privacy job have succeeded; its separate natural journey was still running when this checkpoint was prepared.

Native known harmless potion splash now provides a resource-costed way to extinguish oneself or a teammate without drinking the potion. Dangerous or undisclosed types cannot target either hero; ordinary map throws and environmental risk remain. Both self/partner directions passed for both seats in generated-floor authority and real TCP. The disclosed-frame route driver now prioritizes actual fog frontiers before walking every already known square; it retains fallback surveying and attempts known-safe emergency splash for endangered burning members. The route fixture passed without reading hidden intelligence. This changes scripted player decisions, not random dungeon content, monster damage, loot or rescue balance.

The service now checkpoints at most four native events at once, preserving each revision and exact per-seat projection. Real TCP tests with 64 events produced 24 atomic checkpoint writes rather than 64; an actual lock loss froze without publishing any uncommitted revision, and the previous file remained byte-identical/readable. The standalone real service subprocess close/restart/reconnect test also passed. Pending scroll, Warlock, native potion and basic wire regression passed locally. No claim of actual VPS performance or complete campaign acceptance; fresh CI required.


## v19 native personal talent allocation

The actual native character gained experience and levels in prior builds, but the client had no authority action to spend its points. v19 exposes only the recipient's native class rows and four point budgets, with expected-rank replay protection and zero native time, and an original item-window talent entry. The natural journey now attempts available real talents without inventing experience or changing any drop/monster values. Both actual TCP seats passed authority ownership, stale-rank rejection, zero time and durable reconnect; actual Warrior/Mage food effects, owner-only equipment identification, cross-JVM stored ranks and points, and the remaining four supported classes' two-seat first talent allocation passed locally. The Huntress upgraded Heightened Senses at native level 7 without aliasing either FOV. Unported talents are explicitly disabled; subclass selection, boss-talent choices and armor abilities are not complete. Mandatory Gradle was attempted locally but the wrapper distribution is unavailable here; CI must test the matching source.


## v20 native shared mastery reward and D5 formation

v18 natural run 52454097234 passed the APK/desktop/authority candidate, mandatory text and native/TCP/solo GL regressions, and genuinely progressed D1 through D5 (WarriorBoss). The first boss was still alive and both heroes eventually downed: at native time 584–586 a hero was repeatedly waiting while the adjacent partner took boss hits. This is not a natural D6 pass. v19 run 52455814770 passed the candidate APK/server/desktop build, mandatory encoding, core/TCP and solo GL regressions. A second natural D1–D5 journey reached WarriorBoss but failed at native time 967–972: the original leap retargeted at impact, leaving both heroes severely injured, then the warrior expired. The displayed earlier mark did not describe the actual landing splash. D6 remains unverified; telegraph consistency is an open issue.

The disclosed-frame test route now prefers a safe flank to a visible enemy engaged by the other hero even when a short detour temporarily breaks formation. If a low-health partner blocks a single-file approach, it frees a safe retreat square rather than blocking it; emergency retreat takes priority over a staff cast. The corridor/flank fixture passed. Original dungeon generation, boss damage and loot remain unchanged.

v20 grants a shared entitlement by consuming the one physical D10 mask after actual native boss removal and unseal, then each hero independently selects a supported native subclass exactly once with native action recovery. Both generated Tengu and alternate RogueBoss encounters, reversed Warrior/Mage seats, native rage and shield activation, Warlock tier 3, Champion secondary weapon, D11 transfer and separate JVM checkpoint restore passed. The reversed fixture uncovered the original affixSeal path using the primary hero; owner-specific attachment/restored shield ticking now pass. Actual TCP ownership, foreign/repeated choice rejection and reconnect passed both seats. These boss tests isolate mechanics using the existing travel/health fixtures, not unrestricted campaign acceptance. Other subclasses, crown and boss talent selections remain open.

## v21 committed WarriorBoss leap warning

The v19 natural D5 trace showed a leap switching its target at the same native event as landing. In co-op only, the warning now commits the originally marked target cell; real visible food can redirect the leap once, with a new full native warning tick. The recipient-clipped warning covers the native Ballistica collision and all potentially occupied-target adjacent landing splashes. Solo targeting, native damage, attack thresholds, food search order, knockback and paralysis are unchanged. The warning is deliberately conservative because occupancy can change before landing. The graphical test driver now seeks the shortest known safe boundary through only that boss warning, permitting a sideways retreat or a two-step path but never crossing other disclosed hazard bits. The two-step synthetic route and actual generated WarriorBoss ordinary and food-bait tests, native D5 reward and D6 transition, Goo control, and fresh-JVM WarriorBoss warning restore passed in the compiled local overlay. These controlled tests use the existing position/health fixtures; the full natural D6 journey is still a separate gate. No VPS action was taken.


## v22 development checkpoint / protocol v21: native seal transfer

Run 52458641116 (v21 leap warning) failed at `compileTestJava`: the D7 test still called the previous three-argument `CoopSewerBossSmoke.ability` helper. The overload is restored, all 68 non-JUnit core/Desktop test sources were included in the local overlay compilation, and the actual D7 guard fixture passed through original D5 and D6. Mandatory Gradle encoding is still blocked locally by the unavailable distribution; the GitHub check is not waived.

The prior armor restriction denied any upgrade from a sealed starter armor to an unsealed drop. This checkpoint supports the native owner's explicit leave/transfer-and-prefer-old-glyph/transfer-and-prefer-new-glyph choices, moves the exact original seal and its single upgrade, revalidates private handles, and keeps curse revelation and native two-action recovery. Actual tier-two Runic Transference allocation works in both seats; Iron Will is not a starting talent in this fork (the cap owner's rank was tested with temporary isolated fixtures removed before persistence). The private item projection identifies which armor actually carries the seal. Both reversed Warrior/Mage seats passed real upgrade consumption, both glyph conflicts, hidden curse projection, stale/foreign rejection, original equipment regressions, actual TCP and independent JVM restart with the retained native recovery. Base TCP, both talent TCP/haste recovery, D5 food warning and D7 guard controls also passed locally. The natural route now opts to retain the real seal when switching to a stronger armor; no hidden gear access or new resource was introduced. Natural full region acceptance is still outstanding.


## v23 development checkpoint / protocol v22: EternalFire

Run 52460245118 (v22) passed candidate Android/desktop/Java authority, privacy, packaged TCP probe, mandatory UTF-8, core regressions, graphical compilation and native solo save/reload. Its natural D6 journey was still running at this checkpoint. Earlier natural D3 losses near cells 1147–1262 matched the generated MagicalFireRoom with previously undisclosed permanent fire. The native flame is distinct from ordinary Fire, prohibits walking and repeatedly renews Burning on cardinal neighbors.

Both separate generated D3 fixture seats on seed 123456789 passed with actual native flame at 1091, adjacent heat at 1090, and safe retreat at 1089: native Burning damaged the owner, an ordinary move retreated, original Ballistica landed the thrown Frost on the near side of the wall, one real bottle was consumed and original Blob clearing reopened the wall. The fixture verified another regular potion has the same target eligibility, clipped personal hazards, removal of both markers and validated both real protocol frames. Fixture travel/HP/positions were controlled; damage was not reduced. The real graphical route fixture passed separate heat/wall avoidance and safe escape; the natural route waits at a fixed rendezvous for a reachable follower, vacates a retreat square if needed, and uses only disclosed identified Frost to solve an optional fire puzzle. Diagnostic damage source/seat/position/time logging is opt-in only for test journeys, never a network field. Both seats passed existing real TCP throwing/emergency self-and-mate splash, as well as base independent native TCP/auth/reconnect/RTT locally. These tests do not prove a complete natural D6 or D25 run. No VPS action was taken.

Follow-up generated D3 restart coverage: both slots independently wrote active (after retreat and before throwing) and cleared checkpoints, and four separate fresh JVMs restored the original blob state, wall passability, camera-clipped heat/wall projection, owner position and subsequent independent native action. All six write/read local processes passed. The existing sewer hazards Gradle suite now invokes these separate JVM tests; no protocol revision is needed for the test-only follow-up.


## v24 two native ticks and safe unattended movement (protocol unchanged)

v22 natural CI run 52460245118 passed candidate build, encoding, core/TCP/solo GL and reached generated WarriorBoss D5 alive with both seats. The real time-972 warning covered cell 910 and the warrior moved to 876 at time 973; the latter remained in its disclosed conservative radius-two footprint, the actual leap landed at 910 and left the warrior at 2 HP. The test hero subsequently repeatedly traded melee instead of leaving the formation; downed at time 978, expired at 983, boss still HP 29. D6 was not reached. The new co-op warning uses two normal native time units for both initial announcement and one actual food retarget rather than one, unchanged original damage, armor, paralysis, solo timing and protection mechanics. The test driver's warning escape precedes optional healing/talent actions, and critical-health retreat may temporarily break formation but never enter a second personally disclosed enemy's reach.

Both seats passed generated D5 controlled placement then two genuine scheduled CELL actions (676→642→608), an independent partner action, and actual leap without HP loss while outside the warning. The ordinary WarriorBoss, native food redirect, Goo control, native boss defeat/idempotent ash, key and D6 transition, and fresh-JVM active-warning recovery passed in the local compiled overlay. Test placements and HP are fixtures, not natural journey success. The disclosed-frame route fixture also passed temporary break of formation and rejection of a second hostile.

The shared caution mask now prevents both the actual client's unattended path and the authority's opt-in FOLLOW from entering visible hazard cells, including v22 permanent flame bits (the Huntress marked plant remains non-damaging). Explicit manual moves can still enter hazards. Client exploration auto path stops on combat; active own-cell warnings give short Chinese HUD text. Both actual generated D3 FOLLOW fixtures naturally submitted the sustained action with a native fire wall between heroes: the prior greedy choice 1090 was heat, the follower safely stayed at 1089. The pure native scene path regression passed permanent heat/wall, boss warning destination, and source escape/plant objective. v23 candidate and mandatory encoding/core/solo GL checks have passed; both v23 natural D6 runs remain in progress at this checkpoint. No VPS action was taken.

## v25 shared D20 crown and per-owner native armor actions / protocol v23

The original D20 boss receipt and unlocked floor gate the one physical KingsCrown. Pickup consumes that object once for the team, then each owner can independently awaken their currently equipped native ordinary armor once, preserving its tier, level, glyph, seal and upgrade-scroll credit. No tradable second crown or duplicate armor is granted. The authorization, charge and choice projection are personal. Only Warrior Endure and Mage ElementalBlast with the original Magic Missile staff are enabled; other armor abilities and post-awakening armor transfer remain explicitly unavailable. Upgrade scrolls may still target the equipped awakened armor. The player must choose their desired worn armor before awakening.

Endure spends its native three-action recovery and applies native damage mitigation/retaliation to the actual owner; the other player's actions and armor energy remain independent. The restricted Mage blast uses the original native cone, base damage and recharging, with owner-specific damage provenance and rejects friendly targets. Both armor chargers use their own owner's regeneration/energy talents; exact non-static charger actor IDs and timing are persisted for native checkpoint reconstruction. The client shows per-owner ability choices, charge and action permission, including the unsupported-choice warnings; protocol 23 is required on both ends.

Both Warrior/Mage seat orders passed local overlay Java compilation and actual generated D20 phase/death/physical crown pickup, stale/unsupported choice rejection, equipment preservation, owner-specific charge, native magic missile cone damage to a test enemy with adjacent partner unharmed, Endure mitigation and recovery, and a fresh-JVM checkpoint restore followed by the original D21 exit (four successful independent JVM processes). The test intentionally uses controlled travel, health, and target fixtures; it is not a full natural campaign. Gradle and Android acceptance remain separate CI checks. No VPS action was taken.


## v26 native ClassArmor transfer / protocol v24 and first natural region verified

GitHub Actions v24 run 52463662761 is fully green: candidate Android/desktop/standalone Java archive, mandatory UTF-8, native/core regressions, independent solo graphics save/reload, and the actual fixed-seed natural D1–D6 journey. Job 162298340649 explicitly reports two real graphical clients through D6, original combat, actual stair votes, same hero/inventory, final movement, and no authority fixtures. This is the first verified natural region, not full campaign acceptance. v25 candidate Android/desktop/Java distribution and packaged authority probe also passed; its longer regression job was still running when queried.

Co-op crown transfer now uses the original native replacement calculation (shared with the unchanged solo transfer path): new base armor replaces old base level and source upgrade-scroll credit, not an additive duplication. Retain the existing crown ability, charge and exact charging actor, native seal and single seal-upgrade credit; copy source hardening and random strength offset in co-op rather than retaining the destroyed base's modifiers. Two different attached seals are rejected rather than silently losing one. The destructive confirmation requires both current exact private source and destination handles; source consumption and destination mutation invalidate their handles. These are the requester's own inventory only. Other armor abilities remain explicitly limited to Endure and Magic Missile ElementalBlast.

Both seat orders passed generated D20 fixture-assisted original phases, crown pickup, actual native Upgrade-scroll consumption on both awakened and replacement armor, transfer source disposal and exact level/credit/seal/charge/charger identity, foreign destination/source rejection, stale destination and source handle rejection, both independent JVM checkpoint restores through D21, and two real TCP-client tests of both seat transfers, action receipts, foreign rejection, disconnect/reconnect and stale replay rejection. The disclosed-frame planner regression also passed. Local Gradle distribution retrieval is unavailable, so run the mandatory GitHub UTF-8 and Android build again. No VPS action was taken.

The natural graphical harness now permits D11 and requires a new boss ash receipt per boss floor and actual individual D10 mastery when reaching D11. It attempts the existing visible DiedTengu interaction only when both actual heroes are near, prioritizes visible native boss progression drops, and uses consumable shop purchases only when explicitly projected and affordable; no hidden authority fixtures. This expanded D11 attempt is a new CI gate, not a verified second-region run.


## v27 native Warrior Shockwave / protocol v25

The v25 regression job 162304234403 completed successfully including mandatory UTF-8, native regressions, solo graphical save/reload and natural D6. The v26 candidate build and UTF-8 check completed successfully; the native regression and D11 natural attempt remain pending. Natural D6 is verified; natural D11 is not yet verified.

Native Shockwave is now a separately validated aimed armor action. Its original cone, base 35% charge, one-event recovery, owner strength and Shock Force status calculation are retained; neither party member nor friendly summons can be damaged. Expanding Wave, Shock Force and Heroic Energy may be upgraded; Striking Wave weapon-proc and combo paths remain explicitly disabled in co-op. The original solo resolution continues to use the original targeting callback and weapon-proc conditions. Both Shockwave and the supported Mage blast emit authoritative bounded adjacent cone edges via the existing personal-vision receipt. Protocol v25 adds the private targeting flag and target command. The scene uses the existing visible tile selector, not a client-specified hit list.

Both seat orders passed local overlay compilation and fixture-assisted generated D20 native boss/crown, self/hidden/wrong-mode rejection without time or charge loss, real damage and Cripple to two native enemies, partner immunity, owner-only charge and contribution, personal trace and recovery, two independent fresh-JVM checkpoint restorations followed by D21, as well as two real TCP-client runs validating one shared action receipt, owner-only input sequence and targeting eligibility, charge, damage, personal geometry and reconnect without trace replay. These use test placements/health, not a natural D20 campaign. Local Gradle wrapper distribution retrieval remains unavailable; the full build and GL verification are separate GitHub CI gates. No VPS changes were made.


## v28 native Warrior Heroic Leap / protocol v26, real local GL capture

The v26 candidate build, mandatory UTF-8, native regressions and solo graphical save/reload succeeded. Its natural D11 gate FAILED on D6: both heroes fought a native Thief/Skeleton corridor while critically wounded; at native time 690.7999 the warrior was downed, the mage was too far for rescue and the bleedout expired. This is a real gameplay-policy failure, not an authority crash and not a second-region success. v27 candidate build and privacy check passed; its long regression job was still running when queried.

The new fixture-assisted native leap uses the original Ballistica and landing retreat from occupied cells, real owner move/terrain callbacks, original 35% base charge and action time, Body Slam owner damage, Impact Wave native owner-attributed collision and Vulnerable, and native Double Jump Tracker. All three Warrior armor choices are now selectable; Shockwave Striking Wave weapon proc remains withheld. Unsafe single knockback paths are conservatively skipped; pit and unaudited landing callbacks remain rejected. The client displays an arc for a committed visible leap, clips impact and push receipts to personal visibility, and does not replay them on reconnect. Protocol v26 is required. Both seat orders passed real native fixture D20 crown and talent point allocation, wrong-mode/self/occupied/hidden/pit/rooted rejection without charge or time, movement over both heroes/enemies, two damaged/vulnerable victims, partner safety, first-action recovery and two fresh-JVM restores with discounted second action exactly once and D21 transition. Two actual TCP runs passed both seat orders, committed motion, visible pushed enemies, reconnect and discount consumption. Previous Shockwave TCP also re-passed. All are controlled tests, not a natural D20 journey.

New D6–D9 journey-driver rest logic uses only disclosed public health/condition, adjacency, both regeneration buffs, exploration and clear local cells. Healthy partner waits for the injured hero to reach two-thirds HP while hunger remains below 230; no free items, invulnerability or regeneration modification. The pure disclosed route regression passed both-seat agreement, health threshold, hunger, combat and hazard interruptions. This policy remains subject to the next natural D11 gate.

The local executor successfully ran a real authenticated software-GL Xorg dummy display, one Java native authority and two actual independent graphical LWJGL clients (900×600). Both passed the D1 native graphical seat smoke including actual map moves, sprite/framebuffer rendering, private inventory, food recovery, held/released wait, disconnect/reconnect, actual ration transfer and RTT. Actual PNG framebuffer captures were verified for both seats. The user-facing screenshots are development UI, not finished art. The graphical journey driver also now optionally captures per-seat gameplay arrivals/combat/downed states as PNG, and CI saves only those gameplay PNGs (never tokens, profile files or logs) even on failed natural journeys. No VPS action taken.

The same local software-GL environment additionally passed the actual natural D1→D2 test: both seats reported 28 team damage, real stair votes, identical arrival receipts and final D2 moves; no authority fixtures. The captured gameplay was shown to the user. The screenshot-on-transition code waits for two render frames on the same floor generation to avoid labelling an old framebuffer as a new floor. User feedback confirms the existing purple 12-button harness is too sparse and cumbersome: prioritize a distinct pixel-art co-op HUD with contextual tile actions, a compact quick-use/clock control strip, personal and partner state, and preservation of all existing native action semantics. Do not represent the current functional projection as finished UI.


## v29 compact owner HUD and native ally overhead HP / protocol v27

The user asked for their own status to remain in the native upper-left location, teammate HP above their head using the existing ally style, and single-player-like operation. The projection now uses the original themed status and toolbar assets, the native HealthBar red background/green health/white shielding, and the native CharHealthIndicator width/height/offset for the teammate. Own map HP is removed; own avatar, HP/shield, level, experience, hunger and the first twelve native buff icon IDs are in the owner pane. Ally HP remains visible when full, is anchored to the actual moving sprite, and never appears for hidden actors. The upper-right keeps RTT; the map centres the committed camera target. The six owner quickslots use the original item sprites, stack counts, short-press use and long-press binding. Clock/search/bag are native icons, and co-op follow, standby, report, reconnect, shop and other extra actions live in one menu. Map movement, aim and existing stairs/containers retain the authoritative path.

Protocol 27 introduces shield and owner-only validated icon IDs, plus zero-spend SET_QUICK_SLOT (0–5, own current handle or clear). Existing checkpoint binding persists owner slots. The actual TCP regression checks foreign-handle and out-of-range rejection, exact native decision boundary and unchanged hero debt/cell, assignment/clear, private event receipts, and still passes native scroll/consumable/disconnect/RTT. Actual generated-room smoke passed. Two real software-GL clients passed the full graphical seat test at 900×600, 420×700, and 360×720: owner quickslot assignment/use, food recovery and partner move, held/released clock, authenticated reconnect and physical ration transfer; assertion checks left HUD owner HP and no own map bar, visible teammate head indicator at sprite.y−2. Actual natural D1→D2 retested with both seats, 28 team damage, native secret search, stair votes and same arrival; no authority fixtures. Verified real local PNGs for both seats; battle and narrow portrait screenshots delivered privately. Added a portrait graphical regression to CI. No VPS accessed.

Local Gradle wrapper is still unable to reach its distribution host; the prescribed UTF-8 Gradle command was attempted and failed at download, not at a code/encoding test. Changed Java sources and native server compiled against the already cached classpath, and local native tests passed as above. v28 remote candidate build and privacy gates passed; full D11 workflow was still running at lookup. v29 CI Android APK/full suite remain pending. Remaining UI gaps: complete native GameScene interactions (including automatic walk-to-pickup), detailed buff popups/tints, full native camera/gesture fidelity and real Android touch acceptance. This is still a gameplay development candidate, not the final deployable handoff.


v30 / protocol 28 local evidence: exact shared physical resource handles and contextual safe-exploration click pickup. Two actual software-GL desktop seats completed the original D1 transfer scenario with the receiver invoking the shipping map tap once, without the previous manual pickup menu fallback; the unique ration was debited and credited once. The natural D1→D2 journey reached D2 alive on both clients (36 team damage, 53/50 decisions), with no forced combat fixture or suppressed native hazards. Pure projection tests cover personal/render FOV, seat permission, replacement/removal, stream/floor/epoch, container refusal and shared resource priority. Real TCP and TLS regressions verify all three shared currencies (ash, gold, key) and missing/foreign/stale handle rejection without duplicate credit or extra time. Targeted Tengu and both recall/spectator seats passed. The local Gradle wrapper could not download due to network restriction; earlier v29 official candidate-build and privacy passed, v30 unified encoding/build/journey CI remains required. The graphical tap test exercises the actual scene tap method rather than physical touch hardware. This is not full D11/D25 or Android acceptance. No VPS changes.


v31 / protocol 29: visible opaque container identity and exact expected lock terrain, safe contextual paths to the nearest reachable adjacent cell, explicit stair confirmation (never a transition vote without the menu choice). Native TCP and pinned TLS both passed both-seat exact chest/lock actions, missing/stale/incorrect handles, wrong terrain/no key spend, preserved physical loot and key receipts. Original authority container test passed ordinary/locked/crystal/remains, same-cell/type replacement invalidation and haunted skeleton wraith spawn. Projection checks passed for adjacent BFS, hazards, lost personal vision, changed epoch, key exhaustion and a container on stairs. Two real horizontal and two portrait GL seats passed a one-click distant known entrance approach from the transfer scenario, checked both votes remained -1 and canceled the actual native menu; natural generated D1→D2 passed both active (28 team damage). The stair test invokes the shipping scene tap handler, not physical touchscreen hardware; distant chest/lock paths are covered by pure shared planner plus actual stationary authority TCP, not a dedicated full GL chest/lock journey. v30 GitHub candidate Android/desktop/Java authority build and privacy pass; extended D11 workflows for v29/v30 still running at lookup. Local Gradle download unavailable, v31 official build and long playthrough still pending. VPS untouched.

### v32 / protocol 30 — personal native buff inspection

Additional v31 natural local evidence: two independent graphical JVMs reached D3 alive without authority fixtures, both observed 36 team damage; 144/150 decisions, two native discovered secret doors, two exact shared stair transitions. GitHub v29 and v30 candidate builds passed, but both extended D11 regression jobs failed. v30 specifically reached D5 and observed a real downed body; the remote mage bled out after becoming separated from the warrior during the native WarriorBoss fight. The D11 gate is not accepted. v31 GitHub candidate build, mandatory UTF-8, native regressions, portrait and original solo save/reload passed; extended journey still in progress at lookup.

New native status overlay preserves the compact owner HUD and the teammate's existing overhead HP. Icon tints/fade come from explicitly audited data, exact same-icon status rows are distinct, native time is not locally extrapolated, unavailable effects retain static or explicit unavailable detail. The secondary Paladin uses its own subclass for Holy Weapon/Ward description, hunger display selects the actual owner in co-op, Well Fed avoids global-player description and only shows its own counter. Unknown polymorphic detail/tint callbacks are never executed for display. No changes to original map assets. A new bounded owner-only protocol requires v30 on both ends.

Local compiled authority smoke passed native Haste/Stamina same-icon rows, distinct Recharging, owner-specific Paladin text, safe unknown callback fallback, no global hero swap or time spending, malformed fade/duration rejection and removal. Pure HUD hit tests passed, real TCP and pinned TLS both passed native scroll effect privacy plus previous transport/consumable/container checks. Two real GL portrait and landscape test seats on a generated D1 with explicit status fixtures opened the live HUD icon, confirmed two different statuses for the first seat and only the second seat's own Recharging, captured actual framebuffer PNGs, opened the full personal status list, and verified unchanged authority time and input sequence. The test invokes the same HUD tap handler as PointerArea, not physical touch hardware; it is a controlled status test, not natural buff acquisition on D11. The ordinary horizontal D1 graphical gameplay regression also passed both seats, preserving transfer and stair interactions. CI now includes the authority and portrait status tests. The local prescribed Gradle UTF-8 task was attempted but distribution download remains blocked; prior v31 CI encoding passed, v32 formal build and all CI gates remain pending. No VPS access.

## v33 party status / exact rescue confirmation (protocol 30)

Formal v32 Actions run 52478797327 candidate-build succeeded (Android debug APK, desktop, standalone native authority, package probe and checksums); required UTF-8, core regressions, narrow portrait HUD, real status fixture and separate-JVM original solo save/reload passed. Its natural D11 step remains unaccepted at this checkpoint. v31 run 52476504066 reached the native D5 WarriorBoss floor with both heroes alive and 237 team damage across preceding floors, then the warrior was downed at cell 613. The mage was adjacent at 614 but eligibility was NO_KNOWN_HEALING; bleedout expired. This is not merely a distance problem, and not evidence that healing requires different native costs.

v33 projection preserves the existing upper-left own status and teammate overhead health, adds direction/straight-line grid distance from already disclosed public positions and a read-only party inspection showing only the viewer's own identified healing stock. The native rescue reason and authoritative downing countdown take precedence over the normal status line. Exact confirmation is keyed to the current downing, including stream, floor generation, input epoch, target actor and deadline; stale confirmation cannot commit. The user still shares items by native drop and pickup. No new network fields or rescue discounts. Pure projection tests passed direction, owner information, blocked reason, stale actor/deadline/stream/floor/epoch and paused/routed states.

Two independent real portrait LWJGL seats on a generated D1 passed both explicit controlled rescue fixtures: seat 0 downed / seat 1 with an identified potion, and seat 1 downed / seat 0 with no identified potion. The fixture schedules lethal native damage and removes native enemies without rewards, tests the shipping HUD tap handler and real confirmation window, and checks actual native restoration on both projections, exactly one potion consumed from the survivor, or read-only blocked popup with unchanged time and input sequence. Both seat orders of the corresponding native TCP rescue/no-potion regressions passed. The ordinary horizontal real GL D1 transfer, wait, reconnect, stair and HUD regression passed both seats, as did the real personal buff and party inspection fixture. These are software-GL framebuffer tests and are not physical Android touches or natural D5 rescue. CI now runs both controlled portrait rescue cases and saves only gameplay frames.

The natural journey driver now considers native pre-boss regeneration with a 90% health threshold while hunger and local safety allow, earlier boss-fight retreat and disclosed ranged angles while leaving a wounded teammate's retreat lane open. Its pure planner regressions passed. Several local D6 attempts stalled on D1 exploration (both heroes alive at full health with 36 shared damage); attempted broad regroup policy retries still oscillated and were removed from the candidate. The existing exploration policy is retained rather than treating a planner workaround as a passed natural journey. No native Boss damage, speed, loot or healing was changed for the acceptance test. D11 and the eventual complete game remain unaccepted. Local mandatory Gradle verification was attempted but network distribution download is unavailable; formal CI must verify the exact new candidate. No VPS action taken.
