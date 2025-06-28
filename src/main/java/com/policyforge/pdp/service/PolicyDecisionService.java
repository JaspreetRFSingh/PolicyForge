package com.policyforge.pdp.service;

import com.policyforge.pdp.engine.PolicyEvaluator;
import com.policyforge.pdp.model.AuthorizationDecision;
import com.policyforge.pdp.model.AuthorizationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * High-level policy decision service that coordinates token introspection
 * and policy evaluation.
 */
@Service
public class PolicyDecisionService {

    private static final Logger log = LoggerFactory.getLogger(PolicyDecisionService.class);

    private final PolicyEvaluator policyEvaluator;

    public PolicyDecisionService(PolicyEvaluator policyEvaluator) {
        this.policyEvaluator = policyEvaluator;
    }

    /**
     * Makes an authorization decision for the given request.
     */
    public AuthorizationDecision decide(AuthorizationRequest request) {
        log.debug("Processing authorization request for subject: {}", request.subjectId());
        return policyEvaluator.evaluate(request);
    }

    /**
     * Makes batch authorization decisions.
     */
    public java.util.List<AuthorizationDecision> decideBatch(java.util.List<AuthorizationRequest> requests) {
        return requests.stream()
                .map(this::decide)
                .toList();
    }
}
