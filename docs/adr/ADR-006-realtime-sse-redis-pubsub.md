# ADR-006: Real-time queue updates with Server-Sent Events and Redis Pub/Sub

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-10 |

## Context

Waiting patients should see their position and ETA change within seconds. With more than one appointment-service instance, a patient may be connected to instance A while the doctor's "call next" request lands on instance B.

## Options considered

1. **Polling every few seconds.** Simple, but constant load and delayed updates.
2. **WebSocket.** Two-way, but patients only receive updates; adds protocol and proxy complexity.
3. **Server-Sent Events (SSE).** One-way over plain HTTP, automatic reconnect in browsers, fits "server pushes updates".
4. **Sticky sessions** so all of a doctor's traffic goes to one instance. Fragile and uneven load.

For fan-out across instances: **Redis Pub/Sub** vs **Kafka**. Kafka is durable but heavier for fire-and-forget UI pushes.

## Decision

SSE for clients, with Redis Pub/Sub for fan-out: every queue change publishes to channel `queue:{doctorId}`; each instance subscribes and forwards to the SSE connections it holds. Kafka stays for durable notifications (ADR-007).

## Consequences

- Any instance can serve any patient; no sticky sessions.
- Pub/Sub messages can be lost if an instance is down, which is acceptable: on reconnect, the client fetches the current state from `/me`.
- Thousands of open SSE connections are cheap with Java 21 virtual threads; a 15-second heartbeat keeps proxies from closing idle connections.