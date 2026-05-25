# LLM Adapter Design

## Purpose

`LlmIntentParserAdapter` defines how a future LLM-backed parser can plug into `trust-action-engine` without changing the trust boundary.

The LLM is only allowed to propose structured interpretations. It is not allowed to execute actions, mark external work as complete, bypass confirmation, or decide final execution status.

## Contract

```java
public interface LlmIntentParserAdapter {
    ParseResult parse(String scenario, String inputText);
}
```

The adapter returns the same `ParseResult` shape as deterministic MVP parsers:

- `entities`
- `memoryUpdates`
- `proposedActions`
- `riskFlags`
- `auditEvents`

The JSON schema is documented in `docs/parse_result_schema.json`.

## Prompt Template

The prompt template is represented in code by `LlmPromptTemplate.SYSTEM_PROMPT`.

Core instructions:

- Extract structured action proposals from messy human communication.
- Return only JSON matching the `ParseResult` schema.
- Treat every action as proposed, not executed.
- Preserve uncertainty in fields such as relative time, ambiguous entity matches, and missing amounts.
- Include risk flags when the text involves payments, refunds, subscriptions, irreversible actions, sensitive memory, or competitive sales risk.

## Trust Boundary

The execution layer never trusts raw LLM output directly.

Required flow:

1. LLM proposes a `ParseResult`.
2. Server validates/deserializes the output into domain records.
3. `LlmParseResultPolicyApplier` runs every action and memory update through `ConfirmationPolicyEngine`.
4. The policy engine overwrites confirmation and blocking decisions.
5. The system emits audit events from the policy-checked action contracts.
6. Only policy-checked contracts can move toward a future execution adapter.

## Policy Ownership

The LLM can suggest risk, but policy owns the final decision.

Examples:

- If the LLM proposes a `PAYMENT_INTENT` as `EXECUTED`, the policy layer changes it to `BLOCKED`.
- If the LLM proposes a low-confidence action, the policy layer requires confirmation.
- If the LLM proposes a critical-risk action, the policy layer blocks it.
- If the LLM proposes a sensitive memory update without evidence, the policy layer blocks it.

## Expected JSON Shape

Minimal example:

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
  "memoryUpdates": [],
  "proposedActions": [
    {
      "actionId": "llm_act_payment_001",
      "type": "PAYMENT_INTENT",
      "sourceTextSpan": "Pay Kevin $80",
      "targetEntity": {
        "entityType": "PAYMENT_RECIPIENT",
        "entityId": "contact_kevin",
        "displayName": "Kevin",
        "matchConfidence": 0.94
      },
      "payload": {
        "amount": "80",
        "currency": "USD"
      },
      "confidence": 0.91,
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
      "reason": "The text asks to create a payment."
    }
  ],
  "auditEvents": []
}
```

After policy application, the same payment intent becomes `status = BLOCKED` in this MVP.
