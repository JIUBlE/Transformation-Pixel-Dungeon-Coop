# Cooperative fractional-action ledger

This document defines the server-side accounting used by the cooperative mode for actions that consume less or more than one native turn.

## Canonical unit

The authoritative ledger uses **quarter-turn units**.

- One ordinary action consumes 4 units.
- A half-turn action consumes 2 units.
- A quarter-turn action consumes 1 unit.
- A heavy action may consume 6 or 8 units when the native action explicitly reports that cost.
- The server never rounds a cost to a full turn.

Each player has an integer `actionDebt` in quarter-turn units. The player may submit another action while `actionDebt < 4`. After accepting an action, the server adds its exact cost and advances the actor until the next legal action boundary. This preserves haste, slow, heavy equipment, cursed encumbrance, and fractional throw costs without a permanent alternating-turn lock.

## Action validation

Every client action carries:

```text
actionId, actorId, localSequence, expectedStateHash, declaredCost
```

The server resolves the action against the authoritative game state and computes `resolvedCost` from the native rules. A mismatched `declaredCost` is rejected with `COST_MISMATCH`. The resolved event contains the cost, resulting debt, and state hash so both clients can replay the same ledger.

## Synchronization rules

- Exploration can auto-align the faster player when no enemy is visible.
- During combat, a player with remaining debt may act again. The other player is not forced to wait for a full turn.
- A downed player cannot spend debt. Spectator updates continue at the normal state tick.
- Skip is scoped to the requesting player. A fast-skip shortcut requires both players to acknowledge the same encounter.
- Reconnect resumes from the last committed event sequence and replays unresolved actions idempotently.

## Acceptance cases

1. A 1-unit throw followed by a 2-unit heavy move leaves debt at 3 and permits no 4-unit action until the ledger reaches the next legal boundary.
2. A haste bonus changes the actor's next-ready time without changing the cost recorded for the action.
3. A curse that changes native action cost is reflected in `resolvedCost`, even when the client sent the uncursed estimate.
4. Two clients submitting the same `actionId` produce one committed event.
5. A stale `expectedStateHash` is rejected without mutating the ledger.

This contract is intentionally independent of transport. The same event format works for local host mode and a remote authoritative server.
