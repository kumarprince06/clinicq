# ClinicQ: clinic appointments and live OPD queue

> TODO: one sentence on what ClinicQ does, in your own words.
> Example shape: "ClinicQ lets patients book a doctor's slot or take a walk-in token online and see their live queue position, so they arrive just before their turn."

![Status](https://img.shields.io/badge/status-in%20development-yellow)
<!-- Add the CI badge here after Session 28 -->

## The problem

<!-- Fill this from your user research (docs/user-research.md). Use real quotes and numbers from the people you spoke to. -->
- TODO: what patients experience today
- TODO: what clinic staff experience today
- TODO: what it costs them (time, missed appointments, crowding)

## What ClinicQ does

| For | Feature | Status |
| --- | --- | --- |
| Patients | Search doctors by specialty, area and date | Planned |
| Patients | Book a slot / take a walk-in token | Planned |
| Patients | Live queue position and expected wait | Planned |
| Patients | Alerts: confirmation, 1-hour reminder, "3 patients away" | Planned |
| Doctors | See today's queue, call the next patient | Planned |
| Clinic admins | Manage doctors, schedules, leaves | Planned |

Update the Status column as features ship (Planned → In progress → Done).

## Architecture

See [docs/architecture.md](docs/architecture.md). Short version:

- **appointment-service**: clinics, doctors, slots, appointments, live queue (Spring Boot, PostgreSQL, Redis)
- **payment-service**: consultation-fee payments (mock gateway)
- **notification-service**: reminders and alerts from Kafka events

Key decisions are recorded as ADRs in [docs/adr](docs/adr/README.md).

## Tech stack

Java 21 · Spring Boot · Spring Data JPA · PostgreSQL · Flyway · Redis · Kafka · Spring Security (JWT) · Testcontainers · Docker

## Run it locally

Prerequisites: JDK 21, Docker.

```bash
git clone https://github.com/<your-username>/clinicq.git
cd clinicq
docker compose up -d                 # starts PostgreSQL
cd appointment-service
./mvnw spring-boot:run
curl http://localhost:8080/actuator/health   # → {"status":"UP"}
```

## Documentation

| Doc | What it covers |
| --- | --- |
| [PRD](docs/PRD.md) | Problem, users, scope, success measures |
| [User research](docs/user-research.md) | Interview notes from real patients and clinic staff |
| [Architecture](docs/architecture.md) | Services, data flow, key flows |
| [API](docs/api.md) | Endpoints, requests, responses, errors |
| [Database design](docs/db-design.md) | Tables, relationships, indexes |
| [ADRs](docs/adr/README.md) | Why each major technical decision was made |
| [Changelog](CHANGELOG.md) | What changed, session by session |

## Project status

Built in public, one session a day. See [CHANGELOG.md](CHANGELOG.md).

## License

TODO: add a LICENSE file (MIT is common for portfolio projects).
