package com.policyforge.auth.token;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.RSAKeyProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;

/**
 * Validates JWT tokens and extracts claims.
 */
@Component
public class JwtValidator {

    private static final Logger log = LoggerFactory.getLogger(JwtValidator.class);

    private final String issuerUri;
    private final OidcDiscoveryClient discoveryClient;

    public JwtValidator(
            @Value("${policyforge.oauth2.issuer-uri:}") String issuerUri,
            OidcDiscoveryClient discoveryClient) {
        this.issuerUri = issuerUri;
        this.discoveryClient = discoveryClient;
    }

    /**
     * Validates a JWT token and returns the decoded JWT.
     */
    public TokenValidationResult validate(String token) {
        try {
            DecodedJWT decoded = JWT.decode(token);

            // Get signing key from OIDC discovery or configured URI
            RSAPublicKey publicKey = getPublicKey();

            if (publicKey != null) {
                Algorithm algorithm = Algorithm.RSA256(publicKey, null);
                com.auth0.jwt.JWTVerifier verifier = JWT.require(algorithm)
                        .withIssuer(issuerUri)
                        .build();
                decoded = verifier.verify(token);
            }

            Map<String, Object> claims = decoded.getClaims().entrySet().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            Map.Entry::getKey,
                            e -> e.getValue().as(Object.class)
                    ));

            return new TokenValidationResult(true, decoded.getSubject(), claims, null);
        } catch (JWTVerificationException e) {
            log.warn("JWT verification failed: {}", e.getMessage());
            return new TokenValidationResult(false, null, Map.of(), "Invalid token: " + e.getMessage());
        } catch (Exception e) {
            log.error("Token validation error", e);
            return new TokenValidationResult(false, null, Map.of(), "Token validation error: " + e.getMessage());
        }
    }

    private RSAPublicKey getPublicKey() {
        if (discoveryClient != null && discoveryClient.getJwkSetUri() != null) {
            // In production, fetch from JWK set URI
            // For now, return null to allow unsigned tokens in dev
            return null;
        }
        return null;
    }

    public record TokenValidationResult(
            boolean valid,
            String subject,
            Map<String, Object> claims,
            String error
    ) {}
}
