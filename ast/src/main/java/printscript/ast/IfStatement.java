package printscript.ast;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import printscript.common.token.Span;

public record IfStatement(
        Expression condition,
        List<Statement> thenBranch,
        Optional<List<Statement>> elseBranch,
        Span span)
        implements Statement {

    public IfStatement {
        thenBranch = List.copyOf(thenBranch);
        elseBranch = elseBranch.map(List::copyOf);
    }

    @Override
    public List<Statement> nestedStatements() {
        return Stream.concat(thenBranch.stream(), elseBranch.orElse(List.of()).stream()).toList();
    }
}
