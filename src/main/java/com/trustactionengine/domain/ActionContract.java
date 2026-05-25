package com.trustactionengine.domain;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record ActionContract(
        String actionId,
        ActionType type,
        String sourceTextSpan,
        TargetEntity targetEntity,
        Map<String, Object> payload,
        double confidence,
        RiskLevel riskLevel,
        boolean requiresConfirmation,
        ActionStatus status,
        Instant createdAt
) {

    public ActionContract {
        Objects.requireNonNull(actionId, "actionId is required");
        Objects.requireNonNull(type, "type is required");
        Objects.requireNonNull(riskLevel, "riskLevel is required");
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
        requireConfidenceRange(confidence);
        requireConfirmationForHighRisk(riskLevel, requiresConfirmation);
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }

    private static void requireConfidenceRange(double value) {
        if (value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException("confidence must be between 0.0 and 1.0");
        }
    }

    private static void requireConfirmationForHighRisk(RiskLevel riskLevel, boolean requiresConfirmation) {
        if ((riskLevel == RiskLevel.HIGH || riskLevel == RiskLevel.CRITICAL) && !requiresConfirmation) {
            throw new IllegalArgumentException("high-risk and critical actions require confirmation");
        }
    }
}
