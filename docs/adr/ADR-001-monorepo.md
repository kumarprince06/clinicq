# ADR-001: One repository: Maven modules under `backend/`, web app in `frontend/`

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-06 (layout updated 2026-12-10) |

## Context

ClinicQ has several Java services (appointment, payment, notification) and will have a web client. I'm the only developer, and many changes touch more than one part at once, for example a new event that one service publishes and another consumes.

## Options considered

1. **A repository per service.** Mirrors large teams, but every cross-service change needs several pull requests and a versioned shared library.
2. **One repository, Maven parent POM at the repo root.** Simple, but mixes Maven and npm at the root once the frontend arrives.
3. **One repository, Maven parent POM under `backend/`, web app under `frontend/`.** Each side builds on its own; the root holds only docs, compose and CI.

## Decision

Option 3. `backend/pom.xml` (`clinicq-parent`) lists the service modules; `frontend/` will be a separate npm project; `compose.yaml` at the root starts the shared local stack.

## Consequences

- One pull request per feature; one place for docs and ADRs.
- CI can run the backend job only when `backend/**` changes and the frontend job only when `frontend/**` changes.
- A shared Java module may be added later for event contracts only, never business logic, to keep services loosely coupled.