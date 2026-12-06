# API

| Field | Value |
| --- | --- |
| Status | Contract v0.1. Every endpoint is **Planned** until its session ships; Swagger UI becomes the live reference |
| Last updated | 2026-12-06 |

## 1. Conventions

- **Base path:** `/api/v1`
- **Format:** JSON; times in ISO-8601 (`2026-12-20T10:15:00+05:30`); money in paise (integer)
- **Auth:** `Authorization: Bearer <JWT>` on every endpoint except register, login and public search
- **Idempotency:** `POST /holds`, `POST /appointments` and `POST /tokens` require an `Idempotency-Key` header (8–64 letters, digits or hyphens). Repeating a request with the same key returns the original response; the same key with a different body returns `422`.
- **Pagination:** `?page=0&size=20` (max 100). Responses wrap results as `{ "items": [...], "page": 0, "size": 20, "total": 57 }`
- **Errors:** RFC 7807 `application/problem+json` with a stable `code`:

```json
{
  "type": "https://clinicq.dev/errors/slot-unavailable",
  "title": "Slot unavailable",
  "status": 409,
  "detail": "Slot 2026-12-20T10:15 for doctor 42 is already held or booked.",
  "instance": "/api/v1/holds",
  "code": "SLOT_UNAVAILABLE"
}
```

### Error codes

| HTTP | code | When |
| --- | --- | --- |
| 400 | `VALIDATION_FAILED` | Body or query fails validation (field errors listed in `errors`) |
| 400 | `IDEMPOTENCY_KEY_REQUIRED` | Missing or malformed `Idempotency-Key` |
| 401 | `UNAUTHENTICATED` | Missing, expired or invalid token |
| 403 | `FORBIDDEN` | Role or ownership check failed |
| 404 | `NOT_FOUND` | Resource doesn't exist or isn't visible to the caller |
| 409 | `SLOT_UNAVAILABLE` | Slot already held or booked |
| 409 | `HOLD_EXPIRED` | Confirming a hold after its 5 minutes ran out |
| 409 | `CANCELLATION_CLOSED` | Cancelling after the cut-off |
| 422 | `IDEMPOTENCY_KEY_REUSED` | Same key, different request |
| 429 | `RATE_LIMITED` | Too many requests; see `Retry-After` |

## 2. Endpoint summary

| Method | Path | Role | Purpose | Session |
| --- | --- | --- | --- | --- |
| POST | /auth/register | Public | Create a patient account | 11 |
| POST | /auth/login | Public | Get an access token | 11 |
| GET | /doctors | Public | Search doctors | 9 |
| GET | /doctors/{id}/slots | Public | Free slots for a date | 9 |
| POST | /holds | Patient | Hold a slot for 5 minutes | 13 |
| DELETE | /holds/{slotId} | Patient | Release a hold early | 13 |
| POST | /appointments | Patient | Confirm a held slot | 15 |
| GET | /appointments/me | Patient | My appointments | 12 |
| DELETE | /appointments/{id} | Patient | Cancel | 15 |
| POST | /tokens | Patient | Walk-in token for today | 22 |
| GET | /queues/{doctorId}/me | Patient | My position and expected wait | 22 |
| GET | /queues/{doctorId}/stream | Patient | Live position (Server-Sent Events) | 22 |
| GET | /queues/{doctorId} | Doctor | Today's queue | 22 |
| POST | /queues/{doctorId}/next | Doctor | Call the next patient | 22 |
| POST | /admin/clinics/{clinicId}/doctors | Clinic admin | Add a doctor | 8 |
| PUT | /admin/doctors/{id}/schedule | Clinic admin | Set the weekly schedule | 8 |
| POST | /admin/doctors/{id}/leaves | Clinic admin | Block a leave or holiday | 8 |

## 3. Endpoint details

### Auth

**POST /auth/register**
```json
// request
{ "fullName": "Asha Verma", "email": "asha@example.com", "phone": "+919800000000", "password": "S3cure!pass" }
// 201 Created
{ "id": 101, "fullName": "Asha Verma", "email": "asha@example.com", "role": "PATIENT" }
```
Errors: `400 VALIDATION_FAILED`, `409` if the email is already registered.

