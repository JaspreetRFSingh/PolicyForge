package com.policyforge.pap.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConditionParserTest {

    private final ConditionParser parser = new ConditionParser();

    @Test
    void shouldValidateEqualityExpression() {
        ConditionParser.ValidationResult result = parser.validate("user.department == \"engineering\"");
        assertTrue(result.isValid());
    }

    @Test
    void shouldValidateNumericComparison() {
        ConditionParser.ValidationResult result = parser.validate("resource.sensitivity < 3");
        assertTrue(result.isValid());
    }

    @Test
    void shouldValidateInExpression() {
        ConditionParser.ValidationResult result = parser.validate("user.role in \"admin,editor\"");
        assertTrue(result.isValid());
    }

    @Test
    void shouldValidateContainsExpression() {
        ConditionParser.ValidationResult result = parser.validate("user.permissions contains \"write\"");
        assertTrue(result.isValid());
    }

    @Test
    void shouldValidateNotExpression() {
        ConditionParser.ValidationResult result = parser.validate("NOT user.department == \"marketing\"");
        assertTrue(result.isValid());
    }

    @Test
    void shouldValidateBooleanLiteral() {
        ConditionParser.ValidationResult result = parser.validate("true");
        assertTrue(result.isValid());
    }

    @Test
    void shouldRejectEmptyExpression() {
        ConditionParser.ValidationResult result = parser.validate("");
        assertFalse(result.isValid());
        assertNotNull(result.error());
    }

    @Test
    void shouldRejectNullExpression() {
        ConditionParser.ValidationResult result = parser.validate(null);
        assertFalse(result.isValid());
    }
}
