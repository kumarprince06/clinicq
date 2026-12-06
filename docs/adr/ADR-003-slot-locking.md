# ADR-003: Preventing double booking of a slot

| Field | Value |
| --- | --- |
| Status | Proposed. To be accepted after the concurrency tests in Sessions 13 and 16 |
| Date | 2026-12-06 |

## Context

Popular doctors' slots open at a fixed time, and many patients may try to book the same slot within seconds. Patients on mobile data also retry when a request is slow. Two live appointments must never exist for one slot, even with retries, several app instances running at once, and holds that expire mid-flow.

## Options considered

1. **Pessimistic lock: `SELECT ... FOR UPDATE` on the slot row inside the booking transaction.**
   - Pros: simple to reason about; the second request waits, then sees the slot is taken.
   - Cons: holds a row lock for the whole transaction; under heavy contention requests queue up; a long transaction or a forgotten lock order can cause deadlocks.
2. **Optimistic lock: `@Version` column.**
   - Pros: no locks held; very fast when conflicts are rare.
   - Cons: on a popular slot most requests fail with `OptimisticLockException` and must be retried or turned into "slot taken" errors; more conflict-handling code.
3. **Atomic conditional update.**
   `UPDATE slots SET status = 'HELD', held_by = :patient, hold_expires_at = now() + interval '5 minutes' WHERE id = :slot AND (status = 'AVAILABLE' OR (status = 'HELD' AND hold_expires_at < now()))`, then check the row count (1 = held, 0 = unavailable).
   - Pros: one short statement, no explicit locks held across the request, no retries; expired holds are taken over safely; works the same on every instance.
   - Cons: the logic lives in SQL rather than Java; needs a scheduled job to tidy up expired holds for accurate listings.
4. **Redis key with a TTL (`SET slot:{id} {patient} NX PX 300000`).**
   - Pros: very fast; expiry is automatic.
   - Cons: a second source of truth that must stay in sync with PostgreSQL; if Redis is down, bookings must stop or risk double booking.

Whichever option is chosen, **a partial unique index on `appointments.slot_id` (excluding cancelled rows)** stays as the final safety net, so a bug in application code still can't create two live appointments.

## Proposed decision

Option 3: the atomic conditional update for holds, plus the partial unique index on appointments. It keeps a single source of truth in PostgreSQL, holds no locks across requests, and handles expired holds in the same statement. Option 1 is the fallback if the conditional update proves hard to test.

## How it will be validated

- Session 4: a plain-Java test where 1,000 concurrent tasks race for one slot; exactly one may win.
- Session 16: the same race against real PostgreSQL in Testcontainers.
- Session 26: a k6 load test with 500 users competing for 100 slots; zero double bookings.

The status changes to **Accepted** with the test results recorded here.

## Consequences

- Positive: no double booking by design, with the database enforcing it twice (conditional update + unique index).
- Negative: the hold rule is written in SQL, so it needs good integration tests rather than only unit tests.
- Follow-up: a scheduled job (Session 14) returns expired holds to `AVAILABLE` so slot listings stay accurate.
