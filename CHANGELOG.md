# Changelog

One entry per session. Newest first.

## Session 1 · 2026-12-06

**Setup**
- Generated `appointment-service` with Spring Initializr: Java 21, Spring Boot 4.2.0, Maven
- Dependencies: Spring Web MVC, Spring Data JPA, PostgreSQL driver, Flyway (+ PostgreSQL module), Validation, Actuator, Lombok, DevTools, Testcontainers (PostgreSQL)
- Deferred until their sessions (commented out in `pom.xml`): Kafka, OAuth2 resource server, Spring Session Redis (to be replaced by Spring Data Redis), Resilience4j
- Local PostgreSQL 16 via `compose.yaml`; `application.yaml` with `ddl-auto: validate` and Flyway enabled
- Integration tests run against PostgreSQL 16 in Testcontainers (PR #2)

**Docs**
- README, PRD v0.1, user-research plan, architecture, API and database design drafts
- ADR-001 (monorepo) and ADR-002 (PostgreSQL + Flyway) accepted; ADR-003 (slot locking) proposed
- Pull request template
