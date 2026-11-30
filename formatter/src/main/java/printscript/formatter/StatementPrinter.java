package printscript.formatter;

import java.util.List;
import printscript.ast.Assignment;
import printscript.ast.DeclaredType;
import printscript.ast.Expression;
import printscript.ast.IfStatement;
import printscript.ast.PrintlnStatement;
import printscript.ast.Statement;
import printscript.ast.VariableDeclaration;
import printscript.common.token.Span;

// Convierte una sentencia del AST en texto. El switch es exhaustivo porque Statement es sealed:
// si se agrega una sentencia nueva, no compila hasta darle formato acá.
// depth es el nivel de anidamiento dentro de bloques if/else (define la indentación).
final class StatementPrinter {
    private final Spacing spacing;
    private final ExpressionPrinter expressions;

    StatementPrinter(Spacing spacing) {
        this.spacing = spacing;
        this.expressions = new ExpressionPrinter(spacing);
    }

    String print(Statement statement, int depth) {
        return switch (statement) {
            case VariableDeclaration declaration -> declaration(declaration);
            case Assignment assignment -> assignment(assignment);
            case PrintlnStatement println ->
                    "println" + spacing.call(expressions.print(println.argument())) + ";";
            case IfStatement ifStatement -> ifStatement(ifStatement, depth);
        };
    }

    // Salto entre una sentencia y la siguiente: después de un println se suman
    // las líneas en blanco configuradas.
    String separatorAfter(Statement previous, int depth) {
        int blankLines =
                previous instanceof PrintlnStatement ? spacing.blankLinesAfterPrintln() : 0;
        return spacing.lineBreak(1 + blankLines, depth);
    }

    private String declaration(VariableDeclaration declaration) {
        String initializer =
                declaration
                        .initializer()
                        .map(
                                value ->
                                        assignedValue(
                                                declaration.typeSpan(),
                                                declaration.assignSpan().orElseThrow(),
                                                value))
                        .orElse("");
        return (declaration.isConstant() ? "const " : "let ")
                + declaration.name()
                + spacing.beforeColon(declaration.nameSpan(), declaration.colonSpan())
                + ":"
                + spacing.afterColon(declaration.colonSpan(), declaration.typeSpan())
                + typeName(declaration.declaredType())
                + initializer
                + ";";
    }

    private String assignment(Assignment assignment) {
        return assignment.name()
                + assignedValue(assignment.nameSpan(), assignment.assignSpan(), assignment.value())
                + ";";
    }

    // "= valor", con el espacio de cada lado del "=" según la config o el original
    private String assignedValue(Span before, Span assign, Expression value) {
        return spacing.beforeAssign(before, assign)
                + "="
                + spacing.afterAssign(assign, value.span())
                + expressions.print(value);
    }

    private String ifStatement(IfStatement ifStatement, int depth) {
        String text =
                "if "
                        + spacing.group(expressions.print(ifStatement.condition()))
                        + block(ifStatement.thenBranch(), depth);
        return ifStatement
                .elseBranch()
                .map(elseBranch -> text + " else" + block(elseBranch, depth))
                .orElse(text);
    }

    // "{", cada sentencia en su línea con un nivel más de indentación, y "}" alineada con el if
    private String block(List<Statement> statements, int depth) {
        StringBuilder text = new StringBuilder(spacing.beforeBrace(depth)).append('{');
        for (int index = 0; index < statements.size(); index++) {
            String separator =
                    index == 0
                            ? spacing.lineBreak(1, depth + 1)
                            : separatorAfter(statements.get(index - 1), depth + 1);
            text.append(separator).append(print(statements.get(index), depth + 1));
        }
        return text.append(spacing.lineBreak(1, depth)).append('}').toString();
    }

    private static String typeName(DeclaredType type) {
        return switch (type) {
            case NUMBER -> "number";
            case STRING -> "string";
            case BOOLEAN -> "boolean";
        };
    }
}
