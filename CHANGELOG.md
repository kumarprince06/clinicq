## Session 2 · 2026-12-10

**Build**
- Moved Java services under `backend/` with a parent POM (`clinicq-parent`); `appointment-service` is its first module, and `frontend/` will sit beside it
- Added datasource configuration (`open-in-view: false`, Hibernate `validate`)
- Local PostgreSQL moved to port 5433 so it can run alongside other projects

**Product direction**
- Focused ClinicQ on three headline features: a self-correcting live queue, waitlist auto-fill for freed slots, and fair booking at release time
- Added multi-clinic support (shared schema, `clinic_id` per row)
- Rewrote README, PRD, architecture, API and database design; added ADR-004 to ADR-008; removed the user-research plan