package com.policyforge.grpc;

import com.policyforge.audit.AuditLogger;
import com.policyforge.audit.AuthorizationMetrics;
import com.policyforge.audit.model.AuditEvent;
import com.policyforge.auth.token.SubjectAttributes;
import com.policyforge.auth.token.TokenIntrospector;
import com.policyforge.pdp.model.AuthorizationDecision;
import com.policyforge.pdp.model.AuthorizationRequest;
import com.policyforge.pdp.service.PolicyDecisionService;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * gRPC service implementation for policy decisions.
 */
@GrpcService
public class PolicyDecisionGrpcService extends PolicyDecisionServiceGrpc.PolicyDecisionServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(PolicyDecisionGrpcService.class);

    private final PolicyDecisionService policyDecisionService;
    private final TokenIntrospector tokenIntrospector;
    private final AuditLogger auditLogger;
    private final AuthorizationMetrics metrics;

    public PolicyDecisionGrpcService(PolicyDecisionService policyDecisionService,
                                     TokenIntrospector tokenIntrospector,
                                     AuditLogger auditLogger,
                                     AuthorizationMetrics metrics) {
        this.policyDecisionService = policyDecisionService;
        this.tokenIntrospector = tokenIntrospector;
        this.auditLogger = auditLogger;
        this.metrics = metrics;
    }

    @Override
    public void isAuthorized(AuthorizationRequestProto request,
                            StreamObserver<AuthorizationResponseProto> responseObserver) {
        long startTime = System.currentTimeMillis();

        SubjectAttributes subject = tokenIntrospector.introspect(request.getToken());

        AuthorizationRequest authRequest = new AuthorizationRequest(
                subject.subjectId(),
                request.getAction(),
                request.getResource(),
                request.getContextMap(),
                request.getToken()
        );

        AuthorizationDecision decision = policyDecisionService.decide(authRequest);
        long elapsed = System.currentTimeMillis() - startTime;

        metrics.recordDecision(decision.allowed(), decision.evaluationTimeMs());

        auditLogger.log(AuditEvent.of(
                subject.subjectId(), request.getAction(), request.getResource(),
                decision.allowed(), decision.reason(), decision.matchedPolicies(),
                decision.evaluationTimeMs(), "grpc"
        ));

        AuthorizationResponseProto response = AuthorizationResponseProto.newBuilder()
                .setAllowed(decision.allowed())
                .setReason(decision.reason())
                .addAllMatchedPolicies(decision.matchedPolicies())
                .setEvaluationTimeMs(decision.evaluationTimeMs())
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    public void batchIsAuthorized(BatchAuthorizationRequestProto request,
                                  StreamObserver<BatchAuthorizationResponseProto> responseObserver) {
        List<AuthorizationResponseProto> responses = request.getRequestsList().stream()
                .map(req -> {
                    SubjectAttributes subject = tokenIntrospector.introspect(req.getToken());
                    AuthorizationRequest authRequest = new AuthorizationRequest(
                            subject.subjectId(),
                            req.getAction(),
                            req.getResource(),
                            req.getContextMap(),
                            req.getToken()
                    );
                    AuthorizationDecision decision = policyDecisionService.decide(authRequest);
                    return AuthorizationResponseProto.newBuilder()
                            .setAllowed(decision.allowed())
                            .setReason(decision.reason())
                            .addAllMatchedPolicies(decision.matchedPolicies())
                            .setEvaluationTimeMs(decision.evaluationTimeMs())
                            .build();
                })
                .toList();

        BatchAuthorizationResponseProto response = BatchAuthorizationResponseProto.newBuilder()
                .addAllResponses(responses)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
