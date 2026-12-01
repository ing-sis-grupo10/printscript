package printscript.formatter.statement;

import printscript.ast.PrintlnStatement;
import printscript.ast.Statement;

// "println(argumento);", seguido de las líneas en blanco configuradas.
public final class PrintlnFormatter implements StatementFormatter {
    private final Spacing spacing;
    private final ExpressionPrinter expressions;

    public PrintlnFormatter(Spacing spacing, ExpressionPrinter expressions) {
        this.spacing = spacing;
        this.expressions = expressions;
    }

    @Override
    public boolean canFormat(Statement statement) {
        return statement instanceof PrintlnStatement;
    }

    @Override
    public String format(Statement statement, int depth) {
        var println = (PrintlnStatement) statement;
        return "println" + spacing.call(expressions.print(println.argument())) + ";";
    }

    @Override
    public int blankLinesAfter() {
        return spacing.blankLinesAfterPrintln();
    }
}
