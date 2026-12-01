package printscript.ast;

import printscript.common.token.Span;

// nameSpan y assignSpan permiten al formatter reconstruir el espaciado original alrededor del "=".
public record Assignment(String name, Expression value, Span span, Span nameSpan, Span assignSpan)
        implements Statement {}
