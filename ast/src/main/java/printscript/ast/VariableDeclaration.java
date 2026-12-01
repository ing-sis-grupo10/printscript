package printscript.ast;

import java.util.Optional;
import printscript.common.token.Span;

// Además del span de toda la sentencia, guarda dónde estaban el nombre, el ":", el tipo y el "="
// (si hay inicializador). Con esas posiciones el formatter reconstruye el espaciado original
// alrededor de ":" y "=" cuando esas reglas no están configuradas.
public record VariableDeclaration(
        String name,
        DeclaredType declaredType,
        Optional<Expression> initializer,
        boolean isConstant,
        Span span,
        Span nameSpan,
        Span colonSpan,
        Span typeSpan,
        Optional<Span> assignSpan)
        implements Statement {}
