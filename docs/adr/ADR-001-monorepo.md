# ADR-001: One repository, one Maven module per service

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-06 |

## Context

ClinicQ will run as three services: appointment, payment and notification. I am the only developer, and many changes touch more than one service at once. For example, a new `AppointmentConfirmed` event is published by one service and consumed by another, so both sides must change together.

## Options considered

1. **A separate repository per service.** This is how large teams often work, but every cross-service change would need several pull requests, and shared event classes would need their own versioned library.
2. **One repository with a Maven module per service (monorepo).** One pull request per feature, one CI pipeline, and a small shared module for event contracts.
3. **A single application (modular monolith).** The simplest option, but it would not let me practise service-to-service calls, Kafka messaging or resilience patterns, which are part of the learning goal.

## Decision

I chose option 2: one repository with a Maven module per service. It keeps each change in a single pull request while the services still run as separate processes.

## Consequences

- **Positive:** docs, ADRs, CI and local setup (one `compose.yaml`) live in one place.
- **Negative:** a shared module can couple the services. To prevent that, `common` will hold only event contracts, never business logic.
- **Follow-up:** add a parent POM and turn `appointment-service` into a module in Session 5.
