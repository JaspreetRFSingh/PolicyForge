package com.policyforge.pdp.engine;

import com.policyforge.pap.model.Policy;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Evaluates attribute expressions against subject/resource attributes.
 */
@Component
public class AttributeMatcher {

    /**
     * Evaluates a single condition expression against the provided attributes.
     * Supports expressions like: user.department == "engineering"
     * Supports operators: ==, !=, <, >, <=, >=, in, contains
     */
    public boolean matches(String expression, Map<String, String> subjectAttributes,
                          Map<String, String> resourceAttributes, Map<String, String> context) {
        try {
            String evaluated = evaluateExpression(expression, subjectAttributes, resourceAttributes, context);
            return Boolean.parseBoolean(evaluated);
        } catch (Exception e) {
            return false;
        }
    }

    private String evaluateExpression(String expression, Map<String, String> subjectAttributes,
                                     Map<String, String> resourceAttributes, Map<String, String> context) {
        expression = expression.trim();

        // Handle NOT
        if (expression.startsWith("NOT ")) {
            String inner = expression.substring(4);
            boolean result = Boolean.parseBoolean(evaluateExpression(inner, subjectAttributes, resourceAttributes, context));
            return String.valueOf(!result);
        }

        // Handle comparison operators
        String[] operators = {"==", "!=", "<=", ">=", "<", ">"};
        for (String op : operators) {
            int idx = expression.indexOf(op);
            if (idx > 0) {
                String left = expression.substring(0, idx).trim();
                String right = expression.substring(idx + op.length()).trim();

                String leftVal = resolveAttribute(left, subjectAttributes, resourceAttributes, context);
                String rightVal = resolveLiteralOrAttribute(right, subjectAttributes, resourceAttributes, context);

                return compare(leftVal, rightVal, op);
            }
        }

        // Handle 'in' operator
        if (expression.contains(" in ")) {
            String[] parts = expression.split(" in ", 2);
            String left = resolveLiteralOrAttribute(parts[0].trim(), subjectAttributes, resourceAttributes, context);
            String right = resolveLiteralOrAttribute(parts[1].trim(), subjectAttributes, resourceAttributes, context);
            return String.valueOf(right.contains(left));
        }

        // Handle 'contains' operator
        if (expression.contains(" contains ")) {
            String[] parts = expression.split(" contains ", 2);
            String left = resolveLiteralOrAttribute(parts[0].trim(), subjectAttributes, resourceAttributes, context);
            String right = resolveLiteralOrAttribute(parts[1].trim(), subjectAttributes, resourceAttributes, context);
            return String.valueOf(left.contains(right));
        }

        // Boolean literal
        if ("true".equalsIgnoreCase(expression) || "false".equalsIgnoreCase(expression)) {
            return expression;
        }

        // Resolve as attribute
        return resolveAttribute(expression, subjectAttributes, resourceAttributes, context);
    }

    private String resolveAttribute(String attributePath, Map<String, String> subjectAttributes,
                                   Map<String, String> resourceAttributes, Map<String, String> context) {
        if (attributePath.startsWith("user.")) {
            String key = attributePath.substring(5);
            return subjectAttributes.getOrDefault(key, "");
        } else if (attributePath.startsWith("resource.")) {
            String key = attributePath.substring(9);
            return resourceAttributes.getOrDefault(key, "");
        } else if (attributePath.startsWith("context.")) {
            String key = attributePath.substring(8);
            return context.getOrDefault(key, "");
        }
        return attributePath;
    }

    private String resolveLiteralOrAttribute(String value, Map<String, String> subjectAttributes,
                                            Map<String, String> resourceAttributes, Map<String, String> context) {
        // Strip quotes if present
        if ((value.startsWith("\"") && value.endsWith("\"")) ||
            (value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return resolveAttribute(value, subjectAttributes, resourceAttributes, context);
    }

    private String compare(String left, String right, String operator) {
        try {
            // Try numeric comparison
            double leftNum = Double.parseDouble(left);
            double rightNum = Double.parseDouble(right);

            return switch (operator) {
                case "==" -> String.valueOf(leftNum == rightNum);
                case "!=" -> String.valueOf(leftNum != rightNum);
                case "<" -> String.valueOf(leftNum < rightNum);
                case ">" -> String.valueOf(leftNum > rightNum);
                case "<=" -> String.valueOf(leftNum <= rightNum);
                case ">=" -> String.valueOf(leftNum >= rightNum);
                default -> "false";
            };
        } catch (NumberFormatException e) {
            // String comparison
            return switch (operator) {
                case "==" -> String.valueOf(left.equals(right));
                case "!=" -> String.valueOf(!left.equals(right));
                default -> "false";
            };
        }
    }
}
