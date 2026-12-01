package printscript.formatter.statement;

import java.util.List;
import java.util.function.Supplier;
import printscript.ast.IfStatement;
import printscript.ast.Statement;

// "if (cond) { ... } else { ... }". Las sentencias de los bloques se formatean con el registry
// completo (que incluye a este mismo formatter, para los if anidados): por eso lo recibe con un
// Supplier, igual que IfStatementHandler e IfStatementParser.
public final class IfStatementFormatter implements StatementFormatter {
    private final Spacing spacing;
    private final ExpressionPrinter expressions;
    private final Supplier<FormatterRegistry> registry;

    public IfStatementFormatter(
            Spacing spacing, ExpressionPrinter expressions, Supplier<FormatterRegistry> registry) {
        this.spacing = spacing;
        this.expressions = expressions;
        this.registry = registry;
    }

    @Override
    public boolean canFormat(Statement statement) {
        return statement instanceof IfStatement;
    }

    @Override
    public String format(Statement statement, int depth) {
        var ifStatement = (IfStatement) statement;
        String text =
                "if "
                        + spacing.group(expressions.print(ifStatement.condition()))
                        + block(ifStatement.thenBranch(), depth);
        return ifStatement
                .elseBranch()
                .map(elseBranch -> text + " else" + block(elseBranch, depth))
                .orElse(text);
    }

    // "{", cada sentencia en su línea con un nivel más de indentación, y "}" alineada con el if
    private String block(List<Statement> statements, int depth) {
        FormatterRegistry formatters = registry.get();
        StringBuilder text = new StringBuilder(spacing.beforeBrace(depth)).append('{');
        for (int index = 0; index < statements.size(); index++) {
            String separator =
                    index == 0
                            ? spacing.lineBreak(1, depth + 1)
                            : formatters.separatorAfter(statements.get(index - 1), depth + 1);
            text.append(separator).append(formatters.format(statements.get(index), depth + 1));
        }
        return text.append(spacing.lineBreak(1, depth)).append('}').toString();
    }
}
