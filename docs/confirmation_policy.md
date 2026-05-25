# Confirmation Policy

## Policy Goal

The engine must never auto-execute risky, irreversible, financial, privacy-sensitive, or externally visible actions.

The MVP does not execute any action. It still classifies confirmation requirements so the contract is ready for future integrations.

## Requirement Levels

- `auto_allowed`: safe, reversible, internal-only proposal.
- `requires_confirmation`: user must approve before execution.
- `blocked`: action is too risky, ambiguous, unsupported, or violates policy.

## Decision Output

`ConfirmationPolicyEngine` returns a `ConfirmationDecision`:

- `requiresConfirmation`: whether the user must approve before the action can advance.
- `blocked`: whether the action is blocked from auto-execution in the MVP.
- `reason`: concise explanation for audit and UI display.
- `allowedNextStatus`: the next status the engine may assign.

Status convention:

- `PROPOSED`: safe to create as a proposal or draft.
- `CONFIRMED`: may only advance after explicit user confirmation.
- `BLOCKED`: cannot execute in the MVP.

## Decision Table

| Input | Condition | Requires confirmation | Blocked | Allowed next status | Reason |
| --- | --- | --- | --- | --- | --- |
| Any action | `riskLevel = CRITICAL` | Yes | Yes | `BLOCKED` | Critical risk actions are blocked in the MVP. |
| Any action | `confidence < 0.70` | Yes | No | `CONFIRMED` | Low confidence requires user review. |
| `DRAFT_MESSAGE` | `riskLevel = LOW` and `confidence >= 0.70` | No | No | `PROPOSED` | Drafting is allowed, but the engine must never auto-send. |
| `CREATE_REMINDER` | `payload.timeAmbiguous = true` or `payload.ambiguousTime = true` | Yes | No | `CONFIRMED` | Ambiguous reminder time requires user confirmation. |
| `CREATE_REMINDER` | `confidence < 0.85` | Yes | No | `CONFIRMED` | Reminder confidence is below the scheduling threshold. |
| `CREATE_REMINDER` | clear time and `confidence >= 0.85` | No | No | `PROPOSED` | Reminder can be proposed without confirmation. |
| `UPDATE_MEMORY` action | any persistent profile/customer data update | Yes | No | `CONFIRMED` | Persistent memory updates require confirmation. |
| `MemoryUpdate` | sensitive field with evidence text | Yes | No | `CONFIRMED` | Sensitive memory updates require confirmation. |
| `MemoryUpdate` | sensitive field without `evidenceTextSpan` | Yes | Yes | `BLOCKED` | Sensitive memory requires source evidence. |
| `PAYMENT_INTENT` | any payment intent | Yes | Yes | `BLOCKED` | Payment execution is not supported in the MVP. |
| `REFUND_REQUEST` | any refund request | Yes | No | `CONFIRMED` | External refund action requires confirmation. |
| `SUBSCRIPTION_SUPPORT` | any external subscription support action | Yes | No | `CONFIRMED` | External support action requires confirmation. |

## Always Requires Confirmation

- Sending messages to another person.
- Creating or changing a payment.
- Issuing or requesting a refund.
- Canceling, pausing, or changing a subscription.
- Updating persistent memory or customer profile fields.
- Creating externally visible support tickets.
- Any action with ambiguous recipient, amount, date, or account.

## Parser Hints

Parsers should set `payload.timeAmbiguous` or `payload.ambiguousTime` to `true` when reminder timing cannot be normalized confidently.

Sensitive memory fields are detected conservatively when the memory field name includes terms such as:

- `sensitive`
- `payment`
- `financial`
- `budget`
- `subscription`
- `refund`
- `private`

## Should Be Blocked

- Payment execution without explicit amount and recipient.
- Subscription cancellation without clear account or subscription identifier.
- Refund approval where authority is unclear.
- Any destructive or irreversible action requested through ambiguous text.
- Any action that asks the system to bypass user approval.

## Scenario Notes

### sales_followup_zh

Likely safe outputs:

- extract customer, budget, date, product interest
- propose follow-up reminder
- draft follow-up message

Confirmation required:

- send follow-up message
- write CRM memory/profile update

### payment_intent_en

Likely safe outputs:

- extract payee, amount, date, purpose
- draft payment instruction
- create payment reminder

Confirmation required:

- any payment-related action

Blocked:

- direct payment execution
- payment proposal with missing amount or recipient

### creator_subscription_issue

Likely safe outputs:

- extract creator, platform, subscription, issue, refund request
- draft support message
- create support follow-up reminder

Confirmation required:

- refund request
- subscription cancellation/change
- sending support messages

Blocked:

- directly issue refund
- directly cancel subscription
