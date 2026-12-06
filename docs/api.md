# API

> Draft contract. Write the endpoint here **before** you code it (Session 2), then keep it in sync. Swagger UI becomes the live version later.

## Conventions

- Base path: `/api/v1`
- Auth: `Authorization: Bearer <JWT>` on everything except register, login and public search
- Money-changing / booking calls require an `Idempotency-Key` header (8–64 characters)
- Errors use RFC 7807 `application/problem+json`:

```json
{
  "type": "https://clinicq.example/errors/slot-unavailable",
  "title": "Slot unavailable",
  "status": 409,
  "detail": "Slot 2026-12-20T10:15 for doctor 42 is already held.",
  "instance": "/api/v1/holds"
}
```

## Endpoints

| Method | Path | Who | Purpose | Status |
| --- | --- | --- | --- | --- |
| POST | /auth/register | Public | Create a patient account | Planned |
| POST | /auth/login | Public | Get a JWT | Planned |
| GET | /doctors?specialty=&area=&date= | Public | Search doctors | Planned |
| GET | /doctors/{id}/slots?date= | Public | Available slots | Planned |
| POST | /holds | Patient | Hold a slot for 5 minutes | Planned |
| POST | /appointments | Patient | Confirm a held slot (Idempotency-Key) | Planned |
| GET | /appointments/me | Patient | My appointments | Planned |
| DELETE | /appointments/{id} | Patient | Cancel | Planned |
| POST | /tokens | Patient | Walk-in token for today | Planned |
| GET | /queues/{doctorId}/me | Patient | My position and expected wait | Planned |
| GET | /queues/{doctorId}/stream | Patient | Live position (SSE) | Planned |
| POST | /queues/{doctorId}/next | Doctor | Call the next patient | Planned |
| POST | /admin/doctors | Clinic admin | Add a doctor | Planned |
| PUT | /admin/doctors/{id}/schedule | Clinic admin | Weekly schedule | Planned |
| POST | /admin/doctors/{id}/leaves | Clinic admin | Block leave / holiday | Planned |

TODO: for each endpoint as you build it, add a section with the request body, response body, status codes and one example.

### Example: POST /holds

Request:
```json
{ "doctorId": 42, "slotStart": "2026-12-20T10:15:00" }
```

Responses:
- `201 Created`: `{ "holdId": "…", "expiresAt": "2026-12-20T10:05:00" }`
- `409 Conflict`: slot already held or booked
- `429 Too Many Requests`: rate limit hit
