# Changelog

One entry per session. Newest first.

## Session 14 · 2026-12-24

**Fair booking (ADR-003, ADR-015)**
- Flyway V5: slot hold columns, `appointments` (one live appointment per slot via a partial unique index), `idempotency_keys`.
- Hold a slot for 5 minutes with one atomic update; one hold per patient; release.
- `Idempotency-Key` on holds and bookings: replayed responses, 400 without a key, 422 for a reused key.
- Confirm a hold as an appointment (pay at clinic); rules: 1 per doctor per day, 3 upcoming.
- Cancel until 2 hours before; `GET /me/appointments`; job that frees expired holds every minute.
- ADR-003 accepted: 1,000 concurrent holds of one slot, exactly one wins.

**Docs**
- ADR-015 patient booking flow; api.md error and pagination format match `ApiResponse`.

## Session 13 · 2026-12-18

**Clinic web app (ADR-014)**
- New `frontend/`: React 19, TypeScript, Vite, Tailwind CSS v4 with the ClinicQ teal theme.
- Shared components: `Button`, `Field`, `PasswordField`, `Banner`, toasts, `PageLoader`.
- One API client: unwraps `ApiResponse`, turns failures into `ApiError`, keeps the access token in memory, shares a single refresh between requests that get a 401.
- Sign in with client and server validation messages; session restored on reload from the refresh cookie; clinic picker; sign out; 404 page.
- Vite proxies `/api` to the backend, so no CORS is needed.
- Clinic signup page (clinic and first admin in one form; logged in straight away).
- App shell: sidebar with role-based navigation, clinic switcher, user menu; mobile menu.
- Doctors list with TanStack Query: Active/Inactive filter, paging, loading skeletons, empty and error states.
- Add doctor dialog (native `<dialog>`), with the list refreshed after saving.
- Shared components: `DataTable`, `Pill`, `EmptyState`, `Modal`, `SelectField`, `PageHeader`.
- Doctor detail page: weekly schedule editor (per-block overlap and slot-length errors before saving), leaves (add, cancel with confirmation), activate and deactivate.
- Staff page: invite by email, resend invitation, inline role change, remove with confirmation. Accept-invite page for invited staff (expired links explained).
- Role permissions grid: per-role checkboxes grouped by area, admin column and admin-only rows locked, unsaved-changes bar with save and discard.
- `/login` redirects to `/signin` (the backend's "added to a clinic" email links there).
- `cn()` uses `tailwind-merge`, so a class passed through `className` really overrides the component's own.
- Shared components: `ConfirmDialog`.

**API**
- `GET /specialties` (public): every specialty with its code and display name, for dropdowns.

**CI**
- New job "Frontend lint and build" (Node from `frontend/.nvmrc`, `npm ci`, lint, build).

## Session 12 · 2026-12-17

**Refresh tokens (ADR-013)**
- Access tokens now last 15 minutes. Every login path also sets a refresh token in an HttpOnly, Secure, SameSite=Strict cookie (7 days, renewed on every use).
- `POST /auth/refresh`: new access token and a rotated refresh cookie. Reusing an old refresh token revokes the whole login (theft detection).
- `POST /auth/logout`: ends the login and deletes the cookie.
- Each refresh reloads membership and permissions: removed staff get an account token, permission changes apply within 15 minutes.
- Flyway V4: `refresh_tokens` (only SHA-256 hashes stored).

**Tests**
- `RefreshTokenApiTest`: cookie attributes, rotation, reuse detection, expiry, logout (one login only), removed staff, permission changes.

## Session 11 · 2026-12-17

**Role permissions**
- `GET /clinics/{clinicId}/role-permissions`: each role's permissions, plus every permission with admin-only ones marked.
- `PUT /clinics/{clinicId}/role-permissions/{role}`: replace what DOCTOR or RECEPTIONIST may do. CLINIC_ADMIN can't be edited; admin-only permissions can't be granted (422). Changes apply at the next login or clinic selection.

**Cleanup**
- Removed commented-out code in `AuthService.login`.

## Session 10 · 2026-12-16

**Security**
- Every endpoint is closed by default; public ones are listed explicitly.
- Clinic endpoints check the token's clinic and a permission (`@RequiresPermission`); wrong clinic or missing permission → 403.
- 401 responses use the `ApiResponse` format.

**Tests**
- Real-token test helpers (admin, staff); access rules tested per role.

## Session 9 · 2026-12-16

**Invitations**
- Admins add staff by email. New people get a one-time invitation link (72 hours, SHA-256 hashed, URL-safe). People who already have an account get an "added" notice.
- Resend invitation (the old link stops working) and accept invitation (sets the password and logs in).

**Email**
- `EmailSender` interface with a logging sender (dev, tests) and an SMTP sender (Brevo relay).
- Emails are sent after the transaction commits, as plain text plus HTML, with all user text escaped.

**Fixes**
- Invitation tokens use URL-safe Base64, because `+` in a link was read as a space.

## Session 8 · 2026-12-16

**API**
- Clinic signup: public `POST /clinics` creates the clinic, its first admin, the admin's membership and default
  DOCTOR/RECEPTIONIST permissions in one transaction, and logs the admin in to the new clinic (PR #26)
- Staff: list a clinic's staff (`ACTIVE` or `INVITED`), change a member's role, remove a member (the account stays);
  a clinic can never lose its last admin (PR #27)

**Security and data**
- The last-admin check locks the admin rows (`SELECT … FOR UPDATE`), so two concurrent demotions can't leave a clinic with no admin
- Staff list loads members and their accounts in one query (`join fetch`, no N+1)

**Docs**
- Account emails will go through an `EmailSender` interface: a logging sender in development and tests, Brevo's HTTP API in production; no SMTP or Mailpit (ADR-012)
- `PUT /clinics/{clinicId}/staff/{userId}/role` added to api.md

## Session 7 · 2026-12-15

**API**
- Bookable slots: stored per doctor and day, generated hourly by an idempotent job, released at the clinic's release time minus the booking window; `GET /clinics/{clinicId}/doctors/{doctorId}/slots?date=` (PR #22, #23)
- Accounts and tokens: register, log in, pick a clinic, and `GET /auth/me` under `/auth`; JWT (HS256, 1 hour) with clinic, role and permissions in clinic tokens (PR #25)
- One person can work at several clinics with a different role at each (`clinic_memberships`); login returns a clinic token directly when there is only one

**Security**
- Passwords hashed with BCrypt; at least 8 characters and not a common password
- 5 wrong passwords lock an account for 15 minutes; the failure count survives the 401 (`noRollbackFor`)
- One message for unknown email, wrong password and invited users, with equal timing, so accounts can't be discovered
- Bearer tokens checked by Spring Security on protected endpoints; 401 and 403 in the `ApiResponse` format
- JWT secret only from `CLINICQ_JWT_SECRET`; the app refuses to start without a 32+ character secret

**Docs**
- Auth with clinic memberships, invitations and per-clinic permissions: PRD v0.5, db-design, api.md, ADR-012 (PR #24)
- Refresh tokens planned right after the auth phase: staff work full shifts

## Session 6 · 2026-12-13

**Tests and tooling**
- 92 integration tests for clinic, doctor, schedule and leave APIs against real PostgreSQL (Testcontainers): tenant isolation, flush-order replace, clinic-timezone rules (PR #18)
- Swagger UI and OpenAPI docs with springdoc, plus a docs test (PR #19)
- GitHub Actions CI runs the build and all tests on every PR and on main; Qodana static analysis (PR #20)
- Removed the unused Kotlin build setup; each step now compiles once

**Docs**
- AI assistance planned: PRD F6, user stories US-19 to US-24, ADR-011 (PR #17)

## Session 5 · 2026-12-13

**API**
- Weekly schedule: GET and PUT (full replace) under `/clinics/{clinicId}/doctors/{doctorId}/schedule`; same-day blocks can't overlap and must divide into whole slots (PR #14)
- Doctor leaves: add, list upcoming (future and ongoing), cancel; a leave can't end in the past (clinic's timezone), can't overlap another, and an ended leave can't be cancelled

**Docs**
- Doctor unavailability flow (ADR-009) and WhatsApp-only notifications (ADR-010) (PR #13)
- Admin/receptionist role split, `RECEPTIONIST` in db-design and architecture, schedule endpoints in api.md (PR #15)

## Session 4 · 2026-12-12

**API**
- All endpoints served under `/api/v1`, set once in `WebConfig` with a path prefix (PR #11)
- Doctor API: add, get, paged list (by specialty and active state), update, activate and deactivate, nested under `/clinics/{clinicId}/doctors`
- Every doctor lookup is scoped to the clinic (`findByIdAndClinicId`), so another clinic's doctor is "not found"

**Fixes**
- `WebConfig` used `@Configurable` instead of `@Configuration`, so the `/api/v1` prefix was not applied
- New doctors were saved inactive (`boolean` default); they now default to active

**Docs**
- PRD v0.3: F4 doctor-unavailability handling and F5 WhatsApp-only notifications; user stories US-15 to US-18
- ADR-009 (cancel, notify and prioritise rebooking on doctor leave) and ADR-010 (WhatsApp as the only notification channel)

## Session 3 · 2026-12-11

**Database**
- V1 migration: clinics, users, doctors, schedules and leaves, with composite foreign keys for clinic isolation (PR #7)

**Domain**
- JPA entities with a shared `BaseEntity`, rich methods instead of setters, and `Role` and `Specialty` enums (PR #8)

**API**
- Clinic API: create, get, paged search by city and area, update details, update booking policy (PR #9)
- One response envelope (`ApiResponse`, `PageResponse`) and a global exception handler: 400, 404, 422, and 500 only for real bugs
- Fixed: Hibernate UTC setting now applied; removed a duplicate `DayOfWeek` enum (PR #10)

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