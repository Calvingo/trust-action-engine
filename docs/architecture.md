# Architecture

## Goal

`trust-action-engine` converts messy human communication into structured, auditable, confirmation-first action proposals.

The system should behave like an action layer, not a chat assistant. It interprets intent, extracts structured data, proposes actions, applies risk and confirmation rules, and emits an audit trail.

## MVP Flow

1. Receive raw input text and scenario id.
2. Select a deterministic parser for the scenario.
3. Extract entities.
4. Propose memory updates.
5. Propose one or more actions.
6. Classify risk.
7. Apply confirmation policy.
8. Emit audit events.
9. Return a structured response without executing actions.

## Implemented Components

- `ParserRouter`: selects the parser for `sales_followup_zh`, `payment_intent_en`, or `creator_subscription_issue`.
- `IntentParser`: parser interface shared by deterministic parsers and future parser adapters.
- Deterministic scenario parsers: extract entities, memory updates, proposed actions, and risk flags for the MVP scenarios.
- `ConfirmationPolicyEngine`: decides whether proposed actions and memory updates require confirmation or must be blocked.
- `ActionContract`: explicit representation of a proposed action before any future execution adapter can act.
- `ParserSupport`: applies policy decisions and creates audit events for deterministic parser outputs.
- `LlmIntentParserAdapter`: future extension point for LLM-backed parsing without changing the action contract or policy boundary.
- `ActionParseController`: minimal REST API for parsing and health checks.

## Non-Goals

- No real payment execution.
- No real subscription cancellation.
- No real CRM, email, or support ticket integrations.
- No LLM API call in the MVP.
- No frontend in the initial artifact.

## Engineering Principles

- Confirmation before side effects.
- Deterministic behavior in tests.
- Explicit contracts over conversational output.
- Auditability for every extracted intent and proposed action.
- Small, reviewable modules.
