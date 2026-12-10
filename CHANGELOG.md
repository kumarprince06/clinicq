# Changelog

One entry per session. Newest first.

## Session 2 · 2026-12-10

**Build**
- Moved Java services under `backend/` with a parent POM (`clinicq-parent`); `appointment-service` is its first module, and `frontend/` will sit beside it
- Added datasource configuration (`open-in-view: false`, Hibernate `validate`)
- Local PostgreSQL moved to port 5433 so it can run alongside other projects

**Product direction**
- Focused ClinicQ on three headline features: a self-correcting live queue, waitlist auto-fill for freed slots, and fair booking at release time
- Added multi-clinic support (shared schema, `clinic_id` per row)
- Rewrote README, PRD, architecture, API and database design; added ADR-004 to ADR-008; removed the user-research plan

## Session 1 · 2026-12-06

**Setup**
- Generated `appointment-service` with Spring Initializr: Java 21, Spring Boot 4.2.0, Maven
- Dependencies: Spring Web MVC, Spring Data JPA, PostgreSQL driver, Flyway (+ PostgreSQL module), Validation, Actuator, Lombok, DevTools, Testcontainers (PostgreSQL)
- Deferred until their sessions (commented out in `pom.xml`): Kafka, OAuth2 resource server, Spring Session Redis (to be replaced by Spring Data Redis), Resilience4j
- Local PostgreSQL 16 via `compose.yaml`; Hibernate `validate` and Flyway enabled
- Integration tests run against PostgreSQL 16 in Testcontainers (PR #2)

**Docs**
- README, PRD, architecture, API and database design drafts
- ADR-001 (monorepo) and ADR-002 (PostgreSQL + Flyway) accepted; ADR-003 (slot locking) proposed