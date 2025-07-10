package com.policyforge.api;

import com.policyforge.audit.AuditLogger;
import com.policyforge.audit.AuthorizationMetrics;
import com.policyforge.audit.model.AuditEvent;
import com.policyforge.auth.token.SubjectAttributes;
import com.policyforge.auth.token.TokenIntrospector;
import com.policyforge.pdp.model.AuthorizationDecision;
import com.policyforge.pdp.model.AuthorizationRequest;
import com.policyforge.pdp.service.PolicyDecisionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class AuthorizationController {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationController.class);

    private final PolicyDecisionService policyDecisionService;
    private final TokenIntrospector tokenIntrospector;
    private final AuditLogger auditLogger;
    private final AuthorizationMetrics metrics;

    public AuthorizationController(PolicyDecisionService policyDecisionService,
                                   TokenIntrospector tokenIntrospector,
                                   AuditLogger auditLogger,
                                   AuthorizationMetrics metrics) {
        this.policyDecisionService = policyDecisionService;
        this.tokenIntrospector = tokenIntrospector;
        this.auditLogger = auditLogger;
        this.metrics = metrics;
    }

    /**
     * Main authorization endpoint.
     * POST /api/v1/authorize
     */
    @PostMapping("/authorize")
    public ResponseEntity<AuthorizationResponse> authorize(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody AuthorizationRequestBody request) {

        String token = extractToken(authHeader, request.token());
        SubjectAttributes subject = tokenIntrospector.introspect(token);

        AuthorizationRequest authRequest = new AuthorizationRequest(
                subject.subjectId(),
                request.action(),
                request.resource(),
                request.context(),
                token
        );

        long startTime = System.currentTimeMillis();
        AuthorizationDecision decision = policyDecisionService.decide(authRequest);
        long elapsed = System.currentTimeMillis() - startTime;

        // Record metrics
        metrics.recordDecision(decision.allowed(), decision.evaluationTimeMs());
        if ("cached".equals(decision.reason())) {
            metrics.recordCacheHit();
        } else {
            metrics.recordCacheMiss();
        }

        // Audit log
        auditLogger.log(AuditEvent.of(
                subject.subjectId(), request.action(), request.resource(),
                decision.allowed(), decision.reason(), decision.matchedPolicies(),
                decision.evaluationTimeMs(), decision.reason()
        ));

        return ResponseEntity.ok(new AuthorizationResponse(
                decision.allowed(),
                decision.reason(),
                decision.matchedPolicies(),
                elapsed
        ));
    }

    /**
     * Batch authorization endpoint.
     */
    @PostMapping("/authorize/batch")
    public ResponseEntity<List<AuthorizationResponse>> batchAuthorize(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody BatchAuthorizationRequest request) {

        String token = request.token();
        SubjectAttributes subject = tokenIntrospector.introspect(token);

        List<AuthorizationResponse> responses = request.requests().stream()
                .map(req -> {
                    AuthorizationRequest authRequest = new AuthorizationRequest(
                            subject.subjectId(),
                            req.action(),
                            req.resource(),
                            req.context(),
                            token
                    );
                    AuthorizationDecision decision = policyDecisionService.decide(authRequest);
                    return new AuthorizationResponse(
                            decision.allowed(),
                            decision.reason(),
                            decision.matchedPolicies(),
                            decision.evaluationTimeMs()
                    );
                })
                .toList();

        return ResponseEntity.ok(responses);
    }

    private String extractToken(String authHeader, String bodyToken) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return bodyToken;
    }

    public record AuthorizationRequestBody(
            String action,
            String resource,
            Map<String, String> context,
            String token
    ) {}

    public record AuthorizationResponse(
            boolean allowed,
            String reason,
            List<String> matchedPolicies,
            long evaluationTimeMs
    ) {}

    public record BatchAuthorizationRequest(
            List<AuthorizationRequestBody> requests,
            String token
    ) {}
}
