# ADR-010: WhatsApp as the only notification channel

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-12 |

## Context

ClinicQ must tell patients about bookings, delays, cancellations and "your turn is near" moments. Patients in India read WhatsApp far more reliably than SMS or email. Business messages on WhatsApp must go through the WhatsApp Business Platform: business-initiated messages need pre-approved templates, recipients must opt in, and production messages are charged per delivered template.

## Options considered

1. **SMS.** Universal, but often ignored and cluttered with spam; charged per message.
2. **Email.** Cheap, but rarely read quickly; unsuitable for "your turn is near".
3. **WhatsApp only.** Read quickly by most patients; templates and opt-in required; per-message cost in production.
4. **WhatsApp with SMS fallback.** Best reach, but two providers, two template sets and higher cost.

## Decision

Option 3. Notifications are sent as WhatsApp utility templates through the Cloud API. Business code depends on a `NotificationSender` interface, never on WhatsApp directly. `LoggingSender` is used in development and tests; `WhatsAppSender` is used for demos (Meta's free test number, up to 5 verified recipients) and production. The channel is chosen by configuration. Events reach the notification service through the transactional outbox and Kafka (ADR-007). Patients opt in at registration.

## Consequences

- Positive: patients read updates quickly; a second channel can be added later as another adapter without changing business code.
- Positive: zero cost during development and demos.
- Negative: patients without WhatsApp, or who block the business, get no message. Mitigation: record delivery status from webhooks, retry temporary failures, and show permanent failures on the clinic dashboard so staff can call.
- Negative: production costs money per template, so message counts are tracked per clinic.
- Follow-up: templates must be submitted and approved before use; access tokens live in environment variables, never in the repository.