# ADR-004: Multi-tenancy with a shared schema, `clinic_id` and Hibernate `@TenantId`

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-10 |

## Context

One ClinicQ deployment serves many clinics. A clinic's staff must never see another clinic's patients, queues or schedules. Patients, though, are platform-wide users who can book at any clinic.

## Options considered

1. **Database per clinic.** Strongest isolation, but expensive to run and migrate as clinics grow.
2. **Schema per clinic.** Good isolation, but every migration runs once per clinic and connection handling gets complex.
3. **Shared schema with a `clinic_id` column.** Cheapest and simplest to run; isolation depends on every query filtering by clinic.
4. **Option 3 plus PostgreSQL row-level security.** Strong isolation in the database, but more setup and harder to debug.

## Decision

Option 3, with the filter enforced by Hibernate's `@TenantId` on clinic-owned entities rather than by hand. A request filter resolves the current clinic: from the path for patients, and from the JWT `clinic_id` claim for staff (which must match the path). Patients' own records (`users`, `me/...` routes) are not clinic-scoped.

## Consequences

- Forgetting a `WHERE clinic_id = ?` can't leak data for entities using `@TenantId`.
- Native SQL (conditional updates, reports) must include `clinic_id` explicitly; integration tests check cross-clinic access returns 404.
- Row-level security can be added later as defence in depth without changing the schema.