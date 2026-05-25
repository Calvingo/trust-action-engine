# trust-action-engine

A confirmation-first action layer that converts messy human intent into structured, auditable, user-approved system actions.

## Why this exists

AI products increasingly sit between human language and real system side effects: reminders, payments, messages, subscriptions, support tickets, profile memory, and workflow automation. The hard part is not generating text. The hard part is deciding what the system is allowed to do.

`trust-action-engine` is a backend-first implementation of that boundary. It treats AI output as an untrusted proposal until it has been normalized into an explicit contract, risk-classified, confirmation-gated, and logged.

This is not a chatbot. It is a trusted action layer between messy user intent and system execution.

## What problem it solves

Natural language requests are often incomplete, mixed-intent, or risky:

- "Pay Kevin $80 for dinner and remind me about the investor intro next Friday."
- "Customer is comparing another quote, remind me Friday afternoon and draft a low-pressure follow-up."
- "Subscribers were charged twice; draft a reply and do not refund until I approve."

A chatbot can respond to these. A production system needs stronger guarantees:

- extract entities without silently choosing uncertain values
- separate drafts from external side effects
- represent every action as a durable contract
- require confirmation for risky or irreversible actions
- block unsupported execution paths
- emit audit events for decisions and policy outcomes

## Core idea: confirmation-first action layer

Every AI-generated action must become an `ActionContract` before it can move toward execution.

An `ActionContract` includes:

- `actionId`
- `type`
- `targetEntity`
- `payload`
- `confidence`
- `riskLevel`
- `requiresConfirmation`
- `status`
- `createdAt`

The MVP uses deterministic scenario parsers so behavior is reproducible in tests. The parser boundary is intentionally narrow: an LLM adapter can later replace the deterministic parser while preserving the same action contract, confirmation policy, and audit model.

Risky actions are not auto-executed. State transitions are explicit, reversible where possible, and confirmable before external side effects.

## Architecture

```mermaid
flowchart TD
    A["Raw user text + scenario"] --> B["ParserRouter"]
    B --> C["Scenario parser<br/>deterministic MVP"]
    C --> D["ParseResult draft<br/>entities, memory updates, proposed actions"]
    D --> E["ConfirmationPolicyEngine"]
    E --> F["ActionContract<br/>status + confirmation gate"]
    E --> G["RiskFlags"]
    E --> H["AuditEvents"]
    F --> I{"Execution allowed?"}
    I -->|"safe draft only"| J["PROPOSED"]
    I -->|"needs user approval"| K["requiresConfirmation=true"]
    I -->|"unsupported or critical"| L["BLOCKED"]
```

Core packages:

- `domain`: immutable records and enums for contracts, entities, risk flags, memory updates, parse results, and audit events
- `parser`: deterministic scenario parsers plus router
- `policy`: confirmation and blocking rules
- `api`: minimal REST API
- `demo`: command-line demo runner

## Example input/output

Request:

```json
{
  "scenario": "payment_intent_en",
  "text": "Pay Kevin $80 for dinner and remind me to ask him about the investor intro next Friday."
}
```

Response excerpt:

```json
{
  "entities": [
    {
      "entityType": "PAYMENT_RECIPIENT",
      "entityId": "contact_kevin",
      "displayName": "Kevin",
      "matchConfidence": 0.94
    }
  ],
  "proposedActions": [
    {
      "actionId": "act_payment_001",
      "type": "PAYMENT_INTENT",
      "payload": {
        "amount": "80",
        "currency": "USD",
        "reason": "dinner",
        "policyReason": "Payment intents require explicit confirmation and cannot be executed in the MVP."
      },
      "riskLevel": "HIGH",
      "requiresConfirmation": true,
      "status": "BLOCKED"
    },
    {
      "actionId": "act_payment_reminder_001",
      "type": "CREATE_REMINDER",
      "payload": {
        "reminderText": "Ask Kevin about the investor intro",
        "timeText": "next Friday",
        "timeAmbiguous": true,
        "policyReason": "Reminder time is ambiguous."
      },
      "riskLevel": "MEDIUM",
      "requiresConfirmation": true,
      "status": "PROPOSED"
    }
  ],
  "riskFlags": [
    {
      "type": "FINANCIAL_ACTION",
      "severity": "HIGH",
      "reason": "Input includes a payment amount and recipient."
    },
    {
      "type": "AMBIGUOUS_TIME",
      "severity": "MEDIUM",
      "reason": "Next Friday is relative and not normalized by the MVP parser."
    }
  ],
  "auditEvents": [
    {
      "eventType": "ACTION_PROPOSED",
      "actionId": "act_payment_001",
      "actor": "system"
    },
    {
      "eventType": "CONFIRMATION_REQUIRED",
      "actionId": "act_payment_001",
      "actor": "system"
    },
    {
      "eventType": "ACTION_BLOCKED",
      "actionId": "act_payment_001",
      "actor": "system"
    }
  ]
}
```

