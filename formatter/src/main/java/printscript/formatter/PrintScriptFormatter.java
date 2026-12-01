package printscript.formatter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.util.Iterator;
import printscript.ast.Statement;
import printscript.common.Version;
import printscript.common.result.Diagnostic;
import printscript.common.result.Failure;
import printscript.common.result.Result;
import printscript.common.result.Success;
import printscript.formatter.statement.FormatterRegistry;

// Recorre las sentencias de a una (streaming) y escribe cada una ya formateada,
// separada de la anterior por el salto de línea que corresponda.
// Se arma con FormatterFactory según la versión del lenguaje.
public final class PrintScriptFormatter implements Formatter {
    private static final int TOP_LEVEL = 0;
    private final FormatterRegistry formatters;

    // Equivale a FormatterFactory.create(rules, Version.latest()); se conserva por compatibilidad.
    public PrintScriptFormatter(FormattingRules rules) {
        this(FormatterFactory.registryFor(rules, Version.latest()));
    }

    PrintScriptFormatter(FormatterRegistry formatters) {
        this.formatters = formatters;
    }

    @Override
    public void format(Iterator<Result<Statement>> statements, Writer out) {
        try {
            Statement previous = null;
            while (statements.hasNext()) {
                Statement current = unwrap(statements.next());
                if (previous != null) {
                    out.write(formatters.separatorAfter(previous, TOP_LEVEL));
                }
                out.write(formatters.format(current, TOP_LEVEL));
                previous = current;
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Error escribiendo la salida formateada", e);
        }
    }

    // Solo se formatea código válido: si el lexer o el parser reportaron un error, se corta.
    private Statement unwrap(Result<Statement> result) {
        return switch (result) {
            case Success<Statement> success -> success.value();
            case Failure<Statement> failure -> {
                Diagnostic diagnostic = failure.diagnostics().get(0);
                throw new IllegalArgumentException(
                        "No se puede formatear: " + diagnostic.message());
            }
        };
    }
}
