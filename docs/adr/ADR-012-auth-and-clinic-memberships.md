# ADR-012: Authentication, clinic memberships and clinic-scoped tokens

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-14 |
| Updated | 2026-12-16: email delivery over SMTP instead of Brevo's HTTP API |
| Updated | 2026-12-17: token lifetime and refresh tokens, see ADR-013 |

## Context

ClinicQ needs logins for patients and clinic staff. In India many doctors work at several clinics (for example clinic 1 on Monday mornings and clinic 7 in the evenings), sometimes with a different role at each, such as admin of their own clinic. The V1 schema gave each staff user one `clinic_id` and one `role`, and made `doctors.user_id` unique, so such a doctor would need a separate login per clinic. Staff must never see or change another clinic's data, and clinic admins must not handle anyone else's password. Clinics differ in what they let receptionists and doctors do. The API is used by mobile and web clients, and must run on several instances later.

## Options considered

1. **One clinic per staff user** (V1 as is). Simple, but a multi-clinic doctor needs several logins, and fixing it later would mean reworking login, tokens and tests.
2. **Memberships, with a token that lists every clinic.** One login; the URL decides the clinic. The token grows with the number of clinics, and a client can mix clinics' data by mistake.
3. **Memberships, with a clinic picked after login.** One login; staff pick a clinic and get a token for that clinic only. Matches how staff think ("I'm at clinic 7 now") and keeps the rule that the token's `clinic_id` matches the path.

For tokens: server sessions (state on the server, harder to scale) versus stateless JWTs (verified by signature, any instance can check them). For staff onboarding: a temporary password sent by email versus a one-time link to set a password. For authorization: fixed roles checked in code, permissions mapped in code, or per-clinic permissions editable by admins.

## Decision

Option 3, with stateless JWTs.

- **Users and memberships:** `users` holds one row per person (no role, no clinic). `clinic_memberships (user_id, clinic_id, role)` holds each job, unique per user and clinic. Roles: `DOCTOR`, `RECEPTIONIST`, `CLINIC_ADMIN`. Any user can book as a patient, so there is no patient membership.
- **Login:** returns a token without a clinic plus the list of memberships. `POST /auth/select-clinic` returns a token for one clinic (`clinic_id`, `role`, permissions). With exactly one membership, login returns that clinic's token directly.
- **Tokens:** JWT signed with HS256 using a secret from configuration (at least 32 bytes, never committed), valid for 15 minutes, renewed with a refresh token (ADR-013). Claims: `sub` (user id), and for clinic tokens `clinic_id`, `role` and the role's permissions. Issued and verified with Spring Security's OAuth2 resource server support (`JwtEncoder`/`JwtDecoder`), not a custom filter.
- **Authorization model:** role-based access with fine-grained permissions. The list of permissions is a `Permission` enum in code. Each clinic has its own role-to-permissions mapping in `clinic_role_permissions`, seeded from defaults in code at signup; admins can change the permissions of `DOCTOR` and `RECEPTIONIST`. `CLINIC_ADMIN` always has every permission and can't be edited, so a clinic can't lock itself out. Endpoints check permissions, never roles.
- **Passwords:** BCrypt through `DelegatingPasswordEncoder`; at least 8 characters and not a very common password. An account is locked for 15 minutes after 5 failed logins in a row.
- **Clinic signup:** `POST /clinics` is public and creates the clinic, the admin user, the `CLINIC_ADMIN` membership and the default permissions in one transaction.
- **Staff:** a clinic admin adds staff by email; an existing account is reused. A clinic can't remove or demote its last admin. Removing staff deletes the membership, not the account.
- **Invitations:** a new staff member gets an email with a one-time link (a random 32-byte token) to set their own password; only the token's SHA-256 hash is stored. The link stays valid until the password is set or 72 hours pass; opening it must not use it up, because email security scanners open links automatically, so only the `POST` that sets the password does. Resending cancels the previous link. An existing user gets a "you were added to this clinic" email instead. Emails are sent after the transaction commits. The same token mechanism will serve password resets. Emails go through an EmailSender interface, chosen with clinicq.email.provider. log is the default for development, tests and CI: nothing is sent, and integration tests capture the emails to read the links. It must never be used in production, because the log would contain one-time links. smtp sends through Spring's JavaMailSender over SMTP, by default Brevo's relay (smtp-relay.brevo.com:587, STARTTLS required; free plan: 300 emails a day). The SMTP login, key and sender address come from SMTP_USERNAME, SMTP_PASSWORD and MAIL_FROM and are never committed. Each email has a plain-text and an HTML version, and all user-typed text in the HTML is escaped. Tokens are URL-safe Base64 so they survive being put in a link. We considered Brevo's HTTP API (HTTPS on port 443, clearer errors) and chose SMTP so the app isn't tied to one vendor's API: any SMTP relay works by changing host and credentials. No local mail server (Mailpit).
- **Isolation:** for clinic-scoped staff endpoints, a token whose `clinic_id` differs from the path gets 403, as does a token without the needed permission. Public reads (clinics, doctors, slots) need no token.
- **Errors:** 401 and 403 use the standard `ApiResponse` envelope.

## Consequences

- Positive: one login per person; a doctor at several clinics with a different role at each; data from two clinics can't mix in one session.
- Positive: admins never handle passwords; invitation links are single-use, expire, and are useless if the database leaks.
- Positive: clinics can tailor what doctors and receptionists may do without code changes.
- Positive: stateless tokens work across instances without a session store.
- Negative: a token can't be revoked before it expires, and permission changes apply only when the next token is issued (login or clinic selection, at most 1 hour). Mitigation: short lifetime; refresh tokens, revocation or per-request permission loading can come later.
- Negative: switching clinics needs a new token (one extra call).
- Negative: the PRD non-goal on email is narrowed to appointment notifications; account emails need an SMTP provider at deployment (Brevo's free relay; development only logs emails).
  Risk: some hosts block outgoing SMTP port 587, and Brevo's "Authorised IPs" setting must allow the server's IP (or be turned off). Check both before deploying; switching to an HTTP API sender is a single new EmailSender class if a host blocks SMTP.
- Follow-up: V3 migration (memberships, account tokens, role permissions; users lose role and clinic_id, gain lockout columns, and password_hash becomes nullable; doctors.user_id is no longer unique). Later: stop one person's schedules overlapping across clinics, a personal leave that applies to all their clinics, and password reset using the token mechanism.
- Refresh tokens with rotation are decided in ADR-013 (15-minute access tokens, 7-day sliding refresh tokens in an HttpOnly cookie).c staff work full shifts, so re-login every hour is not acceptable. Refresh tokens with rotation → ADR-013.