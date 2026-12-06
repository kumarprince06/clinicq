# ADR-002: PostgreSQL with Flyway migrations

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | TODO |

> Review and rewrite this in your own words before committing.

## Context

Appointments, slots and payments are relational data that need strong consistency: a slot must never belong to two appointments, and money must never be half-saved. The schema will change every few sessions.

## Options considered

1. **PostgreSQL**: ACID transactions, row locks (`SELECT ... FOR UPDATE`), unique constraints, JSONB, and the pgvector extension for the later AI feature.
2. **MySQL**: also fine; fewer features I plan to use (JSONB, pgvector).
3. **MongoDB**: flexible schema, but multi-document transactions and unique cross-document guarantees are harder to reason about for bookings.

For schema changes: **Flyway** (versioned SQL files) vs **Hibernate `ddl-auto=update`** (automatic, but unreviewable and unsafe in production).

## Decision

PostgreSQL, with every schema change as a Flyway migration. Hibernate runs with `ddl-auto: validate`, so it only checks that entities match the schema.

## Consequences

- Positive: schema history is in Git and reviewable; the same migrations run in tests (Testcontainers) and production.
- Negative: every entity change needs a migration file, which is a bit slower while prototyping.
- Rule: never edit a migration that has already been applied; add a new one.
