package com.rahim.agentgpt.tool.builtin;

import com.rahim.agentgpt.tool.model.AgentTool;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * High-precision calculator using {@link BigDecimal} for structured operations
 * (ADD, SUBTRACT, MULTIPLY, DIVIDE, PERCENTAGE) and safe arithmetic expression parsing.
 */
@Component
public class CalculatorTool implements AgentTool {

    private static final String NAME = "calculator";
    private static final String DESCRIPTION =
            "Perform exact decimal arithmetic using BigDecimal: ADD, SUBTRACT, MULTIPLY, DIVIDE, PERCENTAGE (e.g. 25% of 800), or evaluate an expression.";
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final MathContext DIVISION_CONTEXT = MathContext.DECIMAL128;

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
        Map<String, Object> opProp = new LinkedHashMap<>();
        opProp.put("type", "string");
        opProp.put("enum", List.of("ADD", "SUBTRACT", "MULTIPLY", "DIVIDE", "PERCENTAGE"));
        opProp.put("description", "Arithmetic operation to perform.");

        Map<String, Object> aProp = new LinkedHashMap<>();
        aProp.put("type", "number");
        aProp.put("description", "First operand (or percentage value for PERCENTAGE, e.g. 25 for 25%).");

        Map<String, Object> bProp = new LinkedHashMap<>();
        bProp.put("type", "number");
        bProp.put("description", "Second operand (or base value for PERCENTAGE, e.g. 800 for 25% of 800).");

        Map<String, Object> expressionProp = new LinkedHashMap<>();
        expressionProp.put("type", "string");
        expressionProp.put("description", "Optional mathematical expression, e.g. '(12 + 8) * 3 / 4'.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("operation", opProp);
        properties.put("a", aProp);
        properties.put("b", bProp);
        properties.put("expression", expressionProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        return schema;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        if (input == null) {
            throw new IllegalArgumentException("Calculator input must not be null");
        }

        Object rawOp = input.get("operation");
        if (rawOp instanceof String opStr && !opStr.isBlank()) {
            return executeStructured(opStr.trim().toUpperCase(Locale.ROOT), input);
        }

        Object rawExpression = input.get("expression");
        if (!(rawExpression instanceof String expression) || expression.isBlank()) {
            throw new IllegalArgumentException(
                    "Provide either 'operation' with numeric operands 'a' and 'b', or an 'expression' string"
            );
        }
        if (expression.length() > 200) {
            throw new IllegalArgumentException("Expression must not exceed 200 characters");
        }

        BigDecimal value = new ExpressionParser(expression).parse();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("expression", expression.trim());
        result.put("result", normalize(value));
        return result;
    }

    private Map<String, Object> executeStructured(String operation, Map<String, Object> input) {
        BigDecimal a = extractBigDecimal(input, "a");
        BigDecimal b = extractBigDecimal(input, "b");

        BigDecimal value = switch (operation) {
            case "ADD" -> a.add(b);
            case "SUBTRACT" -> a.subtract(b);
            case "MULTIPLY" -> a.multiply(b);
            case "DIVIDE" -> {
                if (b.compareTo(BigDecimal.ZERO) == 0) {
                    throw new IllegalArgumentException("Division by zero is not allowed");
                }
                yield a.divide(b, DIVISION_CONTEXT);
            }
            case "PERCENTAGE" -> a.divide(ONE_HUNDRED, DIVISION_CONTEXT).multiply(b);
            default -> throw new IllegalArgumentException(
                    "Unsupported operation: " + operation
                            + ". Allowed operations: ADD, SUBTRACT, MULTIPLY, DIVIDE, PERCENTAGE"
            );
        };

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", operation);
        result.put("a", normalize(a));
        result.put("b", normalize(b));
        result.put("result", normalize(value));
        return result;
    }

    private BigDecimal extractBigDecimal(Map<String, Object> input, String key) {
        Object raw = input.get(key);
        if (raw == null) {
            throw new IllegalArgumentException("Input field '" + key + "' is required and must be a number");
        }
        if (raw instanceof BigDecimal bd) {
            return bd;
        }
        if (raw instanceof Number number) {
            String text = number.toString();
            if ("NaN".equals(text) || "Infinity".equals(text) || "-Infinity".equals(text)) {
                throw new IllegalArgumentException("Input field '" + key + "' must be a finite number");
            }
            return new BigDecimal(text);
        }
        if (raw instanceof String str && !str.isBlank()) {
            try {
                return new BigDecimal(str.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Input field '" + key + "' must be a valid number");
            }
        }
        throw new IllegalArgumentException("Input field '" + key + "' must be a valid number");
    }

    private BigDecimal normalize(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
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

        private BigDecimal parse() {
            BigDecimal result = parseExpression();
            while (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n') {
                nextChar();
            }
            if (pos < input.length()) {
                throw new IllegalArgumentException("Unexpected character '" + (char) ch + "' at position " + pos);
            }
            return result;
        }

        private BigDecimal parseExpression() {
            BigDecimal result = parseTerm();
            while (true) {
                if (eat('+')) {
                    result = result.add(parseTerm());
                } else if (eat('-')) {
                    result = result.subtract(parseTerm());
                } else {
                    return result;
                }
            }
        }

        private BigDecimal parseTerm() {
            BigDecimal result = parseFactor();
            while (true) {
                if (eat('*')) {
                    result = result.multiply(parseFactor());
                } else if (eat('/')) {
                    BigDecimal divisor = parseFactor();
                    if (divisor.compareTo(BigDecimal.ZERO) == 0) {
                        throw new IllegalArgumentException("Division by zero is not allowed");
                    }
                    result = result.divide(divisor, DIVISION_CONTEXT);
                } else {
                    return result;
                }
            }
        }

        private BigDecimal parseFactor() {
            if (eat('+')) {
                return parseFactor();
            }
            if (eat('-')) {
                return parseFactor().negate();
            }

            BigDecimal result;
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
                    result = new BigDecimal(token);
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
