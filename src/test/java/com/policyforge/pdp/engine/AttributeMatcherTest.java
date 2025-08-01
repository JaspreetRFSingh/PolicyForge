package com.policyforge.pdp.engine;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AttributeMatcherTest {

    private final AttributeMatcher matcher = new AttributeMatcher();

    @Test
    void shouldMatchEqualityCondition() {
        boolean result = matcher.matches(
                "user.department == \"engineering\"",
                Map.of("department", "engineering"),
                Map.of(),
                Map.of()
        );
        assertTrue(result);
    }

    @Test
    void shouldNotMatchWhenValueDiffers() {
        boolean result = matcher.matches(
                "user.department == \"engineering\"",
                Map.of("department", "marketing"),
                Map.of(),
                Map.of()
        );
        assertFalse(result);
    }

    @Test
    void shouldMatchNumericComparison() {
        boolean result = matcher.matches(
                "resource.sensitivity < 3",
                Map.of(),
                Map.of("sensitivity", "2"),
                Map.of()
        );
        assertTrue(result);
    }

    @Test
    void shouldMatchInOperator() {
        boolean result = matcher.matches(
                "user.role in \"admin,editor\"",
                Map.of("role", "admin"),
                Map.of(),
                Map.of()
        );
        assertTrue(result);
    }

    @Test
    void shouldMatchContainsOperator() {
        boolean result = matcher.matches(
                "user.permissions contains \"write\"",
                Map.of("permissions", "read,write,delete"),
                Map.of(),
                Map.of()
        );
        assertTrue(result);
    }

    @Test
    void shouldHandleNotOperator() {
        boolean result = matcher.matches(
                "NOT user.department == \"marketing\"",
                Map.of("department", "engineering"),
                Map.of(),
                Map.of()
        );
        assertTrue(result);
    }

    @Test
    void shouldReturnFalseForInvalidExpression() {
        boolean result = matcher.matches(
                "invalid expression here",
                Map.of(),
                Map.of(),
                Map.of()
        );
        assertFalse(result);
    }
}
