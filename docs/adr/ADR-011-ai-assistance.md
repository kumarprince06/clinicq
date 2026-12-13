# ADR-011: AI assistance with Spring AI, local models and fallbacks

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-13 |

## Context

ClinicQ adds three AI features (PRD F6): routing symptoms to a specialty, answering clinic questions from the clinic's own information, and a WhatsApp booking assistant. The project must cost nothing to build and demo. It handles health-related text, so patient privacy and safety matter more than in most apps. AI models can be slow, unavailable or wrong, and must never make medical decisions or bypass booking rules.

## Options considered

1. **No AI.** Simplest, but patients must already know which specialist they need, and staff keep answering the same questions.
2. **Call one vendor's SDK directly** (for example OpenAI). Quick to start, but ties the code to one paid provider and needs a credit card.
3. **Spring AI with local models (Ollama) and an optional free hosted tier.** Free; the same code talks to Ollama, Groq, Gemini or a paid provider by configuration; fits the existing Spring Boot stack.
4. **LangChain4j.** Capable Java library, but a second framework alongside Spring.

## Decision

Option 3.

- **Models:** Ollama runs a small open model (3–8B parameters, such as Qwen or Llama) locally in development and tests. Demos may use a free hosted tier through its OpenAI-compatible API. The provider is chosen by configuration.
- **Structure:** business code depends on ClinicQ interfaces (for example `SpecialtySuggester`), never on Spring AI or a provider directly. Each has an AI implementation and a non-AI fallback (keyword rules, or the clinic's contact details).
- **Structured output:** symptom routing must return one of the `Specialty` enum values and a short reason; anything else is treated as a failure and the fallback is used.
- **Safety:** red-flag symptoms are detected by rules in code before any AI call. AI only routes, answers from clinic information and helps book; it never diagnoses or advises treatment.
- **FAQ:** retrieval-augmented generation. Clinic information is stored as embeddings in PostgreSQL with the pgvector extension, so no separate vector database is needed. Answers use only retrieved text; with no match, the assistant says it doesn't know.
- **Booking assistant:** tool calling. The model may only call ClinicQ's own services (find slots, hold, confirm, cancel), so every business rule still runs in Java.
- **Privacy:** real patient data is never sent to free hosted tiers, whose inputs may be used by the provider. Demos use synthetic data.

## Consequences

- Positive: zero cost; works offline in development; the provider can change without code changes.
- Positive: the clinic keeps working when AI fails, because every feature has a fallback and AI calls time out after 5 seconds.
- Negative: small local models are less accurate than large hosted ones. Mitigation: limited outputs (an enum), rules for safety, and tests with a fixed set of example symptoms.
- Negative: free hosted tiers have rate limits. Mitigation: they are used for demos only, and a rate-limit error (429) triggers the fallback.
- Follow-up: confirm which Spring AI release supports Spring Boot 4.2 before adding the dependency; add a migration for the pgvector extension and FAQ tables when building the FAQ assistant.