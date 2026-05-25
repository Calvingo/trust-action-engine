package com.trustactionengine.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ActionContractTests {

    @Test
    void rejectsHighRiskActionWithoutConfirmation() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> action(RiskLevel.HIGH, false))
                .withMessageContaining("require confirmation");
    }

    @Test
    void rejectsCriticalActionWithoutConfirmation() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> action(RiskLevel.CRITICAL, false))
                .withMessageContaining("require confirmation");
    }

    @Test
    void allowsHighRiskActionWithConfirmation() {
        ActionContract contract = action(RiskLevel.HIGH, true);

        assertThat(contract.requiresConfirmation()).isTrue();
        assertThat(contract.riskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    void allowsLowRiskActionWithoutConfirmation() {
        ActionContract contract = action(RiskLevel.LOW, false);

        assertThat(contract.requiresConfirmation()).isFalse();
        assertThat(contract.riskLevel()).isEqualTo(RiskLevel.LOW);
    }

    private ActionContract action(RiskLevel riskLevel, boolean requiresConfirmation) {
        return new ActionContract(
                "act_001",
                ActionType.PAYMENT_INTENT,
                "pay Alex $200 tomorrow",
                new TargetEntity(EntityType.PAYMENT_RECIPIENT, "contact_123", "Alex", 0.92),
                Map.of("amount", "200", "currency", "USD"),
                0.88,
                riskLevel,
                requiresConfirmation,
                ActionStatus.PROPOSED,
                Instant.parse("2026-05-25T12:00:00Z")
        );
    }
}