Full static examples are checked in under `examples/`.

## Confirmation policy

| Input | Condition | Decision |
| --- | --- | --- |
| `DRAFT_MESSAGE` | Low risk | May be drafted without confirmation; must never auto-send. |
| `CREATE_REMINDER` | Ambiguous time or confidence `< 0.85` | Requires confirmation. |
| `UPDATE_MEMORY` | Persistent profile/customer memory | Requires confirmation. |
| `PAYMENT_INTENT` | Any payment intent | Requires confirmation and is blocked from MVP execution. |
| `REFUND_REQUEST` | Any refund request | Requires confirmation before external action. |
| `SUBSCRIPTION_SUPPORT` | Any external support action | Requires confirmation before external action. |
| Any action | `riskLevel = CRITICAL` | Blocked. |
| Any action | confidence `< 0.70` | Requires confirmation. |
| Sensitive memory | Missing evidence text | Blocked. |

The policy engine returns a `ConfirmationDecision` with:

- `requiresConfirmation`
- `blocked`
- `reason`
- `allowedNextStatus`

## Failure cases

The engine is designed to fail closed:

- Missing `scenario` or `text` returns a clear `400`.
- Unsupported scenario ids are rejected instead of best-effort parsing.
- Relative or ambiguous times are not silently normalized.
- Financial actions are not executed in the MVP.
- Critical-risk actions are blocked.
- Sensitive memory updates require source evidence.
- Low-confidence actions require user confirmation.

See `docs/failure_cases.md` for the extended list.

## How to run in 60 seconds

```bash
./mvnw test
./mvnw spring-boot:run -Dspring-boot.run.arguments=--demo
```

The demo prints pretty JSON for:

- `sales_followup_zh`
- `payment_intent_en`
- `creator_subscription_issue`

Run the REST API:

```bash
./mvnw spring-boot:run
```

Call the parser:

```bash
curl -X POST http://localhost:8080/api/v1/parse \
  -H 'Content-Type: application/json' \
  -d '{
    "scenario": "payment_intent_en",
    "text": "Pay Kevin $80 for dinner and remind me to ask him about the investor intro next Friday."
  }'
```

Health check:

```bash
curl http://localhost:8080/api/v1/health
```

## Test command

```bash
./mvnw test
```

Current coverage includes:

- action contract invariants
- confirmation policy rules
- deterministic parser outputs for all three scenarios
- REST controller validation and response shape

## What I would build next

- Replace deterministic parsers with an LLM adapter behind the same `IntentParser` interface.
- Add schema validation for parser-produced payloads per `ActionType`.
- Add a real action execution state machine with `PROPOSED -> CONFIRMED -> EXECUTED/REJECTED`.
- Persist contracts and audit events with immutable append-only semantics.
- Add identity, authorization, and tenant boundaries before any real execution adapter.
- Add integrations for reminders, drafts, support tickets, and payments as separate execution adapters.
- Add human-readable confirmation prompts generated from the action contract, not from raw model text.

## Why this matters for an everything app

An everything app cannot treat language understanding and execution as the same layer. The system will need to interpret messy communication, remember useful context, coordinate money movement, draft messages, manage subscriptions, and trigger workflows across many domains.

The trust boundary is the product.

`trust-action-engine` demonstrates that boundary in a small, inspectable form: deterministic parsing for the MVP, replaceable LLM adapter later, explicit action contracts, confirmation-first state transitions, conservative blocking rules, and audit events for every important decision.
