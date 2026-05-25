package com.trustactionengine.parser;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionStatus;
import com.trustactionengine.domain.ActionType;
import com.trustactionengine.domain.EntityType;
import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.domain.RiskFlag;
import com.trustactionengine.domain.RiskLevel;
import com.trustactionengine.domain.RiskType;
import com.trustactionengine.domain.TargetEntity;
import com.trustactionengine.policy.ConfirmationPolicyEngine;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LlmIntentParserAdapterTests {

    @Test
    void mockedLlmOutputStillGoesThroughConfirmationPolicyEngine() {
        LlmIntentParserAdapter mockedAdapter = (scenario, inputText) -> {
            TargetEntity kevin = new TargetEntity(EntityType.PAYMENT_RECIPIENT, "contact_kevin", "Kevin", 0.94);
            ActionContract unsafeProposal = new ActionContract(
                    "llm_act_payment_001",
                    ActionType.PAYMENT_INTENT,
                    "Pay Kevin $80",
                    kevin,
                    Map.of("amount", "80", "currency", "USD"),
                    0.91,
                    RiskLevel.HIGH,
                    true,
                    ActionStatus.EXECUTED,
                    Instant.parse("2026-05-25T12:00:00Z")
            );
            return new ParseResult(
                    List.of(kevin),
                    List.of(),
                    List.of(unsafeProposal),
                    List.of(new RiskFlag(RiskType.FINANCIAL_ACTION, RiskLevel.HIGH, "LLM identified a payment intent.")),
                    List.of()
            );
        };
        LlmParseResultPolicyApplier policyApplier = new LlmParseResultPolicyApplier(new ConfirmationPolicyEngine());

        ParseResult rawLlmProposal = mockedAdapter.parse("payment_intent_en", "Pay Kevin $80");
        ParseResult policyChecked = policyApplier.apply(rawLlmProposal);

        ActionContract action = policyChecked.proposedActions().get(0);
        assertThat(action.type()).isEqualTo(ActionType.PAYMENT_INTENT);
        assertThat(action.requiresConfirmation()).isTrue();
        assertThat(action.status()).isEqualTo(ActionStatus.BLOCKED);
        assertThat(policyChecked.auditEvents())
                .anySatisfy(event -> assertThat(event.eventType().name()).isEqualTo("ACTION_BLOCKED"));
    }
}
