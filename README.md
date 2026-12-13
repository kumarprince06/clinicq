# ClinicQ: clinic appointments with a live, self-correcting OPD queue

ClinicQ cuts the hours patients spend in clinic waiting rooms. Patients book a slot or take a walk-in token and follow a **live queue that predicts its own waiting time**, so they arrive just before their turn. Freed slots are **refilled automatically from a waitlist**, and booking stays **fair when hundreds of patients rush for slots at release time**.

![Java 21](https://img.shields.io/badge/Java-21-orange) ![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen) ![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-blue) ![License: MIT](https://img.shields.io/badge/License-MIT-lightgrey) [![CI](https://github.com/kumarprince06/clinicq/actions/workflows/ci.yml/badge.svg)](https://github.com/kumarprince06/clinicq/actions/workflows/ci.yml)

## The problem

- Patients in clinic and hospital OPDs often wait an hour or more with no idea when their turn will come.
- Appointment times drift as the doctor runs late, but nobody tells the people still waiting or on their way.
- Slots freed by cancellations and no-shows are wasted, while other patients can't get an appointment.
- Popular doctors' slots open at a fixed time and vanish in seconds, often grabbed by repeated clicks or bots.

## What makes ClinicQ different

### 1. A live queue that predicts its own wait
- Expected wait is calculated from the doctor's **actual consultation times today** (rolling average), not a fixed slot length ([ADR-005](docs/adr/ADR-005-eta-algorithm.md)).
- **Doctor running late?** One tap recalculates every waiting patient's ETA and alerts them.
- Booked and walk-in patients share **one fair queue**, with a bounded priority lane for elderly or urgent patients, so nobody is skipped forever.
- Positions update **in real time over Server-Sent Events**, across multiple app instances via Redis Pub/Sub ([ADR-006](docs/adr/ADR-006-realtime-sse-redis-pubsub.md)).

### 2. Waitlist auto-fill for freed slots
- When a slot is cancelled or a patient doesn't show, it is **offered to the first 3 waitlisted patients**; the first to claim it within 2 minutes gets it, and nobody else can ([ADR-008](docs/adr/ADR-008-waitlist-offers.md)).
- No-shows are detected automatically by a scheduled job that is safe to run on several instances.

### 3. Fair booking at release time
- Slots are **held atomically** with a conditional update; a partial unique index is the final guard against double booking ([ADR-003](docs/adr/ADR-003-slot-locking.md)).
- Every booking call needs an **`Idempotency-Key`**, so a double tap on a slow network books once.
- **Per-user and per-IP rate limits** stop scripted slot grabbing.

### Built for many clinics
Each clinic's data is isolated in a shared schema with a `clinic_id` on every clinic-owned row ([ADR-004](docs/adr/ADR-004-multi-tenancy.md)).

## Architecture

```mermaid
flowchart LR
    P[Patient app] -->|REST + JWT| A[appointment-service]
    S[Doctor / reception] -->|REST + JWT| A
    A --> PG[(PostgreSQL 16)]
    A <--> R[(Redis: rate limits,<br/>queue pub/sub)]
    A -->|outbox → Kafka| K{{Kafka}}
    K --> N[notification-service]
    N --> E[Email / SMS]
    A -->|REST · circuit breaker| PAY[payment-service]
    A -.->|Server-Sent Events| P
```

Details: [architecture](docs/architecture.md) · [API](docs/api.md) · [database](docs/db-design.md) · [decisions](docs/adr/README.md)

## Tech stack

| Area | Technology |
| --- | --- |
| Backend | Java 21, Spring Boot 4.2, Spring Data JPA, Flyway, Spring Security (JWT) |
| Data | PostgreSQL 16, Redis |
| Messaging | Kafka with a transactional outbox |
| Resilience | Resilience4j, Bucket4j rate limiting, ShedLock |
| Testing | JUnit 5, Mockito, Testcontainers, k6 |
| Ops | Docker Compose, GitHub Actions, Micrometer + Prometheus + Grafana |

## Project structure

```
clinicq/
├── backend/                 Maven parent POM + services
│   └── appointment-service/
├── frontend/                Web app (planned)
├── docs/                    PRD, architecture, API, database, ADRs
└── compose.yaml             Local infrastructure
```

## Run it locally

Prerequisites: JDK 21 and Docker.

```bash
git clone git@github.com:kumarprince06/clinicq.git
cd clinicq
docker compose up -d                 # PostgreSQL 16 on localhost:5433
cd backend
./mvnw -pl appointment-service spring-boot:run
curl http://localhost:8080/actuator/health   # → {"status":"UP"}
```

Run the tests (Docker must be running; Testcontainers starts its own PostgreSQL):

```bash
cd backend
./mvnw clean verify
```

## Roadmap

| Phase | Delivers | Status |
| --- | --- | --- |
| A. Foundations | Multi-module build, clinic-scoped schema, schedules → slots, JWT auth with roles | In progress |
| B. Fair booking | Atomic holds, idempotent booking, rate limiting, concurrency tests | Planned |
| C. Live queue | Unified queue, rolling-average ETA, SSE + Redis Pub/Sub, doctor-delay alerts | Planned |
| D. Events | Outbox → Kafka → notification-service | Planned |
| E. Waitlist | No-show detection, waitlist offers and claims | Planned |
| F. Production | Metrics, load tests, Docker images, CI, deployment | Planned |

## Performance

Load-test results will be published here once Phase B is built.

## Documentation

| Doc | What it covers |
| --- | --- |
| [PRD](docs/PRD.md) | Problem, users, features, requirements |
| [Architecture](docs/architecture.md) | Services, key flows, cross-cutting concerns |
| [API](docs/api.md) | Endpoints, requests, responses, errors |
| [Database](docs/db-design.md) | Tables, constraints, state machines, indexes |
| [ADRs](docs/adr/README.md) | Why each major technical decision was made |
| [Changelog](CHANGELOG.md) | What changed, session by session |

## License

MIT. See [LICENSE](LICENSE).