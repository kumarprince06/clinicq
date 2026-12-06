# ClinicQ: clinic appointments and live OPD queue

ClinicQ lets patients book a doctor's slot or take a walk-in token online and see their live queue position, so they arrive just before their turn instead of waiting for hours in a crowded clinic.

![Status](https://img.shields.io/badge/status-in%20development-yellow)
<!-- Add the CI badge here after Session 28 -->

## The problem

*Initial hypotheses, being validated through [user research](docs/user-research.md).*

- **Patients** often wait an hour or more in clinic and hospital OPD waiting rooms with no idea when their turn will come, so they lose half a day for a 10-minute consultation.
- **Clinic staff** manage appointments on paper registers or phone calls, which leads to double-booked slots, and they spend much of the day answering "how long will it take?".
- **Doctors** lose time to no-shows, because a slot freed by a patient who doesn't arrive is never offered to anyone else.

## What ClinicQ does

| For | Feature | Status |
| --- | --- | --- |
| Patients | Search doctors by specialty, area and date | Planned |
| Patients | Book a slot / take a walk-in token | Planned |
| Patients | Live queue position and expected wait | Planned |
| Patients | Alerts: confirmation, 1-hour reminder, "3 patients away" | Planned |
| Doctors | See today's queue, call the next patient | Planned |
| Clinic admins | Manage doctors, schedules, leaves | Planned |

Status moves from Planned → In progress → Done as features ship.

## Architecture

See [docs/architecture.md](docs/architecture.md). Short version:

- **appointment-service**: clinics, doctors, slots, appointments, live queue (Spring Boot, PostgreSQL, Redis)
- **payment-service**: consultation-fee payments (mock gateway)
- **notification-service**: reminders and alerts from Kafka events

Key decisions are recorded as ADRs in [docs/adr](docs/adr/README.md).

## Tech stack

Java 21 · Spring Boot 4 · Spring Data JPA · PostgreSQL · Flyway · Testcontainers · Docker

Planned as features are built: Spring Security (JWT) · Redis · Kafka · Resilience4j

## Run it locally

Prerequisites: JDK 21 and Docker.

```bash
git clone git@github.com:kumarprince06/clinicq.git
cd clinicq
docker compose up -d                 # starts PostgreSQL 16
cd appointment-service
./mvnw spring-boot:run
curl http://localhost:8080/actuator/health   # → {"status":"UP"}
```

Run the tests (Docker must be running; Testcontainers starts its own PostgreSQL):

```bash
./mvnw clean verify
```

## Documentation

| Doc | What it covers |
| --- | --- |
| [PRD](docs/PRD.md) | Problem, users, scope, success measures |
| [User research](docs/user-research.md) | Interview plan and notes from patients and clinic staff |
| [Architecture](docs/architecture.md) | Services, data flow, key flows |
| [API](docs/api.md) | Endpoints, requests, responses, errors |
| [Database design](docs/db-design.md) | Tables, relationships, indexes |
| [ADRs](docs/adr/README.md) | Why each major technical decision was made |
| [Changelog](CHANGELOG.md) | What changed, session by session |

## Project status

Built in public, one session a day. See [CHANGELOG.md](CHANGELOG.md).

## License

MIT. See [LICENSE](LICENSE).
