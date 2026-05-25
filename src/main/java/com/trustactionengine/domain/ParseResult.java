package com.trustactionengine.domain;

import java.util.List;

public record ParseResult(
        List<TargetEntity> entities,
        List<MemoryUpdate> memoryUpdates,
        List<ActionContract> proposedActions,
        List<RiskFlag> riskFlags,
        List<AuditEvent> auditEvents
) {

    public ParseResult {
        entities = entities == null ? List.of() : List.copyOf(entities);
        memoryUpdates = memoryUpdates == null ? List.of() : List.copyOf(memoryUpdates);
        proposedActions = proposedActions == null ? List.of() : List.copyOf(proposedActions);
        riskFlags = riskFlags == null ? List.of() : List.copyOf(riskFlags);
        auditEvents = auditEvents == null ? List.of() : List.copyOf(auditEvents);
    }
}
