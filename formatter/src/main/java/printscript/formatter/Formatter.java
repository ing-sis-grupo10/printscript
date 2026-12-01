package printscript.formatter;

import java.io.Writer;
import java.util.Iterator;
import printscript.ast.Statement;
import printscript.common.result.Result;

// Recibe las sentencias ya parseadas, igual que el interpreter y el analyzer.
// Armar el lexer y el parser de la versión que corresponda es responsabilidad de quien lo usa.
public interface Formatter {
    void format(Iterator<Result<Statement>> statements, Writer out);
}
