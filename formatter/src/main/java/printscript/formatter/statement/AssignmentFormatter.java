package printscript.formatter.statement;

import printscript.ast.Assignment;
import printscript.ast.Statement;

// "x = valor;", con los espacios del "=" según la config.
public final class AssignmentFormatter implements StatementFormatter {
    private final ExpressionPrinter expressions;

    public AssignmentFormatter(ExpressionPrinter expressions) {
        this.expressions = expressions;
    }

    @Override
    public boolean canFormat(Statement statement) {
        return statement instanceof Assignment;
    }

    @Override
    public String format(Statement statement, int depth) {
        var assignment = (Assignment) statement;
        return assignment.name()
                + expressions.assignedValue(
                        assignment.nameSpan(), assignment.assignSpan(), assignment.value())
                + ";";
    }
}
