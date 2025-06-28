package com.policyforge.pdp.engine;

import com.policyforge.pap.model.Policy;
import com.policyforge.pap.repository.PolicyRepository;
import com.policyforge.pdp.cache.DecisionCache;
import com.policyforge.pdp.model.AuthorizationDecision;
import com.policyforge.pdp.model.AuthorizationRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Core policy evaluation engine.
 * Evaluates authorization requests against stored policies using ABAC logic.
 */
@Component
public class PolicyEvaluator {

    private static final Logger log = LoggerFactory.getLogger(PolicyEvaluator.class);

    private final PolicyRepository policyRepository;
    private final AttributeMatcher attributeMatcher;
    private final DecisionCache decisionCache;

    public PolicyEvaluator(PolicyRepository policyRepository,
                          AttributeMatcher attributeMatcher,
                          DecisionCache decisionCache) {
        this.policyRepository = policyRepository;
        this.attributeMatcher = attributeMatcher;
        this.decisionCache = decisionCache;
    }

    /**
     * Evaluates an authorization request against all applicable policies.
     * Uses cache for repeated requests and circuit breaker for resilience.
     */
    @CircuitBreaker(name = "policyStore", fallbackMethod = "fallbackEvaluate")
    public AuthorizationDecision evaluate(AuthorizationRequest request) {
        long startTime = System.currentTimeMillis();

        // Check cache first
        String cacheKey = request.cacheKey();
        AuthorizationDecision cached = decisionCache.get(cacheKey);
        if (cached != null) {
            log.debug("Cache hit for request: {}", cacheKey);
            return AuthorizationDecision.cached(cached.allowed(), cached.matchedPolicies());
        }

        // Fetch applicable policies
        List<Policy> applicablePolicies = policyRepository
                .findByTargetResourceAndTargetActionAndActiveTrue(request.resource(), request.action());

        if (applicablePolicies.isEmpty()) {
            // Try wildcard matches
            applicablePolicies = findWildcardPolicies(request);
        }

        // Evaluate policies
        List<String> matchedPolicyIds = new ArrayList<>();
        boolean hasDeny = false;
        boolean hasAllow = false;

        for (Policy policy : applicablePolicies) {
            boolean matches = evaluatePolicy(policy, request);
            if (matches) {
                matchedPolicyIds.add(policy.getId());
                if (policy.getEffect() == Policy.Effect.DENY) {
                    hasDeny = true;
                } else {
                    hasAllow = true;
                }
            }
        }

        // DENY takes precedence
        boolean allowed = !hasDeny && hasAllow;
        String reason = hasDeny ? "Denied by policy" : (hasAllow ? "Allowed by policy" : "No matching policy - default deny");

        long evaluationTime = System.currentTimeMillis() - startTime;
        AuthorizationDecision decision = new AuthorizationDecision(allowed, reason, matchedPolicyIds, evaluationTime);

        // Cache the result
        if (allowed || !matchedPolicyIds.isEmpty()) {
            decisionCache.put(cacheKey, decision);
        }

        log.debug("Evaluated request: subject={}, action={}, resource={}, allowed={}, time={}ms",
                request.subjectId(), request.action(), request.resource(), allowed, evaluationTime);

        return decision;
    }

    /**
     * Fallback method when circuit breaker is open.
     * Returns deny-by-default for safety.
     */
    public AuthorizationDecision fallbackEvaluate(AuthorizationRequest request, Throwable t) {
        log.warn("Circuit breaker open for policy store, denying request: {}", request.subjectId());
        return AuthorizationDecision.deny("Service degraded - circuit breaker open");
    }

    private boolean evaluatePolicy(Policy policy, AuthorizationRequest request) {
        if (policy.getConditions() == null || policy.getConditions().isEmpty()) {
            return true;
        }

        Map<String, String> subjectAttributes = request.context() != null ?
                new HashMap<>(request.context()) : new HashMap<>();
        Map<String, String> resourceAttributes = new HashMap<>();
        Map<String, String> context = request.context() != null ? request.context() : Map.of();

        Policy.LogicalOperator operator = policy.getOperator();

        if (operator == Policy.LogicalOperator.AND) {
            return policy.getConditions().stream()
                    .allMatch(cond -> attributeMatcher.matches(cond, subjectAttributes, resourceAttributes, context));
        } else if (operator == Policy.LogicalOperator.OR) {
            return policy.getConditions().stream()
                    .anyMatch(cond -> attributeMatcher.matches(cond, subjectAttributes, resourceAttributes, context));
        } else if (operator == Policy.LogicalOperator.NOT) {
            return policy.getConditions().stream()
                    .noneMatch(cond -> attributeMatcher.matches(cond, subjectAttributes, resourceAttributes, context));
        }

        return false;
    }

    private List<Policy> findWildcardPolicies(AuthorizationRequest request) {
        List<Policy> result = new ArrayList<>();

        // Check policies with wildcard resource
        result.addAll(policyRepository.findByTargetResourceAndActiveTrue("*"));

        // Check policies with wildcard action
        result.addAll(policyRepository.findByTargetActionAndActiveTrue("*"));

        return result;
    }
}
