# ADR-003: Preventing double booking with atomic conditional updates

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-10 |

## Context

Slots for a date open at a fixed release time, and hundreds of patients may request the same popular slot within a second, often retrying on slow mobile networks. Freed slots are also claimed in a race by waitlisted patients (ADR-008). Two live appointments must never exist for one slot, across retries and several app instances.

## Options considered

1. **Pessimistic lock (`SELECT ... FOR UPDATE`).** Easy to reason about, but requests queue up on the row lock under a burst, and long transactions risk deadlocks.
2. **Optimistic lock (`@Version`).** No locks held, but on a hot slot almost every request fails and needs retry or error handling.
3. **Atomic conditional update.** `UPDATE slots SET status='HELD', held_by=?, hold_expires_at=now()+interval '5 minutes' WHERE id=? AND released_at <= now() AND (status='AVAILABLE' OR (status='HELD' AND hold_expires_at < now()))`, then check the row count. One short statement, no lock held across the request, expired holds taken over safely.
4. **Redis `SET NX` with TTL.** Very fast, but a second source of truth to keep in sync with PostgreSQL.

## Decision (proposed)

Option 3 for holds and offer claims, plus a **partial unique index** on `appointments(slot_id)` for live statuses as a final safety net that holds even if application code has a bug.

## Validation

- A JUnit race test: 1,000 concurrent requests for one slot, exactly one success.
- The same race against real PostgreSQL in Testcontainers.
- A k6 test at release time: 500+ users, zero double bookings; results recorded here.
- Result (2026-12-24): `HoldRaceTest` runs 1,000 holds of one slot from 64 threads against PostgreSQL 16 in Testcontainers: exactly 1 succeeds, 999 get "taken", no other errors. The k6 load test is still to come (Phase F).

## Consequences

- No double booking by design, enforced twice by the database.
- The rule lives in SQL, so it needs integration tests, not only unit tests.
- A scheduled job returns expired holds to `AVAILABLE` so listings stay accurate.