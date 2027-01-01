package com.rahim.agentgpt.tool.builtin;

import com.rahim.agentgpt.tool.model.AgentTool;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Safe arithmetic expression evaluator implemented with a recursive-descent parser (no scripting/eval engine).
 */
@Component
public class CalculatorTool implements AgentTool {

    private static final String NAME = "calculator";
    private static final String DESCRIPTION =
            "Safely evaluate mathematical expressions supporting +, -, *, /, parentheses, and decimals.";

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        Map<String, Object> expressionProp = new LinkedHashMap<>();
        expressionProp.put("type", "string");
        expressionProp.put("description", "Mathematical expression to evaluate, e.g. '(12 + 8) * 3 / 4'.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("expression", expressionProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("expression"));
        return schema;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        Object rawExpression = input.get("expression");
        if (!(rawExpression instanceof String expression) || expression.isBlank()) {
            throw new IllegalArgumentException("Input field 'expression' is required and must be a non-empty string");
        }
        if (expression.length() > 200) {
            throw new IllegalArgumentException("Expression must not exceed 200 characters");
        }

        ExpressionParser parser = new ExpressionParser(expression);
        double value = parser.parse();

        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Expression result is not a finite number");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("expression", expression.trim());
        if (value == Math.rint(value) && Math.abs(value) < Long.MAX_VALUE) {
            result.put("result", (long) value);
        } else {
            result.put("result", value);
        }
        return result;
    }

    private static final class ExpressionParser {
        private final String input;
        private int pos = -1;
        private int ch;

        private ExpressionParser(String input) {
            this.input = input;
            nextChar();
        }

        private void nextChar() {
            ch = (++pos < input.length()) ? input.charAt(pos) : -1;
        }

        private boolean eat(int charToEat) {
            while (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n') {
                nextChar();
            }
            if (ch == charToEat) {
                nextChar();
                return true;
            }
            return false;
        }

        private double parse() {
            double result = parseExpression();
            while (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n') {
                nextChar();
            }
            if (pos < input.length()) {
                throw new IllegalArgumentException("Unexpected character '" + (char) ch + "' at position " + pos);
            }
            return result;
        }

        private double parseExpression() {
            double result = parseTerm();
            while (true) {
                if (eat('+')) {
                    result += parseTerm();
                } else if (eat('-')) {
                    result -= parseTerm();
                } else {
                    return result;
                }
            }
        }

        private double parseTerm() {
            double result = parseFactor();
            while (true) {
                if (eat('*')) {
                    result *= parseFactor();
                } else if (eat('/')) {
                    double divisor = parseFactor();
                    if (divisor == 0.0) {
                        throw new IllegalArgumentException("Division by zero is not allowed");
                    }
                    result /= divisor;
                } else {
                    return result;
                }
            }
        }

        private double parseFactor() {
            if (eat('+')) {
                return parseFactor();
            }
            if (eat('-')) {
                return -parseFactor();
            }

            double result;
            int startPos = this.pos;
            if (eat('(')) {
                result = parseExpression();
                if (!eat(')')) {
                    throw new IllegalArgumentException("Missing closing parenthesis");
                }
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') {
                    nextChar();
                }
                String token = input.substring(startPos, this.pos);
                try {
                    result = Double.parseDouble(token);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Invalid number: " + token);
                }
            } else {
                throw new IllegalArgumentException("Invalid expression syntax near position " + Math.max(pos, 0));
            }
            return result;
        }
    }
}
