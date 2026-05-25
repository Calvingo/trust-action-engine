package com.trustactionengine.domain;

public enum AuditEventType {
    ACTION_PROPOSED,
    CONFIRMATION_REQUIRED,
    ACTION_CONFIRMED,
    ACTION_REJECTED,
    ACTION_EXECUTED,
    ACTION_BLOCKED
}
