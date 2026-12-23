# Architecture Decision Records (ADRs)

An ADR records one important technical decision: the context, the options, the choice and its trade-offs.

**How to add one:** copy `ADR-000-template.md` to the next number, start it as **Proposed**, change it to **Accepted** when implemented, or **Superseded by ADR-xxx** when replaced. Never delete an old ADR. Add it to this index in the same commit.

| ADR | Decision | Status |
| --- | --- | --- |
| [001](ADR-001-monorepo.md) | One repository: Maven modules under `backend/`, web app in `frontend/` | Accepted |
| [002](ADR-002-postgresql-flyway.md) | PostgreSQL with Flyway migrations | Accepted |
| [003](ADR-003-slot-locking.md) | Atomic conditional updates against double booking | Accepted |
| [004](ADR-004-multi-tenancy.md) | Shared schema with `clinic_id` and Hibernate `@TenantId` | Proposed |
| [005](ADR-005-eta-algorithm.md) | Queue order with bounded priority; ETA from a rolling average | Proposed |
| [006](ADR-006-realtime-sse-redis-pubsub.md) | Server-Sent Events, fanned out with Redis Pub/Sub | Proposed |
| [007](ADR-007-outbox-kafka.md) | Transactional outbox to Kafka for notifications | Proposed |
| [008](ADR-008-waitlist-offers.md) | Offer freed slots to 3 waitlisted patients; first valid claim wins | Proposed |
| [009](ADR-009-doctor-unavailability.md) | Cancel, notify and prioritise rebooking when a doctor becomes unavailable | Proposed |
| [010](ADR-010-whatsapp-notifications.md) | WhatsApp as the only notification channel | Proposed |
| [011](ADR-011-ai-assistance.md) | AI assistance with Spring AI, local models and fallbacks | Proposed |
| [012](ADR-012-auth-and-clinic-memberships.md) | Authentication, clinic memberships and clinic-scoped tokens | Accepted |
| [013](ADR-013-refresh-tokens.md) | Refresh tokens with rotation, in an HttpOnly cookie | Accepted |
| [014](ADR-014-frontend-stack.md) | Clinic web app with React, TypeScript and Vite | Accepted |
| [015](ADR-015-patient-booking.md) | Patient booking flow: hold, confirm, cancel | Accepted |
