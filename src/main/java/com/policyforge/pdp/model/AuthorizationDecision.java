package com.policyforge.pdp.model;

import java.util.List;

/**
 * Represents the decision returned by the Policy Decision Point.
 */
public record AuthorizationDecision(
        boolean allowed,
        String reason,
        List<String> matchedPolicies,
        long evaluationTimeMs
) {
    public static AuthorizationDecision deny(String reason) {
        return new AuthorizationDecision(false, reason, List.of(), 0);
    }

    public static AuthorizationDecision allow(String reason, List<String> matchedPolicies, long evaluationTimeMs) {
        return new AuthorizationDecision(true, reason, matchedPolicies, evaluationTimeMs);
    }

    public static AuthorizationDecision cached(boolean allowed, List<String> matchedPolicies) {
        return new AuthorizationDecision(allowed, "cached", matchedPolicies, 0);
    }
}
