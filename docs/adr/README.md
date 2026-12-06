# Architecture Decision Records (ADRs)

An ADR records **one** important technical decision: the context, the options, what was chosen and the trade-offs. Interviewers love them because they show *why*, not just *what*.

## When to write one

Write an ADR when a decision is hard to reverse or an interviewer could ask "why did you do it this way?": a database, a locking strategy, sync vs async communication, an auth approach, a library that shapes the code.

## How

1. Copy `ADR-000-template.md` to `ADR-<next number>-<short-name>.md`.
2. Status starts as **Proposed**, becomes **Accepted** when implemented, or **Superseded by ADR-xxx** when replaced. Never delete an old ADR.
3. Keep it to one page.
4. Add it to the index below in the same commit.

## Index

| ADR | Decision | Status |
| --- | --- | --- |
| [001](ADR-001-monorepo.md) | One repository with a Maven module per service | Accepted |
| [002](ADR-002-postgresql-flyway.md) | PostgreSQL with Flyway migrations | Accepted |
| [003](ADR-003-slot-locking.md) | How to prevent double booking of a slot | Proposed |
