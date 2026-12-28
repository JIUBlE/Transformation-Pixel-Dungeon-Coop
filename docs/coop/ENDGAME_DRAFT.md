# Native Amulet and cooperative ending (uncompiled draft)

This branch inherits the D25 draft. It is not a release. Local execution is still disconnected,
and the required encoding check, compilation, real Android/desktop clients and complete
native playthrough have not been run.

## Current implementation under review

- The naturally generated D26 `LastLevel` has one actual Amulet. The current authority item
  handle must identify that heap's top object. In coop only, picking it up calls native collection
  and pickup time without launching the single-player AmuletScene. Item itself stays in the
  picking player's backpack; shared acquisition is a room receipt. No second item is created
  or spent and the ordinary drop/sell path does not accept the unique item.
- The original single-player `Amulet` code remains in the non-cooperative branch. No
  single-player Rankings/slot deletion/UI is invoked by the headless authority to conclude a run.
- `FINISH_RUN` is an authenticated, per-seat, zero-time explicit vote, separate from WAIT or
  a stair vote, and revoked by movement/new input/disconnect/epoch changes. All ACTIVE seats
  must agree; DOWNED seats prevent settlement until saved or LOST. A LOST seat retains its
  actual hero and inventory, but is not a voting participant. The surviving player can conclude
  a run if the other seat owned the Amulet and became LOST.
- Only a safe native actor decision boundary with no pending multi-turn recovery, threats,
  floor lock, rescue, stun/root or stasis can settle. The server sets a unique persisted party
  victory receipt and original Statistics.gameWon, disables gameplay, and sends matching
  terminal frames to both clients. Network room-store writes precede publication. The final
  snapshot remains queryable and reconnectable. A server without a room store is ephemeral.
- UI offers a cooperative settlement prompt after the Amulet receipt; final stats remain
  available. Global rankings/achievement submission is deliberately not written by headless
  authority (profile-independent team result is preserved in checkpoint).

## Integration and limitations

Do not merge wholesale over local D20 edits. In particular merge protocol, journal, driver,
input and scene changes together with the D20/D25 changes; settle version negotiation before
packaging. Confirm compatibility of checkpoint validation with legitimate pre-endgame runs.
Original D25 optional ascension prompt, GreatImp return challenge, ChaosDisciples, GreatDemon
and surface victory are **not implemented in this draft**. The current original D25 entrance
guard still blocks starting ascension, while D26->D25 and standard cooperative finish are possible.
This is a draft of standard Amulet completion, not proof that all native endings are playable.

## Regression source and required tests

New tests require a real D24 native checkpoint from the recovered D20-integrated route. It
naturally generates D25 and clears its original actor stages with explicit fixtures, then
descends to actual D26. The tests cover acquisition by seat 1 (second player), unique owned
Amulet, stale pickup handle, no unilateral victory, disconnect revokes vote, a lost owner,
frozen authority clock, room-state serialization, both TCP clients and final reconnect.
They do not replace normal combat or a completed graphical-client run.

After restoring the executor and merging verified D20 changes, run:
```sh
./gradlew :core:verifyMessageEncoding :core:test --tests '*MessageEncodingRegressionTest' --no-problems-report --console=plain
./gradlew :core:runCoopYogBossDraftSmoke -PcoopD24Room=/path/to/real-d24-room --console=plain
./gradlew :core:runCoopEndgameDraftSmoke -PcoopD24Room=/path/to/real-d24-room --console=plain
```

No test executed in this checkpoint. No deployment, VPS changes, private credentials, or
production binary are included.
