package printscript.formatter.statement;

import printscript.ast.BinaryExpression;
import printscript.ast.BinaryOperator;
import printscript.ast.BooleanLiteral;
import printscript.ast.Expression;
import printscript.ast.Identifier;
import printscript.ast.NumberLiteral;
import printscript.ast.ReadEnvExpression;
import printscript.ast.ReadInputExpression;
import printscript.ast.StringLiteral;
import printscript.common.token.Span;

// Convierte una expresión del AST en texto. Los operadores siempre llevan un espacio a cada
// lado. El AST no guarda los paréntesis: se vuelven a poner solo donde la precedencia los
// necesita para que el código formateado signifique lo mismo.
public final class ExpressionPrinter {
    private static final int ATOM = Integer.MAX_VALUE;
    private final Spacing spacing;

    public ExpressionPrinter(Spacing spacing) {
        this.spacing = spacing;
    }

    String print(Expression expression) {
        return switch (expression) {
            case NumberLiteral number -> number.value().toPlainString();
            case StringLiteral string -> quoted(string.value());
            case BooleanLiteral bool -> String.valueOf(bool.value());
            case Identifier identifier -> identifier.name();
            case BinaryExpression binary -> printBinary(binary);
            case ReadInputExpression readInput ->
                    "readInput" + spacing.call(print(readInput.message()));
            case ReadEnvExpression readEnv -> "readEnv" + spacing.call(print(readEnv.name()));
        };
    }

    // "= valor" de declaraciones y asignaciones, con el espacio de cada lado del "=" según la
    // config o el original.
    String assignedValue(Span before, Span assign, Expression value) {
        return spacing.beforeAssign(before, assign)
                + "="
                + spacing.afterAssign(assign, value.span())
                + print(value);
    }

    // El operando izquierdo lleva paréntesis si su operador tiene menor precedencia
    // ("(a + b) * c"). El derecho también si tiene la misma ("a - (b - c)"): el parser asocia
    // a izquierda, así que sin paréntesis el árbol sería otro.
    private String printBinary(BinaryExpression binary) {
        int precedence = precedence(binary.operator());
        String left = operand(binary.left(), precedenceOf(binary.left()) < precedence);
        String right = operand(binary.right(), precedenceOf(binary.right()) <= precedence);
        return left + " " + symbol(binary.operator()) + " " + right;
    }

    private String operand(Expression operand, boolean needsParentheses) {
        String text = print(operand);
        return needsParentheses ? spacing.group(text) : text;
    }

    private static int precedenceOf(Expression expression) {
        return expression instanceof BinaryExpression binary ? precedence(binary.operator()) : ATOM;
    }

    private static int precedence(BinaryOperator operator) {
        return switch (operator) {
            case PLUS, MINUS -> 1;
            case TIMES, DIVIDE -> 2;
        };
    }

    private static String symbol(BinaryOperator operator) {
        return switch (operator) {
            case PLUS -> "+";
            case MINUS -> "-";
            case TIMES -> "*";
            case DIVIDE -> "/";
        };
    }

    // Comillas dobles por defecto; simples si el contenido tiene comillas dobles.
    private static String quoted(String value) {
        String quote = value.contains("\"") ? "'" : "\"";
        return quote + value + quote;
    }
}
