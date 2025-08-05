package com.policyforge.pdp.engine;

import com.policyforge.pap.model.Policy;
import com.policyforge.pap.repository.PolicyRepository;
import com.policyforge.pdp.cache.DecisionCache;
import com.policyforge.pdp.model.AuthorizationDecision;
import com.policyforge.pdp.model.AuthorizationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyEvaluatorTest {

    @Mock
    private PolicyRepository policyRepository;

    private AttributeMatcher attributeMatcher;
    private DecisionCache decisionCache;
    private PolicyEvaluator evaluator;

    @BeforeEach
    void setUp() {
        attributeMatcher = new AttributeMatcher();
        decisionCache = new DecisionCache(1000, 300);
        evaluator = new PolicyEvaluator(policyRepository, attributeMatcher, decisionCache);
    }

    @Test
    void shouldAllowWhenPolicyMatches() {
        Policy policy = createTestPolicy(Policy.Effect.ALLOW);
        when(policyRepository.findByTargetResourceAndTargetActionAndActiveTrue("document", "read"))
                .thenReturn(List.of(policy));

        AuthorizationRequest request = new AuthorizationRequest(
                "user1", "read", "document",
                Map.of("department", "engineering"),
                null
        );

        AuthorizationDecision decision = evaluator.evaluate(request);

        assertTrue(decision.allowed());
        assertEquals(1, decision.matchedPolicies().size());
    }

    @Test
    void shouldDenyWhenNoPolicyMatches() {
        when(policyRepository.findByTargetResourceAndTargetActionAndActiveTrue("document", "delete"))
                .thenReturn(List.of());

        AuthorizationRequest request = new AuthorizationRequest(
                "user1", "delete", "document",
                Map.of(),
                null
        );

        AuthorizationDecision decision = evaluator.evaluate(request);

        assertFalse(decision.allowed());
        assertTrue(decision.reason().contains("default deny"));
    }

    @Test
    void shouldDenyWhenDenyPolicyMatches() {
        Policy denyPolicy = createTestPolicy(Policy.Effect.DENY);
        when(policyRepository.findByTargetResourceAndTargetActionAndActiveTrue("document", "read"))
                .thenReturn(List.of(denyPolicy));

        AuthorizationRequest request = new AuthorizationRequest(
                "user1", "read", "document",
                Map.of("department", "engineering"),
                null
        );

        AuthorizationDecision decision = evaluator.evaluate(request);

        assertFalse(decision.allowed());
    }

    @Test
    void shouldCacheDecision() {
        Policy policy = createTestPolicy(Policy.Effect.ALLOW);
        when(policyRepository.findByTargetResourceAndTargetActionAndActiveTrue("document", "read"))
                .thenReturn(List.of(policy));

        AuthorizationRequest request = new AuthorizationRequest(
                "user1", "read", "document",
                Map.of("department", "engineering"),
                null
        );

        // First evaluation
        AuthorizationDecision decision1 = evaluator.evaluate(request);
        assertTrue(decision1.allowed());

        // Second evaluation should hit cache
        AuthorizationDecision decision2 = evaluator.evaluate(request);
        assertTrue(decision2.allowed());
        assertEquals("cached", decision2.reason());

        verify(policyRepository, times(1))
                .findByTargetResourceAndTargetActionAndActiveTrue("document", "read");
    }

    @Test
    void shouldHandleWildcardResource() {
        Policy policy = createTestPolicy(Policy.Effect.ALLOW);
        policy.setTargetResource("*");
        when(policyRepository.findByTargetResourceAndActiveTrue("*"))
                .thenReturn(List.of(policy));

        AuthorizationRequest request = new AuthorizationRequest(
                "user1", "read", "any-resource",
                Map.of("department", "engineering"),
                null
        );

        AuthorizationDecision decision = evaluator.evaluate(request);

        assertTrue(decision.allowed());
    }

    private Policy createTestPolicy(Policy.Effect effect) {
        Policy policy = new Policy();
        policy.setId("policy-1");
        policy.setName("test-policy");
        policy.setTargetResource("document");
        policy.setTargetAction("read");
        policy.setConditions(List.of("user.department == \"engineering\""));
        policy.setEffect(effect);
        policy.setOperator(Policy.LogicalOperator.AND);
        policy.setActive(true);
        policy.setVersion(1);
        return policy;
    }
}
