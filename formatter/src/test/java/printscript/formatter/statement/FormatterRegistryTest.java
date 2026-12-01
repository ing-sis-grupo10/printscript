package printscript.formatter.statement;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import printscript.ast.Identifier;
import printscript.ast.PrintlnStatement;
import printscript.common.token.Position;
import printscript.common.token.Span;
import printscript.formatter.FormattingRules;

class FormatterRegistryTest {

    private final Span span = Span.of(new Position(0, 0), new Position(0, 1));

    // Si se agrega una sentencia al lenguaje y no se registra su formatter, falla con un mensaje
    // claro.
    @Test
    void failsWhenNoFormatterAcceptsTheStatement() {
        var registry = new FormatterRegistry(List.of(), new Spacing(FormattingRules.defaults()));
        var println = new PrintlnStatement(new Identifier("x", span), span);

        assertThrows(IllegalArgumentException.class, () -> registry.format(println, 0));
    }
}
