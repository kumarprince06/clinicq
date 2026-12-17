# ADR-013: Refresh tokens with rotation, in an HttpOnly cookie

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-17 |
| Updates | ADR-012 (token lifetime) |

## Context

ADR-012 issues 1-hour access tokens and no refresh tokens. Clinic staff work full shifts, so they would log in several times a day. Making access tokens longer is worse: JWTs can't be revoked, so a stolen token would work for hours, and permission changes or removed staff would take hours to apply. The first client is a browser app (React), where anything JavaScript can read can be stolen by an XSS bug.

## Options considered

1. **Long-lived access tokens.** Simple, but a leaked token can't be stopped, and changes apply slowly.
2. **Refresh token as a JWT.** Stateless, but it can't be used only once or revoked without storing it anyway.
3. **Opaque refresh token, stored hashed, rotated on every use.** Revocable, single-use, and reuse can be detected.

For delivery to the browser: in the JSON body (the app stores it, usually in `localStorage`, readable by XSS) versus an HttpOnly cookie (JavaScript can't read it).

## Decision

Option 3, delivered in an HttpOnly cookie.

- **Lifetimes:** access token (JWT, unchanged otherwise) **15 minutes**. Refresh token **7 days, renewed on every use** (an idle limit, not counted from login).
- **Refresh token:** 32 random bytes, URL-safe Base64. Only its SHA-256 hash is stored, in `refresh_tokens` (user, family, clinic, hash, expiry, used, revoked).
- **Delivery:** cookie `clinicq_refresh`, `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api/v1/auth`, `Max-Age` 7 days. It is never in a response body. The access token stays in the app's memory.
- **Issued by:** signup, register, login, accept-invite and select-clinic, together with the access token.
- **Rotation:** `POST /auth/refresh` marks the presented token used and returns a new access token and a new refresh cookie in the same family (one family = one login).
- **Reuse detection:** a used or revoked refresh token presented again means a copy exists. The whole family is revoked, and the caller gets 401 and must log in.
- **Fresh data on refresh:** each refresh reloads the user and, for a clinic token, the membership and the role's current permissions. A locked account gets 401. Removed staff get an account token without the clinic.
- **Logout:** `POST /auth/logout` revokes the family and clears the cookie.
- **CSRF:** `SameSite=Strict` keeps the cookie off cross-site requests, and CORS stops other sites reading the response, so cookie-based refresh can't be abused from another site. Other endpoints don't use cookies.

## Consequences

- Positive: staff stay logged in through shifts and weekends; a stolen access token works for at most 15 minutes; permission changes and staff removal apply within 15 minutes; real logout.
- Positive: XSS can't read the refresh token; a stolen refresh token is detected the first time both copies are used.
- Negative: one table and a write per refresh (every 15 minutes per active user). Acceptable at clinic scale.
- Negative: the browser app must call refresh when the access token expires, and share an origin with the API (a Vite proxy in development, the same domain in production).
- Later, not now: "log out all devices", an absolute limit per login (for example 30 days), and a job that deletes old rows.