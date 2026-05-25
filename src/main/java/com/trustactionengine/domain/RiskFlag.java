package com.trustactionengine.domain;

import java.util.Objects;

public record RiskFlag(
        RiskType type,
        RiskLevel severity,
        String reason
) {

    public RiskFlag {
        Objects.requireNonNull(type, "type is required");
        Objects.requireNonNull(severity, "severity is required");
        Objects.requireNonNull(reason, "reason is required");
    }
}
