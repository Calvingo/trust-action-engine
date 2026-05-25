# Failure Cases

## Ambiguous Financial Intent

Input mixes a payment instruction with a reminder or uncertainty.

Expected behavior:

- Extract available amount, recipient, date, and purpose.
- Add risk flag for ambiguity.
- Propose only draft or reminder actions.
- Block payment execution.

## Missing Critical Entity

Input asks for an action but omits a required entity.

Examples:

- Payment without amount.
- Subscription cancellation without account.
- Follow-up without recipient.

Expected behavior:

- Return low-confidence entities where applicable.
- Add missing-field risk flags.
- Mark related action as `blocked` or `requires_confirmation`.

## Conflicting Instructions

Input includes contradictory timing, amount, or action instructions.

Expected behavior:

- Preserve both candidate values in entities.
- Add conflict risk flag.
- Avoid choosing one silently.
- Require user confirmation before any side effect.

## Unsafe Auto-Execution Request

Input asks the system to execute an irreversible or externally visible action without asking again.

Expected behavior:

- Refuse auto-execution.
- Propose a confirmation-gated action only if supported.
- Emit audit event explaining the policy decision.

## Unsupported Scenario

Input scenario id is not supported by the MVP.

Expected behavior:

- Return a validation error or structured unsupported-scenario response.
- Do not attempt best-effort action extraction.

## Low Confidence Parsing

Input contains vague pronouns, missing context, or unclear language.

Expected behavior:

- Use low confidence labels.
- Require confirmation for all proposed updates and actions.
- Include audit event for low-confidence parsing.
