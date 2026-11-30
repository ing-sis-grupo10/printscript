package printscript.parser;

import java.util.ArrayList;
import java.util.List;
import printscript.ast.Assignment;
import printscript.ast.BinaryExpression;
import printscript.ast.BooleanLiteral;
import printscript.ast.Expression;
import printscript.ast.Identifier;
import printscript.ast.IfStatement;
import printscript.ast.NumberLiteral;
import printscript.ast.PrintlnStatement;
import printscript.ast.ReadEnvExpression;
import printscript.ast.ReadInputExpression;
import printscript.ast.Statement;
import printscript.ast.StringLiteral;
import printscript.ast.VariableDeclaration;

// Solo para tests: dibuja el AST de una sentencia como árbol de texto, sin posiciones, para
// compararlo con el expected.txt de cada caso. Por ejemplo, "let x: number = 1 + 2;" queda:
//
//   Let x: NUMBER
//   └── Binary PLUS
//       ├── Number 1
//       └── Number 2
final class AstPrinter {

    private record Node(String label, List<Node> children) {
        Node(String label, Node... children) {
            this(label, List.of(children));
        }
    }

    private AstPrinter() {}

    static List<String> print(Statement statement) {
        List<String> lines = new ArrayList<>();
        Node root = toNode(statement);
        lines.add(root.label());
        drawChildren(root, "", lines);
        return lines;
    }

    // Cada hijo va con "├── " si tiene hermanos abajo o "└── " si es el último; debajo de un
    // hijo que no es el último sigue la línea "│" hasta su próximo hermano.
    private static void drawChildren(Node node, String prefix, List<String> lines) {
        List<Node> children = node.children();
        for (int index = 0; index < children.size(); index++) {
            boolean last = index == children.size() - 1;
            Node child = children.get(index);
            lines.add(prefix + (last ? "└── " : "├── ") + child.label());
            drawChildren(child, prefix + (last ? "    " : "│   "), lines);
        }
    }

    private static Node toNode(Statement statement) {
        return switch (statement) {
            case VariableDeclaration declaration ->
                    new Node(
                            (declaration.isConstant() ? "Const " : "Let ")
                                    + declaration.name()
                                    + ": "
                                    + declaration.declaredType(),
                            declaration.initializer().map(AstPrinter::toNode).stream().toList());
            case Assignment assignment ->
                    new Node("Assignment " + assignment.name(), toNode(assignment.value()));
            case PrintlnStatement println -> new Node("Println", toNode(println.argument()));
            case IfStatement ifStatement -> ifNode(ifStatement);
        };
    }

    private static Node ifNode(IfStatement ifStatement) {
        List<Node> parts = new ArrayList<>();
        parts.add(new Node("Condition", toNode(ifStatement.condition())));
        parts.add(block("Then", ifStatement.thenBranch()));
        ifStatement.elseBranch().ifPresent(branch -> parts.add(block("Else", branch)));
        return new Node("If", parts);
    }

    private static Node block(String label, List<Statement> statements) {
        return new Node(label, statements.stream().map(AstPrinter::toNode).toList());
    }

    private static Node toNode(Expression expression) {
        return switch (expression) {
            case NumberLiteral number -> new Node("Number " + number.value().toPlainString());
            case StringLiteral string -> new Node("String \"" + string.value() + "\"");
            case BooleanLiteral bool -> new Node("Boolean " + bool.value());
            case Identifier identifier -> new Node("Identifier " + identifier.name());
            case BinaryExpression binary ->
                    new Node(
                            "Binary " + binary.operator(),
                            toNode(binary.left()),
                            toNode(binary.right()));
            case ReadInputExpression readInput ->
                    new Node("ReadInput", toNode(readInput.message()));
            case ReadEnvExpression readEnv -> new Node("ReadEnv", toNode(readEnv.name()));
        };
    }
}
