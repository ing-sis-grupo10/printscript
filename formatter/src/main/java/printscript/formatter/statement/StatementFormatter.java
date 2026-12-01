package printscript.formatter.statement;

import printscript.ast.Statement;

// Formatea un tipo de sentencia. Agregar una sentencia al lenguaje es agregar una clase que
// implemente esto y registrarla en FormatterFactory (como los StatementHandler del intérprete).
public interface StatementFormatter {
    boolean canFormat(Statement statement);

    // depth es el nivel de anidamiento dentro de bloques if/else (define la indentación).
    String format(Statement statement, int depth);

    // Líneas en blanco extra después de esta sentencia (por ejemplo, después de un println).
    default int blankLinesAfter() {
        return 0;
    }
}
