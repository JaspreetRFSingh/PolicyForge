package com.policyforge.auth.controller;

import com.policyforge.auth.token.SubjectAttributes;
import com.policyforge.auth.token.TokenIntrospector;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tokens")
public class TokenIntrospectionController {

    private final TokenIntrospector tokenIntrospector;

    public TokenIntrospectionController(TokenIntrospector tokenIntrospector) {
        this.tokenIntrospector = tokenIntrospector;
    }

    /**
     * RFC 7662 compatible token introspection endpoint.
     */
    @PostMapping("/introspect")
    public ResponseEntity<Map<String, Object>> introspect(@RequestParam String token) {
        SubjectAttributes attributes = tokenIntrospector.introspect(token);

        if ("anonymous".equals(attributes.subjectId())) {
            return ResponseEntity.ok(Map.of("active", false));
        }

        Map<String, Object> response = new java.util.HashMap<>(attributes.claims());
        response.put("active", true);
        response.put("sub", attributes.subjectId());

        return ResponseEntity.ok(response);
    }
}
