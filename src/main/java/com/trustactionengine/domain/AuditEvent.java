package com.trustactionengine.domain;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record AuditEvent(
        String eventId,
        String actionId,
        AuditEventType eventType,
        String actor,
        Instant timestamp,
        Map<String, Object> details
) {

    public AuditEvent {
        Objects.requireNonNull(eventId, "eventId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(actor, "actor is required");
        Objects.requireNonNull(timestamp, "timestamp is required");
        details = details == null ? Map.of() : Map.copyOf(details);
    }
}
