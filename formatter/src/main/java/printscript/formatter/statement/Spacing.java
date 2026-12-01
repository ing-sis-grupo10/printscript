package printscript.formatter.statement;

import java.util.Optional;
import printscript.common.token.Span;
import printscript.formatter.FormattingRules;

// Decisiones de espaciado según la config. Si una regla de ":" o "=" no está configurada
// se respeta el espacio original, que se reconstruye con las posiciones guardadas en el AST.
public final class Spacing {
    private final FormattingRules rules;

    public Spacing(FormattingRules rules) {
        this.rules = rules;
    }

    String beforeColon(Span name, Span colon) {
        return resolve(rules.spaceBeforeColon(), name, colon);
    }

    String afterColon(Span colon, Span type) {
        return resolve(rules.spaceAfterColon(), colon, type);
    }

    String beforeAssign(Span left, Span assign) {
        return resolve(rules.spaceBeforeAssign(), left, assign);
    }

    String afterAssign(Span assign, Span value) {
        return resolve(rules.spaceAfterAssign(), assign, value);
    }

    // "(x)", o "( x )" con single_space_separation
    String group(String inner) {
        return rules.singleSpaceSeparation() ? "( " + inner + " )" : "(" + inner + ")";
    }

    // "println(x)", o "println ( x )" con single_space_separation
    String call(String argument) {
        return (rules.singleSpaceSeparation() ? " " : "") + group(argument);
    }

    // "{" en la misma línea del if/else o en la siguiente
    String beforeBrace(int depth) {
        return rules.ifBraceSameLine() ? " " : lineBreak(1, depth);
    }

    String lineBreak(int lines, int depth) {
        return "\n".repeat(lines) + " ".repeat(depth * rules.indentSizeInsideIf());
    }

    int blankLinesAfterPrintln() {
        return rules.blankLinesAfterPrintln();
    }

    private String resolve(Optional<Boolean> configured, Span left, Span right) {
        if (configured.isPresent()) {
            return configured.get() ? " " : "";
        }
        return rules.singleSpaceSeparation() ? " " : originalGap(left, right);
    }

    // En la misma línea: tantos espacios como columnas había entre una pieza y la otra.
    // En líneas distintas: un espacio.
    private static String originalGap(Span left, Span right) {
        if (left.end().line() != right.start().line()) {
            return " ";
        }
        return " ".repeat(Math.max(0, right.start().column() - left.end().column()));
    }
}
