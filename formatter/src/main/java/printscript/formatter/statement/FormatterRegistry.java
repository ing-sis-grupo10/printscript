package printscript.formatter.statement;

import java.util.List;
import printscript.ast.Statement;

// Elige, para cada sentencia, el primer formatter que la acepta (Strategy + Chain of
// Responsibility), igual que el HandlerRegistry del intérprete.
public final class FormatterRegistry {
    private final List<StatementFormatter> formatters;
    private final Spacing spacing;

    public FormatterRegistry(List<StatementFormatter> formatters, Spacing spacing) {
        this.formatters = formatters;
        this.spacing = spacing;
    }

    public String format(Statement statement, int depth) {
        return formatterFor(statement).format(statement, depth);
    }

    // Salto entre una sentencia y la siguiente, más las líneas en blanco que pida la anterior.
    public String separatorAfter(Statement previous, int depth) {
        return spacing.lineBreak(1 + formatterFor(previous).blankLinesAfter(), depth);
    }

    private StatementFormatter formatterFor(Statement statement) {
        for (StatementFormatter formatter : formatters) {
            if (formatter.canFormat(statement)) {
                return formatter;
            }
        }
        throw new IllegalArgumentException(
                "No hay formatter para: " + statement.getClass().getSimpleName());
    }
}
