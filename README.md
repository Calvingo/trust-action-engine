# trust-action-engine

A confirmation-first action engine that turns messy human communication into structured, auditable, user-approved AI actions.

This is a backend-first engineering artifact, not a chatbot demo. The MVP focuses on the action layer:

- extract entities from messy text
- propose memory/profile updates
- propose actions such as reminders, drafts, payments, subscriptions, refunds, and support handoffs
- classify risk
- decide which actions require confirmation
- generate audit events
- never auto-execute risky or irreversible actions

## MVP Scope

The first version supports three deterministic input scenarios:

1. `sales_followup_zh`: Chinese sales follow-up text
2. `payment_intent_en`: English mixed payment/reminder text
3. `creator_subscription_issue`: creator subscription, refund, and support text

Each scenario should return:

- `entities`
- `memory_updates`
- `proposed_actions`
- `risk_flags`
- `confirmation_policy`
- `audit_events`

## Tech Stack

- Java 17
- Spring Boot 3
- Maven
- JUnit 5
- Deterministic rule-based parsing for MVP

No real LLM API is called in the MVP. Parser boundaries should make it possible to replace the deterministic parser with an LLM-backed implementation later.

## Run Tests

```bash
./mvnw test
```

If the Maven wrapper has not been added yet:

```bash
mvn test
```

## Project Status

Initial project skeleton only. The action contract and confirmation rules are documented before implementation.
