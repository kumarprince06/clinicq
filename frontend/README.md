# ClinicQ web app

React + TypeScript + Vite, styled with Tailwind CSS. Decisions: [ADR-014](../docs/adr/ADR-014-frontend-stack.md).

## Run

```bash
nvm use          # Node 24 from .nvmrc
npm install
npm run dev      # http://localhost:5173
```

The backend must run on `http://localhost:8080`. Vite forwards `/api` there, so the browser sees one origin (no CORS, and the refresh cookie is sent).

## Scripts

| Command | What it does |
| --- | --- |
| `npm run dev` | Dev server with hot reload |
| `npm run lint` | ESLint |
| `npm run build` | Type-check, then build to `dist/` |

## Structure

```
src/
├── app/            router, app-wide pages (404)
├── components/ui/  shared components: Button, Field, PasswordField, Banner, Toast, PageLoader
├── features/       one folder per feature (auth, doctors, …), like the backend packages
├── lib/            api client, form error helper, cn()
└── styles/         Tailwind and design tokens (@theme)
```

## Conventions

- All requests go through `lib/api.ts`. It unwraps `ApiResponse`, throws `ApiError`, and refreshes the access token once on a 401.
- The access token is kept in memory only. A reload restores the session from the HttpOnly refresh cookie.
- Field errors show under the field; problems with the whole form show in a `Banner`; finished actions show a toast.