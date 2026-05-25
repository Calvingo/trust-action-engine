package com.trustactionengine.policy;

import com.trustactionengine.domain.ActionStatus;

import java.util.Objects;

public record ConfirmationDecision(
        boolean requiresConfirmation,
        boolean blocked,
        String reason,
        ActionStatus allowedNextStatus
) {

    public ConfirmationDecision {
        Objects.requireNonNull(reason, "reason is required");
        Objects.requireNonNull(allowedNextStatus, "allowedNextStatus is required");
    }
}
