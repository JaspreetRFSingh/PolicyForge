package com.policyforge.auth.token;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Map;

/**
 * Discovers OIDC configuration from the identity provider.
 */
@Component
public class OidcDiscoveryClient {

    private static final Logger log = LoggerFactory.getLogger(OidcDiscoveryClient.class);

    private final String issuerUri;
    private final RestTemplate restTemplate;
    private volatile OidcConfiguration configuration;

    public OidcDiscoveryClient(
            @Value("${policyforge.oauth2.issuer-uri:}") String issuerUri,
            RestTemplateBuilder restTemplateBuilder) {
        this.issuerUri = issuerUri;
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
    }

    /**
     * Fetches OIDC configuration from the well-known endpoint.
     */
    public synchronized OidcConfiguration discover() {
        if (configuration != null) {
            return configuration;
        }

        if (issuerUri == null || issuerUri.isBlank()) {
            log.warn("No issuer URI configured, OIDC discovery disabled");
            return null;
        }

        try {
            String wellKnownUrl = issuerUri.endsWith("/")
                    ? issuerUri + ".well-known/openid-configuration"
                    : issuerUri + "/.well-known/openid-configuration";

            configuration = restTemplate.getForObject(wellKnownUrl, OidcConfiguration.class);
            log.info("Discovered OIDC configuration: issuer={}", configuration != null ? configuration.issuer() : "null");
            return configuration;
        } catch (Exception e) {
            log.error("Failed to discover OIDC configuration", e);
            return null;
        }
    }

    public String getJwkSetUri() {
        OidcConfiguration config = discover();
        return config != null ? config.jwksUri() : null;
    }

    public String getIntrospectionUri() {
        OidcConfiguration config = discover();
        return config != null ? config.introspectionEndpoint() : null;
    }

    public record OidcConfiguration(
            String issuer,
            String jwksUri,
            String introspectionEndpoint,
            String authorizationEndpoint,
            String tokenEndpoint
    ) {}
}
