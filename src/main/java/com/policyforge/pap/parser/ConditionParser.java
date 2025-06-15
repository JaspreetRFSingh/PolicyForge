package com.policyforge.pap.parser;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Parses and validates policy condition expressions.
 */
@Component
public class ConditionParser {

    private static final Pattern ATTRIBUTE_PATH_PATTERN = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*\\.[a-zA-Z_][a-zA-Z0-9_.]*$");
    private static final Pattern COMPARISON_PATTERN = Pattern.compile(
            "^.+\\s*(==|!=|<=|>=|<|>)\\s*.+$");
    private static final Pattern IN_PATTERN = Pattern.compile("^.+\\s+in\\s+.+$");
    private static final Pattern CONTAINS_PATTERN = Pattern.compile("^.+\\s+contains\\s+.+$");
    private static final Pattern NOT_PATTERN = Pattern.compile("^NOT\\s+.+$");

    /**
     * Validates a condition expression syntax.
     */
    public ValidationResult validate(String expression) {
        if (expression == null || expression.isBlank()) {
            return new ValidationResult(false, "Expression cannot be empty");
        }

        try {
            expression = expression.trim();

            if (NOT_PATTERN.matcher(expression).matches()) {
                String inner = expression.substring(4).trim();
                ValidationResult innerResult = validate(inner);
                if (!innerResult.isValid()) {
                    return new ValidationResult(false, "Invalid NOT expression: " + innerResult.getError());
                }
            }

            if (COMPARISON_PATTERN.matcher(expression).matches()) {
                return new ValidationResult(true, null);
            }

            if (IN_PATTERN.matcher(expression).matches()) {
                return new ValidationResult(true, null);
            }

            if (CONTAINS_PATTERN.matcher(expression).matches()) {
                return new ValidationResult(true, null);
            }

            if ("true".equalsIgnoreCase(expression) || "false".equalsIgnoreCase(expression)) {
                return new ValidationResult(true, null);
            }

            if (ATTRIBUTE_PATH_PATTERN.matcher(expression).matches()) {
                return new ValidationResult(true, null);
            }

            return new ValidationResult(false, "Unrecognized expression format: " + expression);
        } catch (Exception e) {
            return new ValidationResult(false, "Parse error: " + e.getMessage());
        }
    }

    public record ValidationResult(boolean isValid, String error) {}
}
