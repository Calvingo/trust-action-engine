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

## Response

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

## Entities

Entities are structured facts extracted from the input.

Common fields:

- `type`: entity category, such as `person`, `company`, `amount`, `date`, `subscription`, `issue`
- `value`: normalized value where possible
- `source_text`: original text span or phrase
- `confidence`: deterministic confidence label: `high`, `medium`, or `low`

## Memory Updates

Memory updates are proposed profile or relationship changes. They are never written automatically in the MVP.

Common fields:

- `type`: memory category, such as `contact_preference`, `customer_budget`, `subscription_status`
- `operation`: `create`, `update`, or `delete`
- `value`: proposed structured value
- `reason`: why the update was proposed
- `requires_confirmation`: boolean

## Proposed Actions

Actions are possible side effects. The MVP only proposes them.

Common fields:

- `id`: stable action id within the response
- `type`: action category, such as `send_followup`, `create_reminder`, `draft_payment`, `cancel_subscription`, `open_support_ticket`
- `status`: `proposed`, `requires_confirmation`, or `blocked`
- `params`: action-specific structured fields
- `reason`: human-readable explanation

## Risk Flags

Risk flags explain why an action may require confirmation or be blocked.

Common fields:

- `code`: stable machine-readable code
- `severity`: `low`, `medium`, `high`, or `critical`
- `message`: concise explanation
- `related_action_id`: optional action id

## Audit Events

Audit events record the decision path.

Common fields:

- `event_type`: stable event type
- `actor`: `system`
- `request_id`: request id
- `action_id`: optional action id
- `details`: structured details
