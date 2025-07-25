package com.policyforge.sdk;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Lightweight Java client SDK for PolicyForge.
 * Other services can embed this to make authorization decisions.
 */
public class PolicyForgeClient {

    private final String baseUrl;
    private final java.net.http.HttpClient httpClient;
    private final String apiKey;

    public PolicyForgeClient(String baseUrl) {
        this(baseUrl, null);
    }

    public PolicyForgeClient(String baseUrl, String apiKey) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(5))
                .build();
    }

    /**
     * Checks if a subject is authorized to perform an action on a resource.
     */
    public CompletableFuture<DecisionResult> isAuthorized(String subjectId, String action,
                                                          String resource, Map<String, String> context,
                                                          String token) {
        AuthorizationRequest request = new AuthorizationRequest(action, resource, context, token);

        java.net.http.HttpRequest httpRequest = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create(baseUrl + "/api/v1/authorize"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(toJson(request)))
                .build();

        return httpClient.sendAsync(httpRequest, java.net.http.HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() == 200) {
                        return fromJson(response.body(), DecisionResult.class);
                    }
                    return new DecisionResult(false, "HTTP " + response.statusCode(), List.of(), 0);
                });
    }

    /**
     * Synchronous authorization check.
     */
    public DecisionResult isAuthorizedSync(String subjectId, String action,
                                           String resource, Map<String, String> context,
                                           String token) {
        return isAuthorized(subjectId, action, resource, context, token).join();
    }

    private String toJson(Object obj) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(obj);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private <T> T fromJson(String json, Class<T> clazz) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(json, clazz);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public record AuthorizationRequest(
            String action,
            String resource,
            Map<String, String> context,
            String token
    ) {}

    public record DecisionResult(
            boolean allowed,
            String reason,
            List<String> matchedPolicies,
            long evaluationTimeMs
    ) {}
}
