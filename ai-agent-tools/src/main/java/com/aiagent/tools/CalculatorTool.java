package com.aiagent.tools;

import com.aiagent.core.message.ToolDefinition;

import java.util.HashMap;
import java.util.Map;

public class CalculatorTool extends BaseTool {

    @Override
    public String getName() {
        return "calculator";
    }

    @Override
    public String getDescription() {
        return "Perform basic arithmetic calculations";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("expression", createProperty("string", "The arithmetic expression to evaluate, e.g., '2 + 3 * 4'"));
        return createFunctionDefinition(getName(), getDescription(), createParameters(properties, "expression"));
    }

    @Override
    public Object execute(Map<String, Object> arguments) {
        String expression = (String) arguments.get("expression");
        try {
            return evaluateExpression(expression);
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private double evaluateExpression(String expression) {
        return new Object() {
            int pos = -1, ch;

            void nextChar() {
                ch = (++pos < expression.length()) ? expression.charAt(pos) : -1;
            }

            boolean eat(int charToEat) {
                while (ch == ' ') nextChar();
                if (ch == charToEat) {
                    nextChar();
                    return true;
                }
                return false;
            }

            double parse() {
                nextChar();
                double x = parseExpression();
                if (pos < expression.length()) throw new RuntimeException("Unexpected: " + (char) ch);
                return x;
            }

            double parseExpression() {
                double x = parseTerm();
                for (;;) {
                    if (eat('+')) x += parseTerm();
                    else if (eat('-')) x -= parseTerm();
                    else return x;
                }
            }

            double parseTerm() {
                double x = parseFactor();
                for (;;) {
                    if (eat('*')) x *= parseFactor();
                    else if (eat('/')) x /= parseFactor();
                    else return x;
                }
            }

            double parseFactor() {
                if (eat('+')) return parseFactor();
                if (eat('-')) return -parseFactor();

                double x;
                int startPos = this.pos;
                if (eat('(')) {
                    x = parseExpression();
                    eat(')');
                } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                    while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                    x = Double.parseDouble(expression.substring(startPos, this.pos));
                } else {
                    throw new RuntimeException("Unexpected: " + (char) ch);
                }
                return x;
            }
        }.parse();
    }
}
