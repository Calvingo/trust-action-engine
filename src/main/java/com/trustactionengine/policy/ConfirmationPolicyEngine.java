package com.trustactionengine.policy;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionStatus;
import com.trustactionengine.domain.ActionType;
import com.trustactionengine.domain.MemoryUpdate;
import com.trustactionengine.domain.RiskLevel;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ConfirmationPolicyEngine {

    private static final double REMINDER_CONFIDENCE_THRESHOLD = 0.85;
    private static final double LOW_CONFIDENCE_THRESHOLD = 0.70;

    public ConfirmationDecision evaluate(ActionContract action) {
        Objects.requireNonNull(action, "action is required");

        if (action.riskLevel() == RiskLevel.CRITICAL) {
            return blocked("Critical risk actions are blocked from execution in the MVP.");
        }

        if (action.confidence() < LOW_CONFIDENCE_THRESHOLD) {
            return requiresConfirmation("Action confidence is below 0.70.");
        }

        return switch (action.type()) {
            case DRAFT_MESSAGE -> draftMessageDecision(action);
            case CREATE_REMINDER -> reminderDecision(action);
            case UPDATE_MEMORY -> requiresConfirmation("Persistent memory updates require user confirmation.");
            case PAYMENT_INTENT -> blocked("Payment intents require explicit confirmation and cannot be executed in the MVP.");
            case REFUND_REQUEST -> requiresConfirmation("Refund requests require confirmation before any external action.");
            case SUBSCRIPTION_SUPPORT -> requiresConfirmation("Subscription support actions require confirmation before any external action.");
        };
    }

    public ConfirmationDecision evaluate(MemoryUpdate memoryUpdate) {
        Objects.requireNonNull(memoryUpdate, "memoryUpdate is required");

        if (isSensitiveMemory(memoryUpdate) && isBlank(memoryUpdate.evidenceTextSpan())) {
            return blocked("Sensitive memory updates require evidence text before they can be proposed.");
        }

        if (isSensitiveMemory(memoryUpdate)) {
            return requiresConfirmation("Sensitive memory updates require user confirmation.");
        }

        return requiresConfirmation("Persistent memory updates require user confirmation.");
    }

    private ConfirmationDecision draftMessageDecision(ActionContract action) {
        if (action.riskLevel() == RiskLevel.LOW && !action.requiresConfirmation()) {
            return allowedDraft("Low-risk message drafts can be generated without confirmation, but must never be auto-sent.");
        }
        return requiresConfirmation("Message drafting is allowed, but this action carries risk or was marked confirmation-gated.");
    }

    private ConfirmationDecision reminderDecision(ActionContract action) {
        if (hasAmbiguousTime(action.payload())) {
            return requiresConfirmation("Reminder time is ambiguous.");
        }
        if (action.confidence() < REMINDER_CONFIDENCE_THRESHOLD) {
            return requiresConfirmation("Reminder confidence is below 0.85.");
        }
        return allowedDraft("Reminder can be proposed without confirmation because time is clear and confidence is high.");
    }

    private boolean hasAmbiguousTime(Map<String, Object> payload) {
        return Boolean.TRUE.equals(payload.get("timeAmbiguous"))
                || Boolean.TRUE.equals(payload.get("ambiguousTime"));
    }

    private boolean isSensitiveMemory(MemoryUpdate memoryUpdate) {
        String field = memoryUpdate.field().toLowerCase(Locale.ROOT);
        return field.contains("sensitive")
                || field.contains("payment")
                || field.contains("financial")
                || field.contains("budget")
                || field.contains("subscription")
                || field.contains("refund")
                || field.contains("private");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private ConfirmationDecision allowedDraft(String reason) {
        return new ConfirmationDecision(false, false, reason, ActionStatus.PROPOSED);
    }

    private ConfirmationDecision requiresConfirmation(String reason) {
        return new ConfirmationDecision(true, false, reason, ActionStatus.CONFIRMED);
    }

    private ConfirmationDecision blocked(String reason) {
        return new ConfirmationDecision(true, true, reason, ActionStatus.BLOCKED);
    }
}
