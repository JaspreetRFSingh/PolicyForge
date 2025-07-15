package com.policyforge.audit.model;

import java.time.Instant;
import java.util.List;

/**
 * Represents an audit event for an authorization decision.
 */
public record AuditEvent(
        Instant timestamp,
        String subjectId,
        String action,
        String resource,
        boolean allowed,
        String reason,
        List<String> matchedPolicies,
        long evaluationTimeMs,
        String decisionType // "cached", "evaluated", "fallback"
) {
    public AuditEvent {
        if (timestamp == null) {
            timestamp = Instant.now();
        }
    }

    public static AuditEvent of(String subjectId, String action, String resource,
                                boolean allowed, String reason, List<String> matchedPolicies,
                                long evaluationTimeMs, String decisionType) {
        return new AuditEvent(
                Instant.now(), subjectId, action, resource, allowed, reason,
                matchedPolicies, evaluationTimeMs, decisionType
        );
    }
}
