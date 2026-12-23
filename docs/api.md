# API

| Field | Value |
| --- | --- |
| Version | 0.2 (contract; endpoints are Planned until their phase ships) |
| Last updated | 2026-12-10 |

## 1. Conventions

- Base path `/api/v1`. Clinic-scoped routes start with `/clinics/{clinicId}`.
- JSON; times in ISO-8601 with offset; money in paise.
- `Authorization: Bearer <JWT>` except clinic signup, register, login, accepting an invitation and public reads. Staff with several clinics call `/auth/select-clinic` after login to get a token for one clinic; that token's `clinic_id` must match `{clinicId}` in the path, and the token's permissions must include the one the endpoint needs.
- A missing, invalid or expired token gets `401`. A clinic token for another clinic, or one without the permission the endpoint needs, gets `403`. Both use the `ApiResponse` error format.
- Access tokens last 15 minutes. Signup, register, login, accept-invite and select-clinic also set the refresh token as an HttpOnly cookie (`clinicq_refresh`, `Path=/api/v1/auth`, 7 days, renewed on every refresh). It never appears in a response body. When the access token expires, call `POST /auth/refresh`; a `401` there means log in again.
- `Idempotency-Key` (8–64 chars) is required on holds, bookings, walk-in tokens and offer claims. Same key + same body returns the original response; same key + different body returns `422`. 
- A replayed response carries the header `Idempotent-Replayed: true`. Keys are kept for 24 hours; 5xx responses aren't stored, so they can be retried.
- Pagination: `?page=0&size=20` (max 100) → `data` is `{ "content": [...], "page": 0, "size": 20, "totalElements": 57, "totalPages": 3 }`.
- Errors use the same `ApiResponse` envelope: `success: false`, a `message` for people, and `errors: [{ "field", "message" }]` for validation failures.
- Hold and confirm are rate-limited per user (10/min) and per IP (60/min); over the limit → `429` with `Retry-After`.

```json
{ "success": false, "message": "This slot was just taken. Please choose another.", "data": null,
  "errors": null, "timestamp": "2026-12-23T16:10:00Z" }
```

| HTTP | When |
| --- | --- |
| 400 | Invalid body or query, or a missing or malformed `Idempotency-Key` |
| 401 | Missing, invalid or expired token |
| 403 | Another clinic's token, or missing the permission |
| 404 | Not found, or not visible to the caller |
| 409 | Slot already held, offered or booked; not released yet; hold expired; offer lost |
| 422 | Breaks a business rule (e.g. booking limit), or the same `Idempotency-Key` with a different request |
| 429 | Too many requests; see `Retry-After` |

## 2. Endpoints

