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

## Planned Components

- `ActionEngine`: orchestrates parsing, risk classification, confirmation policy, and audit event creation.
- `ScenarioParser`: interface for scenario-specific parsing.
- `RuleBasedScenarioParser`: deterministic MVP parser implementation.
- `RiskClassifier`: identifies irreversible, financial, privacy, compliance, and ambiguity risks.
- `ConfirmationPolicyService`: decides whether each proposed action can be auto-approved, requires confirmation, or must be blocked.
- `AuditEventFactory`: creates structured audit records for every decision.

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
