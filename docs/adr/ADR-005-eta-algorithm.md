# ADR-005: Queue order with bounded priority, and ETA from a rolling average

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-10 |

## Context

Patients need an expected wait they can trust enough to leave home by. Fixed slot times drift as soon as the doctor runs late or consultations take longer than planned. Booked and walk-in patients share one doctor, and reception needs to move elderly or urgent patients ahead without others waiting indefinitely.

## Queue order

Each queue entry gets a score:

```
score = arrival minute − (priority ? 20 : 0)
```

- A booked patient's arrival is their slot time if they check in before it, otherwise their check-in time.
- A walk-in's arrival is when they took the token.
- The queue is sorted by score. Priority moves someone ahead of at most 20 minutes' worth of arrivals, so no patient is skipped indefinitely (no starvation).

## ETA

For the patient at position *p* (1 = next):

```
eta = now + delay + max(0, avg − elapsedOfCurrent) + (p − 1) × avg
avg = α × lastDuration + (1 − α) × avg        (α = 0.3, after each consultation)
```

- `avg` starts at the doctor's `default_consult_minutes` and adapts as consultations finish (exponentially weighted moving average).
- `delay` is the doctor's reported delay, cleared when the next consultation starts.
- Recalculated on check-in, walk-in, call-next, consultation end and delay reports.
- Confidence is `LOW` until 3 consultations are done today.

## Options considered

1. **Fixed slot times.** Simple, but wrong as soon as anything runs late.
2. **Simple average of today's durations.** Reacts slowly when the pace changes mid-session.
3. **Median of recent durations.** Robust to outliers, but needs a window and is harder to update incrementally.
4. **Exponentially weighted moving average.** Reacts to recent pace, ignores old data gradually, updates in O(1).
5. **Machine-learning prediction.** Needs history and features this project doesn't have.

## Decision

Option 4, with the bounded priority score above. Both are simple enough to explain in one sentence and to unit test exhaustively.

## Consequences

- ETAs self-correct during the day; one unusually long consultation moves the estimate but doesn't dominate it.
- `doctor_days` stores the running average so a restart doesn't lose it.
- The 20-minute boost and α = 0.3 are configuration values that could be tuned with real data.