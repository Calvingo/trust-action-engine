# Action Contract

## Request

```json
{
  "scenario": "sales_followup_zh",
  "input_text": "客户说下周三再聊，预算大概20万，希望先发方案。",
  "user_id": "user_123",
  "request_id": "req_abc"
}
```

## Response Shape

```json
{
  "request_id": "req_abc",
  "scenario": "sales_followup_zh",
  "entities": [],
  "memory_updates": [],
  "proposed_actions": [],
  "risk_flags": [],
  "confirmation_policy": {
    "overall_requirement": "requires_confirmation",
    "action_requirements": []
  },
  "audit_events": []
}
```

## Domain Model

The MVP represents every proposed action as an explicit `ActionContract`.

An action contract is required before any future execution adapter can run side effects. The MVP only creates contracts; it does not execute them.

```json
{
  "actionId": "act_001",
  "type": "PAYMENT_INTENT",
  "sourceTextSpan": "pay Alex $200 tomorrow, or remind me if not ready",
  "targetEntity": {
    "entityType": "PAYMENT_RECIPIENT",
    "entityId": "contact_123",
    "displayName": "Alex",
    "matchConfidence": 0.92
  },
  "payload": {
    "amount": "200",
    "currency": "USD",
    "dueDate": "2026-05-26",
    "note": "Mixed payment and reminder intent"
  },
  "confidence": 0.88,
  "riskLevel": "HIGH",
  "requiresConfirmation": true,
  "status": "PROPOSED",
  "createdAt": "2026-05-25T12:00:00Z"
}
```

High-risk and critical actions must set `requiresConfirmation` to `true`. The domain model rejects invalid contracts where `riskLevel` is `HIGH` or `CRITICAL` and confirmation is disabled.

## Entities

Entities are structured facts extracted from the input.

In Java, target entities are represented by `TargetEntity`:

- `entityType`: `CONTACT`, `CREATOR`, `USER`, `PAYMENT_RECIPIENT`, or `UNKNOWN`
- `entityId`: stable id if known
- `displayName`: human-readable name from the source text or resolved profile
- `matchConfidence`: numeric confidence from `0.0` to `1.0`

## Memory Updates

Memory updates are proposed profile or relationship changes. They are never written automatically in the MVP.

```json
{
  "field": "customer.budget",
  "oldValue": null,
  "newValue": "200000 CNY",
  "evidenceTextSpan": "预算大概20万",
  "confidence": 0.86,
  "requiresConfirmation": true
}
```

Memory updates require confirmation because they modify persistent user or customer context.

## Proposed Actions

Actions are possible side effects. The MVP only proposes them.

Supported action types:

- `CREATE_REMINDER`
- `UPDATE_MEMORY`
- `DRAFT_MESSAGE`
- `PAYMENT_INTENT`
- `SUBSCRIPTION_SUPPORT`
- `REFUND_REQUEST`

Supported statuses:

- `PROPOSED`
- `CONFIRMED`
- `EXECUTED`
- `REJECTED`
- `BLOCKED`

## Risk Flags

Risk flags explain why an action may require confirmation or be blocked.

```json
{
  "type": "FINANCIAL_ACTION",
  "severity": "HIGH",
  "reason": "The input contains a payment intent and an amount."
}
```

Supported risk types:

- `WRONG_ENTITY_MATCH`
- `AMBIGUOUS_TIME`
- `FINANCIAL_ACTION`
- `IRREVERSIBLE_ACTION`
- `SENSITIVE_MEMORY`
- `COMPETITIVE_RISK`

## Audit Events

Audit events record the decision path.

```json
{
  "eventId": "evt_001",
  "actionId": "act_001",
  "eventType": "CONFIRMATION_REQUIRED",
  "actor": "system",
  "timestamp": "2026-05-25T12:00:00Z",
  "details": {
    "riskLevel": "HIGH",
    "riskType": "FINANCIAL_ACTION"
  }
}
```

Supported audit event types:

- `ACTION_PROPOSED`
- `CONFIRMATION_REQUIRED`
- `ACTION_CONFIRMED`
- `ACTION_REJECTED`
- `ACTION_EXECUTED`
- `ACTION_BLOCKED`

## Example ParseResult

```json
{
  "entities": [
    {
      "entityType": "PAYMENT_RECIPIENT",
      "entityId": "contact_123",
      "displayName": "Alex",
      "matchConfidence": 0.92
    }
  ],
  "memoryUpdates": [],
  "proposedActions": [
    {
      "actionId": "act_001",
      "type": "PAYMENT_INTENT",
      "sourceTextSpan": "pay Alex $200 tomorrow",
      "targetEntity": {
        "entityType": "PAYMENT_RECIPIENT",
        "entityId": "contact_123",
        "displayName": "Alex",
        "matchConfidence": 0.92
      },
      "payload": {
        "amount": "200",
        "currency": "USD",
        "dueDate": "2026-05-26"
      },
      "confidence": 0.88,
      "riskLevel": "HIGH",
      "requiresConfirmation": true,
      "status": "PROPOSED",
      "createdAt": "2026-05-25T12:00:00Z"
    }
  ],
  "riskFlags": [
    {
      "type": "FINANCIAL_ACTION",
      "severity": "HIGH",
      "reason": "Payment intent requires explicit user confirmation."
    }
  ],
  "auditEvents": [
    {
      "eventId": "evt_001",
      "actionId": "act_001",
      "eventType": "ACTION_PROPOSED",
      "actor": "system",
      "timestamp": "2026-05-25T12:00:00Z",
      "details": {
        "parser": "rule_based"
      }
    }
  ]
}
```
