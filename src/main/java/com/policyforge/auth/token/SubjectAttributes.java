package com.policyforge.auth.token;

import java.util.Map;

/**
 * Represents extracted subject attributes from a token.
 */
public record SubjectAttributes(
        String subjectId,
        Map<String, Object> claims
) {
    public static SubjectAttributes anonymous() {
        return new SubjectAttributes("anonymous", Map.of());
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getStringAttributes() {
        return claims.entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue() != null ? e.getValue().toString() : ""
                ));
    }
}
