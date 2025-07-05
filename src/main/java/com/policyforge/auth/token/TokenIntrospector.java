package com.policyforge.auth.token;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Introspects OAuth 2.0 tokens using RFC 7662 token introspection endpoint.
 */
@Component
public class TokenIntrospector {

    private static final Logger log = LoggerFactory.getLogger(TokenIntrospector.class);

    private final String introspectionUri;
    private final String clientId;
    private final String clientSecret;
    private final RestTemplate restTemplate;
    private final JwtValidator jwtValidator;

    public TokenIntrospector(
            @Value("${policyforge.oauth2.introspection-uri:}") String introspectionUri,
            @Value("${policyforge.oauth2.client-id:}") String clientId,
            @Value("${policyforge.oauth2.client-secret:}") String clientSecret,
            RestTemplateBuilder restTemplateBuilder,
            JwtValidator jwtValidator) {
        this.introspectionUri = introspectionUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
        this.jwtValidator = jwtValidator;
    }

    /**
     * Introspects a token, trying JWT validation first, then remote introspection.
     */
    public SubjectAttributes introspect(String token) {
        // Try local JWT validation first
        if (token.split("\\.").length == 3) {
            JwtValidator.TokenValidationResult jwtResult = jwtValidator.validate(token);
            if (jwtResult.valid()) {
                return new SubjectAttributes(jwtResult.subject(), jwtResult.claims());
            }
        }

        // Fall back to remote introspection
        if (introspectionUri != null && !introspectionUri.isBlank()) {
            return introspectRemote(token);
        }

        return SubjectAttributes.anonymous();
    }

    private SubjectAttributes introspectRemote(String token) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.setBasicAuth(clientId, clientSecret);

            String body = "token=" + token;

            HttpEntity<String> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.exchange(
                    introspectionUri, HttpMethod.POST, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                boolean active = Boolean.TRUE.equals(body.get("active"));

                if (active) {
                    Map<String, Object> attributes = new HashMap<>(body);
                    attributes.remove("active");
                    String sub = (String) attributes.getOrDefault("sub", "anonymous");
                    return new SubjectAttributes(sub, attributes);
                }
            }

            return SubjectAttributes.anonymous();
        } catch (Exception e) {
            log.error("Remote token introspection failed", e);
            return SubjectAttributes.anonymous();
        }
    }
}
