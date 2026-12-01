package printscript.analyzer;

import java.util.Iterator;
import java.util.List;
import printscript.common.result.Diagnostic;

// Por cada sentencia de entrada devuelve sus diagnósticos: los errores que traiga de las etapas
// anteriores o los warnings de las reglas (lista vacía si está limpia). No acumula nada.
public interface Analyzer extends Iterator<List<Diagnostic>> {}
