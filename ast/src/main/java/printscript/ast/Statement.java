package printscript.ast;

import java.util.List;

public sealed interface Statement extends AstNode
        permits VariableDeclaration, Assignment, PrintlnStatement, IfStatement {

    // Las sentencias que esta contiene en sus bloques (ninguna, salvo las que tienen bloques).
    // Así quien recorre el árbol, como el analyzer, no necesita preguntar qué tipo de sentencia es.
    default List<Statement> nestedStatements() {
        return List.of();
    }
}
