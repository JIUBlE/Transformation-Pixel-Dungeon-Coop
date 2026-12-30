# Cooperative fractional-action ledger

The authoritative server ledger uses quarter-turn units so native fractional costs remain exact.

- Ordinary action: 4 units
- Half-turn action: 2 units
- Quarter-turn action: 1 unit
- Heavy native action: 6 or 8 units when the native rules report that cost

Each player has integer `actionDebt`. The server accepts another action while the player is below the next legal boundary, then records the exact resolved cost. It never rounds to a full turn, so haste, slow, heavy equipment, cursed encumbrance, and fractional throws retain their native behavior.

Every action carries `actionId`, `actorId`, `localSequence`, `expectedStateHash`, and a client estimate. The server recomputes the cost from authoritative state. A mismatch is rejected with `COST_MISMATCH`. The committed event includes the resolved cost, resulting debt, and state hash.

Exploration may align the faster player when no enemy is visible. During combat, a player with remaining debt may act again. Skip is scoped to the requesting player, while encounter fast-skip requires both acknowledgements. Duplicate action IDs are idempotent, and stale state hashes are rejected without mutation.

Acceptance cases cover a 1-unit throw followed by a 2-unit heavy move, haste changing readiness without changing recorded cost, curses changing resolved cost, duplicate submission, and stale-state rejection. The event format is transport-independent and works for local host mode and a remote authoritative server.
