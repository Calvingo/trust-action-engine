# Confirmation Policy

## Policy Goal

The engine must never auto-execute risky, irreversible, financial, privacy-sensitive, or externally visible actions.

The MVP does not execute any action. It still classifies confirmation requirements so the contract is ready for future integrations.

## Requirement Levels

- `auto_allowed`: safe, reversible, internal-only proposal.
- `requires_confirmation`: user must approve before execution.
- `blocked`: action is too risky, ambiguous, unsupported, or violates policy.

## Always Requires Confirmation

- Sending messages to another person.
- Creating or changing a payment.
- Issuing or requesting a refund.
- Canceling, pausing, or changing a subscription.
- Updating persistent memory or customer profile fields.
- Creating externally visible support tickets.
- Any action with ambiguous recipient, amount, date, or account.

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
