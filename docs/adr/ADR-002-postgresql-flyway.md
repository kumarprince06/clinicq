# ADR-002: PostgreSQL with Flyway migrations

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-06 |

## Context

Slots, appointments and payments are relational data that need strong consistency. A slot must never belong to two appointments, and a payment must never be half-saved. The schema will also change every few sessions as features are added, so changes need to be tracked and repeatable.

## Options considered

**Database**
1. **PostgreSQL.** ACID transactions, row locks (`SELECT ... FOR UPDATE`), unique constraints, JSONB, and the pgvector extension if I add an AI feature later.
2. **MySQL.** Also a solid relational choice, but the PostgreSQL-specific features I plan to use (JSONB, pgvector) aren't available in the same form.
3. **MongoDB.** Flexible schema, but guaranteeing "one appointment per slot" across documents is harder to reason about than a unique constraint.

**Schema changes**
1. **Flyway.** Versioned SQL files (`V1__init.sql`, `V2__…`) that run in order, everywhere.
2. **Hibernate `ddl-auto=update`.** Automatic, but changes can't be reviewed, aren't repeatable and can be unsafe in production.

## Decision

PostgreSQL 16, with every schema change written as a Flyway migration. Hibernate runs with `ddl-auto: validate`, so it only checks that the entities match the schema and never changes it.

## Consequences

- **Positive:** the schema history is in Git and reviewed in pull requests; the same migrations run locally, in Testcontainers tests and in production.
- **Negative:** every entity change needs a migration file, which is slightly slower while prototyping.
- **Rule:** never edit a migration that has already been applied; always add a new one.
