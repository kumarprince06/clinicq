# ADR-007: Transactional outbox to Kafka for notifications

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-10 |

## Context

Bookings, cancellations, no-shows, delays, offers and "turn near" moments must reach patients on WhatsApp (ADR-010). Sending from inside the business transaction couples it to the messaging provider; publishing to Kafka directly can lose the event if the transaction commits but the publish fails, or send an event for a change that rolled back.
## Options considered

1. **Send email inside the request.** Slow, and a mail outage breaks booking.
2. **`@Async` after commit.** Fast, but events are lost if the app restarts before sending.
3. **Publish to Kafka in the transaction.** Dual write: Kafka and the database can disagree.
4. **Transactional outbox + relay to Kafka.** The event row commits atomically with the change; a relay publishes it afterwards.

## Decision

Option 4. Business code writes to `outbox_events` in the same transaction. A relay polls unsent rows with `FOR UPDATE SKIP LOCKED`, publishes to `clinicq.appointment-events` (key: appointment id) and `clinicq.queue-events` (key: doctor id, so one queue's events stay in order), then marks them sent. notification-service records each event id in `processed_events` and skips duplicates; failures retry 3 times, then go to a dead-letter topic.

## Consequences

- No lost or phantom events; delivery is at-least-once, so consumers are idempotent.
- Notifications keep working through messaging provider or Kafka outages; events wait in the outbox.
- One more table and a relay job to operate and monitor (outbox lag is a metric).