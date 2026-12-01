package printscript.formatter.statement;

import printscript.ast.DeclaredType;
import printscript.ast.Statement;
import printscript.ast.VariableDeclaration;

// "let x: number = valor;" o "const ...", con los espacios de ":" y "=" según la config.
public final class VariableDeclarationFormatter implements StatementFormatter {
    private final Spacing spacing;
    private final ExpressionPrinter expressions;

    public VariableDeclarationFormatter(Spacing spacing, ExpressionPrinter expressions) {
        this.spacing = spacing;
        this.expressions = expressions;
    }

    @Override
    public boolean canFormat(Statement statement) {
        return statement instanceof VariableDeclaration;
    }

    @Override
    public String format(Statement statement, int depth) {
        var declaration = (VariableDeclaration) statement;
        String initializer =
                declaration
                        .initializer()
                        .map(
                                value ->
                                        expressions.assignedValue(
                                                declaration.typeSpan(),
                                                declaration.assignSpan().orElseThrow(),
                                                value))
                        .orElse("");
        return (declaration.isConstant() ? "const " : "let ")
                + declaration.name()
                + spacing.beforeColon(declaration.nameSpan(), declaration.colonSpan())
                + ":"
                + spacing.afterColon(declaration.colonSpan(), declaration.typeSpan())
                + typeName(declaration.declaredType())
                + initializer
                + ";";
    }

    private static String typeName(DeclaredType type) {
        return switch (type) {
            case NUMBER -> "number";
            case STRING -> "string";
            case BOOLEAN -> "boolean";
        };
    }
}
