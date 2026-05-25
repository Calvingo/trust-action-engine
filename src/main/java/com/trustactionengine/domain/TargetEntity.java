package com.trustactionengine.domain;

import java.util.Objects;

public record TargetEntity(
        EntityType entityType,
        String entityId,
        String displayName,
        double matchConfidence
) {

    public TargetEntity {
        Objects.requireNonNull(entityType, "entityType is required");
        requireConfidenceRange(matchConfidence, "matchConfidence");
    }

    private static void requireConfidenceRange(double value, String fieldName) {
        if (value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException(fieldName + " must be between 0.0 and 1.0");
        }
    }
}