**POST /auth/login**
```json
// request
{ "email": "asha@example.com", "password": "S3cure!pass" }
// 200 OK
{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 900 }
```
Errors: `401 UNAUTHENTICATED` (same message for wrong email or wrong password).

### Search

**GET /doctors?specialty=dermatology&area=Koramangala&date=2026-12-20&page=0&size=20**
```json
// 200 OK
{
  "items": [
    { "id": 42, "fullName": "Dr. R. Iyer", "specialty": "Dermatology",
      "clinic": { "id": 7, "name": "CarePlus Clinic", "area": "Koramangala" },
      "freeSlotsOnDate": 6 }
  ],
  "page": 0, "size": 20, "total": 1
}
```

**GET /doctors/{id}/slots?date=2026-12-20**
```json
// 200 OK
{ "doctorId": 42, "date": "2026-12-20",
  "slots": [ { "id": 9001, "startsAt": "2026-12-20T10:00:00+05:30", "endsAt": "2026-12-20T10:15:00+05:30" } ] }
```
Only `AVAILABLE` slots (and `HELD` slots whose hold has expired) are returned.

### Booking

**POST /holds** · header `Idempotency-Key`
```json
// request
{ "slotId": 9001 }
// 201 Created
{ "slotId": 9001, "status": "HELD", "expiresAt": "2026-12-20T09:05:00+05:30" }
```
Errors: `409 SLOT_UNAVAILABLE`, `429 RATE_LIMITED`.

**DELETE /holds/{slotId}** → `204 No Content`. A hold lives on the slot itself, so it is addressed by slot ID. Releasing someone else's hold returns `404`.

**POST /appointments** · header `Idempotency-Key`
```json
// request
{ "slotId": 9001 }
// 201 Created
{ "id": 5501, "slotId": 9001, "doctorId": 42, "startsAt": "2026-12-20T10:00:00+05:30",
  "status": "CONFIRMED", "paymentMode": "ONLINE" }
```
Errors: `409 HOLD_EXPIRED`, `409 SLOT_UNAVAILABLE`, `422 IDEMPOTENCY_KEY_REUSED`.

**GET /appointments/me?page=0&size=20** → paginated list of the caller's appointments, newest first.

**DELETE /appointments/{id}** → `204 No Content`; the slot returns to `AVAILABLE`. Errors: `409 CANCELLATION_CLOSED` (less than 1 hour before the slot), `404`.

### Queue

**POST /tokens** · header `Idempotency-Key`
```json
// request
{ "doctorId": 42 }
// 201 Created
{ "tokenNo": 17, "doctorId": 42, "date": "2026-12-20", "position": 5, "expectedWaitMinutes": 50 }
```

**GET /queues/{doctorId}/me**
```json
// 200 OK
{ "doctorId": 42, "position": 3, "expectedWaitMinutes": 30, "nowServing": "Token 14" }
```

**GET /queues/{doctorId}/stream** · `Accept: text/event-stream`
```text
event: position
data: {"position":2,"expectedWaitMinutes":20}
```
The server sends an event whenever the queue moves, plus a heartbeat every 15 seconds.

**GET /queues/{doctorId}** (doctor) → today's ordered queue: `[{ "position": 1, "patientName": "...", "type": "BOOKED", "slotTime": "10:00" }, ...]`

**POST /queues/{doctorId}/next** (doctor) → `200 OK` with the patient now being served; waiting patients get updates over SSE.

### Administration

**POST /admin/clinics/{clinicId}/doctors**
```json
{ "fullName": "Dr. R. Iyer", "specialty": "Dermatology", "avgConsultMinutes": 10 }
```
→ `201 Created` with the doctor.

**PUT /admin/doctors/{id}/schedule**
```json
{ "slotMinutes": 15,
  "days": [ { "dayOfWeek": "MONDAY", "start": "10:00", "end": "13:00" },
            { "dayOfWeek": "MONDAY", "start": "17:00", "end": "20:00" } ] }
```
→ `200 OK`. Slots are generated for the next 14 days.

**POST /admin/doctors/{id}/leaves**
```json
{ "fromDate": "2026-12-25", "toDate": "2026-12-26", "reason": "Holiday" }
```
→ `201 Created`. Free slots in that range become `BLOCKED`; existing appointments are listed in the response so the clinic can contact those patients.