| Method | Path | Access | Purpose | Phase |
| --- | --- | --- | --- | --- |
| POST | /clinics | Public | Clinic signup: the clinic and its first admin | A |
| POST | /auth/register | Public | Create an account (any account can book as a patient) | A |
| POST | /auth/login | Public | Get a token and the user's clinic memberships | A |
| POST | /auth/select-clinic | Logged in | Get a token for one clinic where the user is staff | A |
| POST | /auth/accept-invite | Public (token in body) | Set a password from an invitation link | A |
| POST | /auth/refresh | Public (refresh cookie) | New access token and refresh cookie; a reused refresh token revokes the login (401) | A |
| POST | /auth/logout | Public (refresh cookie) | Revoke this login and clear the cookie (204) | A |
| GET | /me | Logged in | Current user and memberships | A |
| POST | /clinics/{clinicId}/staff | STAFF_CREATE (admin only) | Add a doctor, receptionist or admin by email | A |
| GET | /clinics/{clinicId}/staff | STAFF_READ | List the clinic's staff | A |
| DELETE | /clinics/{clinicId}/staff/{userId} | STAFF_DELETE (admin only) | Remove a staff member from the clinic (the account stays) | A |
| PUT | /clinics/{clinicId}/staff/{userId}/role | STAFF_UPDATE_ROLE (admin only) | Change a staff member's role (the last admin can't be demoted) | A |
| POST | /clinics/{clinicId}/staff/{userId}/resend-invite | STAFF_CREATE (admin only) | Send a new invitation link (the previous one stops working) | A |
| GET | /clinics/{clinicId}/role-permissions | PERMISSION_READ | Permissions of each role at this clinic | A |
| PUT | /clinics/{clinicId}/role-permissions/{role} | PERMISSION_UPDATE (admin only) | Replace the permissions of DOCTOR or RECEPTIONIST | A |
| GET | /clinics?city=&area= | Public | Find clinics | A |
| GET | /clinics/{clinicId}/doctors?specialty= | Public (`active=false` needs DOCTOR_READ) | Doctors at a clinic | A |
| GET | /specialties | Public | Every specialty: `code` to send, `name` to show | A |
| GET | /clinics/{clinicId}/doctors/{doctorId}/slots?date= | Public | Bookable slots | A |
| POST | /clinics/{clinicId}/holds | Patient | Hold a slot for 5 minutes | B |
| DELETE | /clinics/{clinicId}/holds/{slotId} | Patient | Release a hold | B |
| POST | /clinics/{clinicId}/appointments | Patient | Book a held slot | B |
| GET | /me/appointments | Patient | My appointments | B |
| DELETE | /clinics/{clinicId}/appointments/{id} | Patient (own), until 2 h before | Cancel; the slot becomes bookable again | B |
| POST | /clinics/{clinicId}/queues/{doctorId}/check-in | Patient | Booked patient joins the queue | C |
| POST | /clinics/{clinicId}/queues/{doctorId}/walk-ins | Patient | Walk-in token | C |
| GET | /clinics/{clinicId}/queues/{doctorId}/me | Patient | My position and ETA | C |
| GET | /clinics/{clinicId}/queues/{doctorId}/stream | Patient | Live updates (SSE) | C |
| GET | /clinics/{clinicId}/queues/{doctorId} | Doctor, Admin | Today's queue | C |
| POST | /clinics/{clinicId}/queues/{doctorId}/next | Doctor | Call the next patient | C |
| POST | /clinics/{clinicId}/queues/{doctorId}/delay | Doctor | Report running late | C |
| PUT | /clinics/{clinicId}/queues/{doctorId}/entries/{entryId}/priority | Admin | Mark priority | C |
| POST | /clinics/{clinicId}/waitlist | Patient | Join a waitlist | E |
| DELETE | /clinics/{clinicId}/waitlist/{id} | Patient | Leave a waitlist | E |
| GET | /me/offers | Patient | My open slot offers | E |
| POST | /clinics/{clinicId}/offers/{offerId}/claim | Patient | Claim an offered slot | E |
| POST | /clinics/{clinicId}/doctors | DOCTOR_CREATE | Add a doctor | A |
| GET | /clinics/{clinicId}/doctors/{doctorId}/schedule | SCHEDULE_READ | Get weekly schedule | A |
| PUT | /clinics/{clinicId}/doctors/{doctorId}/schedule | SCHEDULE_UPDATE | Replace weekly schedule (empty list clears it) | A |
| POST | /clinics/{clinicId}/doctors/{doctorId}/leaves | LEAVE_CREATE | Block leave | A |
| GET | /clinics/{clinicId}/doctors/{doctorId}/leaves | LEAVE_READ | List upcoming leaves (not ended yet) | A |
| DELETE | /clinics/{clinicId}/doctors/{doctorId}/leaves/{leaveId} | LEAVE_CANCEL | Cancel a leave that hasn't ended (204) | A |
| PUT | /clinics/{clinicId}/settings | CLINIC_SETTINGS_UPDATE | Release time, booking window | A |
| GET | /clinics/{clinicId}/stats/today | Admin | Avg wait, no-show rate | F |

## 3. Key endpoint details

**POST /clinics/{clinicId}/holds** · `Idempotency-Key`
```json
// request
{ "slotId": 9001 }
// 201
{ "slotId": 9001, "status": "HELD", "expiresAt": "2026-12-20T08:05:00+05:30" }
```
Errors: `409 SLOT_UNAVAILABLE`, `409 NOT_RELEASED_YET`, `429 RATE_LIMITED`.

**POST /clinics/{clinicId}/appointments** · `Idempotency-Key`
```json
// request
{ "slotId": 9001 }
// 201
{ "id": 5501, "slotId": 9001, "doctorId": 42, "startsAt": "2026-12-27T10:00:00+05:30", "status": "BOOKED", "paymentMode": "ONLINE" }
```
Errors: `409 HOLD_EXPIRED`, `409 SLOT_UNAVAILABLE`, `422 IDEMPOTENCY_KEY_REUSED`.

**GET /clinics/{clinicId}/queues/{doctorId}/me**
```json
{ "position": 4, "expectedWaitMinutes": 46, "expectedAt": "2026-12-27T11:12:00+05:30",
  "nowServing": 17, "doctorDelayMinutes": 0, "estimateConfidence": "HIGH" }
```
`estimateConfidence` is `LOW` until the doctor has finished 3 consultations today.

**GET /clinics/{clinicId}/queues/{doctorId}/stream** · `Accept: text/event-stream`
```text
event: position
data: {"position":3,"expectedWaitMinutes":34}

event: delay
data: {"doctorDelayMinutes":20}
```
Sent whenever the queue changes, with a heartbeat every 15 seconds.

**POST /clinics/{clinicId}/queues/{doctorId}/delay** (doctor)
```json
{ "minutes": 20, "reason": "Emergency case" }
```
→ `200` with the updated queue; waiting patients get new ETAs and an alert.

**POST /clinics/{clinicId}/waitlist**
```json
{ "doctorId": 42, "date": "2026-12-27", "from": "09:00", "to": "13:00" }
```
→ `201 { "id": 300, "status": "WAITING", "position": 2 }`

**POST /clinics/{clinicId}/offers/{offerId}/claim** · `Idempotency-Key`
→ `201` with the new appointment, or `409 OFFER_LOST` if someone else claimed it first or it expired.

**PUT /clinics/{clinicId}/settings** (admin)
```json
{ "releaseTime": "08:00", "bookingWindowDays": 7 }
```