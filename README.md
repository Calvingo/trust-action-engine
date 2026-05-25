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

## REST API

No authentication is included in the MVP.

Run locally:

```bash
mvn spring-boot:run
```

Health check:

```bash
curl http://localhost:8080/api/v1/health
```

Parse text:

```bash
curl -X POST http://localhost:8080/api/v1/parse \
  -H 'Content-Type: application/json' \
  -d '{
    "scenario": "payment_intent_en",
    "text": "Pay Kevin $80 for dinner and remind me to ask him about the investor intro next Friday."
  }'
```

Example validation error:

```bash
curl -X POST http://localhost:8080/api/v1/parse \
  -H 'Content-Type: application/json' \
  -d '{
    "scenario": "payment_intent_en"
  }'
```

```json
{
  "error": "bad_request",
  "message": "text is required."
}
```

## Parser Examples

The MVP uses deterministic scenario parsers. Every proposed action is passed through `ConfirmationPolicyEngine` before it appears in `proposedActions`.

### `sales_followup_zh`

Input:

```text
林女士说预算38万可以接受，但如果加柜体和软装可能到45万。她觉得儿童房收纳方案不错，但还要和老公商量。她提到朋友推荐了另一家公司，报价更低。已经4天没回复了，周五下午提醒我跟进，语气不要太急。
```

Output excerpt:

```json
{
  "entities": [
    {
      "entityType": "CONTACT",
      "displayName": "林女士",
      "matchConfidence": 0.93
    }
  ],
  "memoryUpdates": [
    {
      "field": "budget_range",
      "newValue": "CNY 380000-450000",
      "requiresConfirmation": true
    },
    {
      "field": "decision_factor",
      "newValue": "needs to discuss with husband; comparing lower quote",
      "requiresConfirmation": true
    }
  ],
  "proposedActions": [
    {
      "type": "CREATE_REMINDER",
      "requiresConfirmation": true,
      "status": "PROPOSED",
      "payload": {
        "timeText": "周五下午",
        "timeAmbiguous": true
      }
    },
    {
      "type": "DRAFT_MESSAGE",
      "requiresConfirmation": false,
      "status": "PROPOSED",
      "payload": {
        "tone": "low-pressure"
      }
    }
  ],
  "riskFlags": [
    {
      "type": "COMPETITIVE_RISK",
      "severity": "HIGH"
    },
    {
      "type": "AMBIGUOUS_TIME",
      "severity": "MEDIUM"
    }
  ]
}
```

### `payment_intent_en`

Input:

```text
Pay Kevin $80 for dinner and remind me to ask him about the investor intro next Friday.
```

Output excerpt:

```json
{
  "entities": [
    {
      "entityType": "PAYMENT_RECIPIENT",
      "displayName": "Kevin"
    }
  ],
  "proposedActions": [
    {
      "type": "PAYMENT_INTENT",
      "requiresConfirmation": true,
      "status": "BLOCKED",
      "payload": {
        "amount": "80",
        "currency": "USD",
        "reason": "dinner"
      }
    },
    {
      "type": "CREATE_REMINDER",
      "requiresConfirmation": true,
      "status": "PROPOSED",
      "payload": {
        "reminderText": "Ask Kevin about the investor intro",
        "timeText": "next Friday",
        "timeAmbiguous": true
      }
    }
  ],
  "riskFlags": [
    {
      "type": "FINANCIAL_ACTION",
      "severity": "HIGH"
    },
    {
      "type": "AMBIGUOUS_TIME",
      "severity": "MEDIUM"
    }
  ]
}
```

### `creator_subscription_issue`

Input:

```text
A creator says her subscribers were charged twice after upgrading tiers. Draft a reply, flag it for support, and don't refund until I approve.
```

Output excerpt:

```json
{
  "entities": [
    {
      "entityType": "CREATOR",
      "displayName": "creator"
    }
  ],
  "proposedActions": [
    {
      "type": "DRAFT_MESSAGE",
      "requiresConfirmation": false,
      "status": "PROPOSED"
    },
    {
      "type": "SUBSCRIPTION_SUPPORT",
      "requiresConfirmation": true,
      "status": "PROPOSED"
    },
    {
      "type": "REFUND_REQUEST",
      "requiresConfirmation": true,
      "status": "PROPOSED",
      "payload": {
        "refundStatus": "pending_approval"
      }
    }
  ],
  "riskFlags": [
    {
      "type": "FINANCIAL_ACTION",
      "severity": "HIGH"
    },
    {
      "type": "IRREVERSIBLE_ACTION",
      "severity": "HIGH"
    }
  ]
}
```

## Project Status

Backend-first MVP artifact in progress. Current scope includes the domain model, confirmation policy engine, and deterministic scenario parsers. No persistence, external integrations, real payments, or LLM API calls are implemented.
