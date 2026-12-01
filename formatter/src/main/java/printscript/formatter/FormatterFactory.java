package printscript.formatter;

import java.util.ArrayList;
import java.util.List;
import printscript.common.Version;
import printscript.formatter.statement.AssignmentFormatter;
import printscript.formatter.statement.ExpressionPrinter;
import printscript.formatter.statement.FormatterRegistry;
import printscript.formatter.statement.IfStatementFormatter;
import printscript.formatter.statement.PrintlnFormatter;
import printscript.formatter.statement.Spacing;
import printscript.formatter.statement.StatementFormatter;
import printscript.formatter.statement.VariableDeclarationFormatter;

// Arma el formatter con un StatementFormatter por cada sentencia que existe en la versión,
// igual que InterpreterFactory con los handlers.
public final class FormatterFactory {

    private FormatterFactory() {}

    public static PrintScriptFormatter create(FormattingRules rules, Version version) {
        return new PrintScriptFormatter(registryFor(rules, version));
    }

    static FormatterRegistry registryFor(FormattingRules rules, Version version) {
        var spacing = new Spacing(rules);
        var expressions = new ExpressionPrinter(spacing);
        List<StatementFormatter> formatters = new ArrayList<>();
        FormatterRegistry registry = new FormatterRegistry(formatters, spacing);

        formatters.add(new VariableDeclarationFormatter(spacing, expressions));
        formatters.add(new AssignmentFormatter(expressions));
        formatters.add(new PrintlnFormatter(spacing, expressions));

        List<StatementFormatter> extras =
                switch (version) {
                    case V1_0 -> List.of();
                    case V1_1 ->
                            List.of(new IfStatementFormatter(spacing, expressions, () -> registry));
                };
        formatters.addAll(extras);

        return registry;
    }
}
