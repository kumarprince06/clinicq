# ADR-003: Preventing double booking of a slot

| Field | Value |
| --- | --- |
| Status | Proposed (decide in Session 13) |
| Date | TODO |

## Context

Popular doctors' slots open at a fixed time and many patients try to book the same slot within seconds. Two appointments must never be created for one slot, even with retries, multiple app instances and slow networks.

## Options considered

1. **Pessimistic lock**: `SELECT ... FOR UPDATE` on the slot row inside the booking transaction. TODO: pros / cons.
2. **Optimistic lock**: `@Version` column; a conflicting update fails and the caller retries or shows other slots. TODO: pros / cons.
3. **Redis hold with TTL**: atomic `SET key value NX PX 300000` per slot, released automatically after 5 minutes. TODO: pros / cons.
4. **Database unique constraint** on `appointments.slot_id` as the final safety net, whichever option is chosen. TODO: why this is still needed.

## Decision

TODO after Session 13: which option, why, and what your concurrency test proved (e.g. "1,000 concurrent requests, exactly 1 success").

## Consequences

TODO
