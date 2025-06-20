package com.policyforge.pdp.model;

import java.util.Map;

/**
 * Represents an authorization request to the Policy Decision Point.
 */
public record AuthorizationRequest(
        String subjectId,
        String action,
        String resource,
        Map<String, String> context,
        String token
) {
    public AuthorizationRequest {
        if (subjectId == null || subjectId.isBlank()) {
            throw new IllegalArgumentException("Subject ID cannot be null or empty");
        }
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("Action cannot be null or empty");
        }
        if (resource == null || resource.isBlank()) {
            throw new IllegalArgumentException("Resource cannot be null or empty");
        }
    }

    public String cacheKey() {
        return String.format("%s:%s:%s:%s", subjectId, action, resource, context.hashCode());
    }
}
