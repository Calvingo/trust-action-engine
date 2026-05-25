package com.trustactionengine.parser;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionStatus;
import com.trustactionengine.domain.ActionType;
import com.trustactionengine.domain.AuditEvent;
import com.trustactionengine.domain.AuditEventType;
import com.trustactionengine.domain.RiskLevel;
import com.trustactionengine.domain.TargetEntity;
import com.trustactionengine.policy.ConfirmationDecision;
import com.trustactionengine.policy.ConfirmationPolicyEngine;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class ParserSupport {

    private ParserSupport() {
    }

    static ActionContract proposedAction(
            ConfirmationPolicyEngine policyEngine,
            String actionId,
            ActionType type,
            String sourceTextSpan,
            TargetEntity targetEntity,
            Map<String, Object> payload,
            double confidence,
            RiskLevel riskLevel,
            Instant createdAt
    ) {
        ActionContract initial = new ActionContract(
                actionId,
                type,
                sourceTextSpan,
                targetEntity,
                payload,
                confidence,
                riskLevel,
                riskLevel == RiskLevel.HIGH || riskLevel == RiskLevel.CRITICAL,
                ActionStatus.PROPOSED,
                createdAt
        );
        ConfirmationDecision decision = policyEngine.evaluate(initial);
        return new ActionContract(
                initial.actionId(),
                initial.type(),
                initial.sourceTextSpan(),
                initial.targetEntity(),
                withPolicyDetails(initial.payload(), decision),
                initial.confidence(),
                initial.riskLevel(),
                decision.requiresConfirmation(),
                decision.blocked() ? ActionStatus.BLOCKED : ActionStatus.PROPOSED,
                initial.createdAt()
        );
    }

    static List<AuditEvent> auditEvents(List<ActionContract> actions, Instant timestamp) {
        List<AuditEvent> events = new ArrayList<>();
        int counter = 1;
        for (ActionContract action : actions) {
            events.add(new AuditEvent(
                    eventId(counter++),
                    action.actionId(),
                    AuditEventType.ACTION_PROPOSED,
                    "system",
                    timestamp,
                    Map.of("actionType", action.type().name(), "riskLevel", action.riskLevel().name())
            ));
            if (action.requiresConfirmation()) {
                events.add(new AuditEvent(
                        eventId(counter++),
                        action.actionId(),
                        AuditEventType.CONFIRMATION_REQUIRED,
                        "system",
                        timestamp,
                        Map.of("reason", action.payload().getOrDefault("policyReason", "confirmation required"))
                ));
            }
            if (action.status() == ActionStatus.BLOCKED) {
                events.add(new AuditEvent(
                        eventId(counter++),
                        action.actionId(),
                        AuditEventType.ACTION_BLOCKED,
                        "system",
                        timestamp,
                        Map.of("reason", action.payload().getOrDefault("policyReason", "blocked by policy"))
                ));
            }
        }
        return events;
    }

    private static Map<String, Object> withPolicyDetails(Map<String, Object> payload, ConfirmationDecision decision) {
        java.util.LinkedHashMap<String, Object> updated = new java.util.LinkedHashMap<>(payload);
        updated.put("policyReason", decision.reason());
        updated.put("allowedNextStatus", decision.allowedNextStatus().name());
        return Map.copyOf(updated);
    }

    private static String eventId(int counter) {
        return "evt_%03d".formatted(counter);
    }
}
