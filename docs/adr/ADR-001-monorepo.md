# ADR-001: One repository, one Maven module per service

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | TODO |

> Review and rewrite this in your own words before committing. You must be able to defend every line in an interview.

## Context

ClinicQ will have three services (appointment, payment, notification) built by one developer. Changes often touch more than one service at once, for example a new event type that one service publishes and another consumes.

## Options considered

1. **One repository per service**: realistic for big teams, but every cross-service change needs several pull requests and versioned shared code.
2. **One repository, one Maven module per service (monorepo)**: one pull request per feature, shared `common` module for event classes, one CI pipeline.
3. **One single application (modular monolith)**: simplest, but doesn't show service-to-service communication, Kafka or resilience patterns.

## Decision

Option 2: a monorepo with a Maven module per service. It keeps changes atomic for a solo developer while still running the services as separate processes.

## Consequences

- Positive: one place for docs, ADRs and CI; easy local setup with one compose file.
- Negative: services could become coupled through the shared module, so `common` holds only event contracts, never business logic.
- Follow-up: convert to a parent POM with modules in Session 5.
