# ADR-014: Clinic web app with React, TypeScript and Vite

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-17 |
| Related | ADR-013 (refresh tokens) |

## Context

Clinic staff need a web app for sign-in, clinic selection, doctors, schedules, leaves, staff and role permissions. The backend is a JSON API under `/api/v1` that returns the `ApiResponse` envelope, a 15-minute access token in the body and a refresh token in an HttpOnly cookie scoped to `/api/v1/auth`. The app must stay small: every screen repeats the same few patterns (forms, field errors, banners, toasts, tables), so they should be written once.

## Options considered

1. **Angular.** Complete framework (router, forms, HTTP) built in. Heavier, and a second new language model to learn on top of TypeScript.
2. **Next.js.** React with server rendering. We don't need SEO or server rendering for a logged-in staff app, and it adds a Node server to deploy.
3. **React + TypeScript + Vite (single-page app).** Small, fast dev server, builds to static files any web server can host. We pick the few libraries we need.

For styling: a component library (MUI, Chakra) versus Tailwind versus our own CSS with design tokens.

## Decision

Option 3, with a short list of standard libraries and our own small component set.

- **Libraries:** React Router (pages), TanStack Query (server data: loading, errors, caching, refetch), React Hook Form (forms). Nothing else until a screen needs it.
- **Styling:** Tailwind CSS v4 with our colours and fonts in one `@theme` block, used by our own small components. Not a component library (PrimeReact, MUI): their look would have to be overridden everywhere to match our design.
- **Shared components:** `Button`, `Field`, `Banner`, `Toast`, `Pill`, `Card`, `Modal`/`ConfirmDialog`, `DataTable`, `EmptyState`, `Skeleton`, `AppShell`. Pages only compose them.
- **One API client (`api.ts`):** unwraps `ApiResponse`, sends the access token, and turns errors into one `ApiError` type. Field errors (400 with details) go to the matching `Field`; everything else goes to a `Banner` or toast. Pages don't write their own error handling.
- **Tokens:** the access token lives only in memory (a module variable / React context), never in `localStorage`. On a 401 the client calls `POST /auth/refresh` once, shares that single in-flight refresh with every waiting request, then retries them. If the refresh fails, the user sees "Your login has expired" and goes to sign-in. On page reload the app calls `/auth/refresh` first to get a new access token from the cookie.
- **Same origin:** in development the Vite dev server proxies `/api` to `http://localhost:8080`, so the browser sees one origin and sends the `SameSite=Strict` cookie. In production the built files and the API are served behind one domain (a reverse proxy), so no CORS is needed. CORS is added only if they ever run on different domains.
- **Tooling:** Node 24 LTS (pinned in `.nvmrc`), ESLint, `npm ci` in CI.

## Consequences

- Positive: little code per screen; errors look and behave the same everywhere; tokens can't be read from storage by an XSS bug; no CORS configuration to get wrong.
- Negative / risks: we maintain our own components (accessibility is on us); a reload always costs one refresh call; the access token is lost on reload by design.
- Follow-up work: frontend job in GitHub Actions (lint, type-check, build); reverse-proxy config when we deploy; component tests with Vitest and Testing Library once the shared components exist.
