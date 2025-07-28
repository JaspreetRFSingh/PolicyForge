package com.policyforge.sdk;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Map;

/**
 * Spring Security integration for PolicyForge.
 * Use as: @PreAuthorize("@policyForgeInterceptor.isAuthorized('read', 'document')")
 */
public class PolicyForgeSpringInterceptor implements MethodInterceptor {

    private final CachingDecisionClient client;

    public PolicyForgeSpringInterceptor(String policyForgeUrl) {
        this.client = new CachingDecisionClient(policyForgeUrl);
    }

    /**
     * Checks if the current user is authorized to perform the action.
     */
    public boolean isAuthorized(String action, String resource) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }

        String token = extractToken(auth);
        String subjectId = auth.getName();

        Map<String, String> context = Map.of(
                "user.roles", auth.getAuthorities().toString()
        );

        PolicyForgeClient.DecisionResult result = client.isAuthorizedSync(
                subjectId, action, resource, context, token
        );

        return result.allowed();
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        if (!invocation.getMethod().isAnnotationPresent(Authorized.class)) {
            return invocation.proceed();
        }

        Authorized annotation = invocation.getMethod().getAnnotation(Authorized.class);
        String action = annotation.action();
        String resource = annotation.resource();

        if (!isAuthorized(action, resource)) {
            throw new AccessDeniedException("Access denied: " + action + " on " + resource);
        }

        return invocation.proceed();
    }

    private String extractToken(Authentication auth) {
        if (auth.getDetails() instanceof Jwt jwt) {
            return jwt.getTokenValue();
        }
        return "";
    }

    /**
     * Annotation for methods that require authorization.
     */
    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
    @java.lang.annotation.Target(java.lang.annotation.ElementType.METHOD)
    public @interface Authorized {
        String action();
        String resource();
    }
}
