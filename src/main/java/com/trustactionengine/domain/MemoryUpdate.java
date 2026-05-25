package com.trustactionengine.domain;

import java.util.Objects;

public record MemoryUpdate(
        String field,
        String oldValue,
        String newValue,
        String evidenceTextSpan,
        double confidence,
        boolean requiresConfirmation
) {

    public MemoryUpdate {
        Objects.requireNonNull(field, "field is required");
        Objects.requireNonNull(newValue, "newValue is required");
        requireConfidenceRange(confidence);
    }

    private static void requireConfidenceRange(double value) {
        if (value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException("confidence must be between 0.0 and 1.0");
        }
    }
}
