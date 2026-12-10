# ADR-008: Offer freed slots to 3 waitlisted patients; the first valid claim wins

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-10 |

## Context

A cancelled or no-show slot is wasted unless someone takes it quickly. Waitlisted patients may not respond instantly, and when several respond at once, exactly one must get the slot.

## Options considered

1. **Offer to one patient at a time.** Fair by order, but if they don't respond the slot often expires unused.
2. **Broadcast to everyone on the waitlist.** Fast, but a thundering herd and unfair to those who waited longest.
3. **Lottery among the waitlist.** Fair in a sense, but hard to explain and ignores waiting time.
4. **Offer to the first N (3) by join time, with a short expiry; first valid claim wins.** Balances speed and fairness.

## Decision

Option 4. When a slot is freed, it becomes `OFFERED` with `offer_expires_at = now + 2 minutes`, and `slot_offers` rows are created for the 3 oldest matching waitlist entries. A claim runs one conditional update: `OFFERED → BOOKED` only if still offered and not expired (same technique as ADR-003). The winner's offer becomes `CLAIMED`, others `LOST`. If nobody claims in time, the next 3 are offered; if the list is empty, the slot returns to `AVAILABLE`. A scheduled job (ShedLock) handles expiries and no-show detection.

## Consequences

- Freed slots are refilled within minutes, which helps patients and the clinic.
- Concurrent claims are safe without locks held across requests.
- Claims require an `Idempotency-Key`, so a double tap doesn't create errors or duplicates.