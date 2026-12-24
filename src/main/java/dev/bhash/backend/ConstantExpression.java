// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend;

import dev.bhash.parser.BhashParser.*;
import java.math.BigDecimal;
import org.antlr.v4.runtime.ParserRuleContext;

/** Evaluate scalar initializers once, before package names are lowered. */
final class ConstantExpression {
    @FunctionalInterface
    interface Reference {
        Object resolve(PostfixContext name) throws CompilationException;
    }

    private final Reference reference;

    ConstantExpression(Reference reference) {
        this.reference = reference;
    }

    Object evaluate(ConstantDeclContext declaration) throws CompilationException {
        String type = dev.bhash.frontend.Identifiers.key(declaration.valueType().getText());
        Class<?> expected = switch (type) {
            case "पूर्णांक" -> Long.class;
            case "दशमलव" -> Double.class;
            case "तार्किक" -> Boolean.class;
            case "पाठ" -> String.class;
            default -> throw error(declaration.valueType(), "Expected a scalar constant type.");
        };
        Object result = expression(declaration.expression(), true);
        if (!expected.isInstance(result))
            throw error(declaration, "Constant initializer does not match declared type " + type + ".");
        return result;
    }

    static String literal(Object value) {
        if (value instanceof String text) return TextLiterals.encode(text);
        if (value instanceof Boolean flag) return flag ? "सत्य" : "असत्य";
        if (value instanceof Double real) {
            if (real == 0.0) return real.toString();
            String decimal = BigDecimal.valueOf(real).toPlainString();
            return decimal.contains(".") ? decimal : decimal + ".0";
        }
        return value.toString();
    }

    private static CompilationException error(ParserRuleContext at, String message) {
        return ProjectResolver.error(at.start, message);
    }

    // Check the types and dependencies of both operands, even in a skipped branch.
    private Object expression(ParserRuleContext node, boolean active) throws CompilationException {
        if (node instanceof PostfixContext postfix) {
            var atom = postfix.primary();
            if (atom.IDENTIFIER() != null && atom.LPAREN() == null && atom.typeArguments() == null
                    && postfix.postfixPart().stream().allMatch(part -> part.DOT() != null
                        && part.LPAREN() == null && part.typeArguments() == null))
                return reference.resolve(postfix);
            if (!postfix.postfixPart().isEmpty()) throw error(node, "Expected a constant expression.");
            return primary(atom, active);
        }
        if (node instanceof UnaryContext unary && unary.unary() != null) {
            String op = unary.getChild(0).getText();
            String magnitude = unary.unary().getText().replace("(", "").replace(")", "");
            if (op.equals("-") && IntegerLiterals.magnitude(magnitude)) return integer(node, "-" + magnitude);
            Object operand = expression(unary.unary(), active);
            if (operand instanceof Long n) {
                if (op.equals("-")) return -n;
                if (op.equals("~")) return ~n;
                if (op.equals("+")) return n;
            }
            if (operand instanceof Double n) {
                if (op.equals("-")) return -n;
                if (op.equals("+")) return n;
            }
            if (operand instanceof Boolean flag && op.equals("!")) return !flag;
            throw error(node, "Invalid unary operator in constant expression: " + op);
        }
        Object result = expression((ParserRuleContext) node.getChild(0), active);
        for (int i = 1; i < node.getChildCount(); i += 2) {
            String op = node.getChild(i).getText();
            boolean skip = op.equals("&&") && Boolean.FALSE.equals(result)
                    || op.equals("||") && Boolean.TRUE.equals(result);
            Object right = expression((ParserRuleContext) node.getChild(i + 1), active && !skip);
            result = binary(node, op, result, right, active);
        }
        return result;
    }

    private Object primary(PrimaryContext node, boolean active) throws CompilationException {
        if (node.INTEGER_LITERAL() != null) return integer(node, node.getText());
        if (node.REAL_LITERAL() != null)
            return finite(node, Double.parseDouble(IntegerLiterals.digits(node.getText())));
        if (node.TRUE() != null || node.FALSE() != null) return node.TRUE() != null;
        if (node.STRING_LITERAL() != null) {
            String value = TextLiterals.decode(node.getText());
            if (value.codePoints().anyMatch(cp -> cp >= 0xD800 && cp <= 0xDFFF))
                throw error(node, "Unpaired surrogate in text literal.");
            return value;
        }
        if (node.expression() != null && node.getChildCount() == 3 && node.LPAREN() != null)
            return expression(node.expression(), active);
        throw error(node, "Expected a constant expression.");
    }

    private long integer(ParserRuleContext node, String value) throws CompilationException {
        try {
            return IntegerLiterals.decode(value).longValueExact();
        } catch (ArithmeticException ex) {
            throw error(node, "Integer literal is outside signed 64-bit range.");
        }
    }

    private double finite(ParserRuleContext node, double value) throws CompilationException {
        if (!Double.isFinite(value)) throw error(node, "Real constant is outside the finite binary64 range.");
        return value;
    }

    private Object binary(ParserRuleContext node, String op, Object left, Object right, boolean active)
            throws CompilationException {
        if (left.getClass() != right.getClass()) throw error(node, "Constant operands require matching types.");
        if (op.equals("==") || op.equals("!=")) {
            boolean equal = left instanceof Double a ? a.doubleValue() == (Double) right : left.equals(right);
            return op.equals("==") == equal;
        }
        if (left instanceof Long a && right instanceof Long b) {
            if ((op.equals("/") || op.equals("%")) && b == 0) {
                if (!active) return 0L;
                throw error(node, "Division by zero in constant expression.");
            }
            return switch (op) {
                case "+" -> a + b;
                case "-" -> a - b;
                case "*" -> a * b;
                case "/" -> a / b;
                case "%" -> a % b;
                case "&" -> a & b;
                case "|" -> a | b;
                case "^" -> a ^ b;
                case "<<" -> a << b;
                case ">>" -> a >> b;
                case ">>>" -> a >>> b;
                case "<" -> a < b;
                case "<=" -> a <= b;
                case ">" -> a > b;
                case ">=" -> a >= b;
                default -> throw error(node, "Invalid integer operator: " + op);
            };
        }
        if (left instanceof Double a && right instanceof Double b) {
            return switch (op) {
                case "+" -> active ? finite(node, a + b) : 0.0;
                case "-" -> active ? finite(node, a - b) : 0.0;
                case "*" -> active ? finite(node, a * b) : 0.0;
                case "/" -> active ? finite(node, a / b) : 0.0;
                case "<" -> a < b;
                case "<=" -> a <= b;
                case ">" -> a > b;
                case ">=" -> a >= b;
                default -> throw error(node, "Invalid real operator: " + op);
            };
        }
        if (left instanceof Boolean a && right instanceof Boolean b) {
            if (op.equals("&&")) return a && b;
            if (op.equals("||")) return a || b;
        }
        if (left instanceof String a && op.equals("+")) return a + right;
        throw error(node, "Invalid operator in constant expression: " + op);
    }
}
