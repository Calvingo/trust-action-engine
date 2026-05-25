package com.trustactionengine.policy;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionStatus;
import com.trustactionengine.domain.ActionType;
import com.trustactionengine.domain.EntityType;
import com.trustactionengine.domain.MemoryUpdate;
import com.trustactionengine.domain.RiskLevel;
import com.trustactionengine.domain.TargetEntity;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ConfirmationPolicyEngineTests {

    private final ConfirmationPolicyEngine policyEngine = new ConfirmationPolicyEngine();

    @Test
    void lowRiskDraftMessageCanBeAutoDraftedButNotAutoSent() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.DRAFT_MESSAGE,
                0.95,
                RiskLevel.LOW,
                false,
                Map.of()
        ));

        assertThat(decision.requiresConfirmation()).isFalse();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.allowedNextStatus()).isEqualTo(ActionStatus.PROPOSED);
        assertThat(decision.reason()).contains("must never be auto-sent");
    }

    @Test
    void reminderRequiresConfirmationWhenTimeIsAmbiguous() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.CREATE_REMINDER,
                0.95,
                RiskLevel.LOW,
                false,
                Map.of("timeAmbiguous", true)
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.allowedNextStatus()).isEqualTo(ActionStatus.CONFIRMED);
        assertThat(decision.reason()).contains("ambiguous");
    }

    @Test
    void reminderRequiresConfirmationWhenConfidenceIsBelowThreshold() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.CREATE_REMINDER,
                0.84,
                RiskLevel.LOW,
                false,
                Map.of()
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.reason()).contains("0.85");
    }

    @Test
    void reminderCanBeProposedWithoutConfirmationWhenClearAndHighConfidence() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.CREATE_REMINDER,
                0.90,
                RiskLevel.LOW,
                false,
                Map.of("dueDate", "2026-05-26")
        ));

        assertThat(decision.requiresConfirmation()).isFalse();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.allowedNextStatus()).isEqualTo(ActionStatus.PROPOSED);
    }

    @Test
    void updateMemoryActionAlwaysRequiresConfirmation() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.UPDATE_MEMORY,
                0.92,
                RiskLevel.MEDIUM,
                true,
                Map.of("field", "customer.budget")
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.reason()).contains("Persistent memory");
    }

    @Test
    void paymentIntentRequiresConfirmationAndIsBlockedFromMvpExecution() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.PAYMENT_INTENT,
                0.91,
                RiskLevel.HIGH,
                true,
                Map.of("amount", "200", "currency", "USD")
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isTrue();
        assertThat(decision.allowedNextStatus()).isEqualTo(ActionStatus.BLOCKED);
        assertThat(decision.reason()).contains("cannot be executed in the MVP");
    }

    @Test
    void refundRequestRequiresConfirmationBeforeExternalAction() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.REFUND_REQUEST,
                0.91,
                RiskLevel.HIGH,
                true,
                Map.of("subscriptionId", "sub_123")
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.reason()).contains("Refund");
    }

    @Test
    void subscriptionSupportRequiresConfirmationBeforeExternalAction() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.SUBSCRIPTION_SUPPORT,
                0.91,
                RiskLevel.MEDIUM,
                true,
                Map.of("ticketDraft", "Please review my subscription")
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.reason()).contains("Subscription support");
    }

    @Test
    void criticalRiskActionIsBlocked() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.SUBSCRIPTION_SUPPORT,
                0.95,
                RiskLevel.CRITICAL,
                true,
                Map.of()
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isTrue();
        assertThat(decision.allowedNextStatus()).isEqualTo(ActionStatus.BLOCKED);
        assertThat(decision.reason()).contains("Critical");
    }

    @Test
    void lowConfidenceActionRequiresConfirmation() {
        ConfirmationDecision decision = policyEngine.evaluate(action(
                ActionType.DRAFT_MESSAGE,
                0.69,
                RiskLevel.LOW,
                false,
                Map.of()
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.reason()).contains("below 0.70");
    }

    @Test
    void sensitiveMemoryUpdateRequiresConfirmationAndEvidence() {
        ConfirmationDecision decision = policyEngine.evaluate(new MemoryUpdate(
                "customer.paymentPreference",
                null,
                "prefers invoices",
                "Alex said invoices are easier",
                0.86,
                true
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.reason()).contains("Sensitive memory");
    }

    @Test
    void sensitiveMemoryUpdateWithoutEvidenceIsBlocked() {
        ConfirmationDecision decision = policyEngine.evaluate(new MemoryUpdate(
                "customer.paymentPreference",
                null,
                "prefers invoices",
                " ",
                0.86,
                true
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isTrue();
        assertThat(decision.allowedNextStatus()).isEqualTo(ActionStatus.BLOCKED);
        assertThat(decision.reason()).contains("evidence text");
    }

    @Test
    void nonSensitiveMemoryUpdateStillRequiresConfirmation() {
        ConfirmationDecision decision = policyEngine.evaluate(new MemoryUpdate(
                "contact.preferredLanguage",
                null,
                "zh",
                null,
                0.90,
                true
        ));

        assertThat(decision.requiresConfirmation()).isTrue();
        assertThat(decision.blocked()).isFalse();
        assertThat(decision.reason()).contains("Persistent memory");
    }

    private ActionContract action(
            ActionType type,
            double confidence,
            RiskLevel riskLevel,
            boolean requiresConfirmation,
            Map<String, Object> payload
    ) {
        return new ActionContract(
                "act_" + type.name().toLowerCase(),
                type,
                "source text",
                new TargetEntity(EntityType.CONTACT, "contact_123", "Alex", 0.91),
                payload,
                confidence,
                riskLevel,
                requiresConfirmation,
                ActionStatus.PROPOSED,
                Instant.parse("2026-05-25T12:00:00Z")
        );
    }
}
