package printscript.analyzer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import printscript.analyzer.rules.LintRule;
import printscript.analyzer.rules.LintRules;
import printscript.ast.Statement;
import printscript.common.result.Diagnostic;
import printscript.common.result.Failure;
import printscript.common.result.Result;
import printscript.common.result.Success;

public final class PrintScriptAnalyzer implements Analyzer {
    private final Iterator<Result<Statement>> statements;
    private final List<LintRule> rules;

    public PrintScriptAnalyzer(Iterator<Result<Statement>> statements, AnalyzerRules config) {
        this(statements, LintRules.from(config));
    }

    public PrintScriptAnalyzer(Iterator<Result<Statement>> statements, List<LintRule> rules) {
        this.statements = statements;
        this.rules = List.copyOf(rules);
    }

    @Override
    public boolean hasNext() {
        return statements.hasNext();
    }

    // Los errores de etapas anteriores pasan tal cual; si la sentencia es válida, se lintea.
    @Override
    public List<Diagnostic> next() {
        return switch (statements.next()) {
            case Success<Statement> success -> analyze(success.value());
            case Failure<Statement> failure -> failure.diagnostics();
        };
    }

    // Cada regla ve la sentencia y todas sus anidadas: el recorrido lo da el propio árbol
    // (nestedStatements), así que ni el analyzer ni las reglas saben que existen los bloques.
    private List<Diagnostic> analyze(Statement statement) {
        List<Diagnostic> found = new ArrayList<>();
        for (LintRule rule : rules) {
            found.addAll(rule.check(statement));
        }
        for (Statement nested : statement.nestedStatements()) {
            found.addAll(analyze(nested));
        }
        return List.copyOf(found);
    }
}
