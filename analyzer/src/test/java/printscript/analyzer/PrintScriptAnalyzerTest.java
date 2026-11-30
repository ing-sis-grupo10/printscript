package printscript.analyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import printscript.ast.Assignment;
import printscript.ast.BinaryExpression;
import printscript.ast.BinaryOperator;
import printscript.ast.DeclaredType;
import printscript.ast.Identifier;
import printscript.ast.IfStatement;
import printscript.ast.NumberLiteral;
import printscript.ast.PrintlnStatement;
import printscript.ast.ReadInputExpression;
import printscript.ast.Statement;
import printscript.ast.VariableDeclaration;
import printscript.common.result.Diagnostic;
import printscript.common.result.Result;
import printscript.common.token.Position;
import printscript.common.token.Span;

class PrintScriptAnalyzerTest {

    private final Span span = Span.of(new Position(1, 0), new Position(1, 5));

    private PrintScriptAnalyzer analyzerFor(List<Statement> statements, AnalyzerRules rules) {
        List<Result<Statement>> wrapped =
                statements.stream().map(Result::<Statement>success).toList();
        return new PrintScriptAnalyzer(wrapped.iterator(), rules);
    }

    @Test
    void acceptsCamelCaseIdentifierByDefault() {
        var declaration =
                new VariableDeclaration(
                        "miVariable",
                        DeclaredType.NUMBER,
                        Optional.empty(),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.empty());

        var analyzer = analyzerFor(List.of(declaration), AnalyzerRules.defaults());
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void reportsSnakeCaseIdentifierWhenCamelCaseIsExpected() {
        var declaration =
                new VariableDeclaration(
                        "mi_variable",
                        DeclaredType.NUMBER,
                        Optional.empty(),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.empty());

        var analyzer = analyzerFor(List.of(declaration), AnalyzerRules.defaults());
        assertEquals(1, analyzer.next().size());
    }

    @Test
    void acceptsSnakeCaseIdentifierWhenConfigured() {
        var rules = new AnalyzerRules(AnalyzerRules.IdentifierCase.SNAKE_CASE, true, true, true);
        var declaration =
                new VariableDeclaration(
                        "mi_variable",
                        DeclaredType.NUMBER,
                        Optional.empty(),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.empty());

        var analyzer = analyzerFor(List.of(declaration), rules);
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void acceptsPrintlnWithIdentifierArgument() {
        var println = new PrintlnStatement(new Identifier("x", span), span);

        var analyzer = analyzerFor(List.of(println), AnalyzerRules.defaults());
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void reportsPrintlnWithExpressionArgument() {
        var expression =
                new BinaryExpression(
                        new NumberLiteral(BigDecimal.ONE, span),
                        BinaryOperator.PLUS,
                        new NumberLiteral(BigDecimal.TWO, span),
                        span);
        var println = new PrintlnStatement(expression, span);

        var analyzer = analyzerFor(List.of(println), AnalyzerRules.defaults());
        assertEquals(1, analyzer.next().size());
    }

    @Test
    void skipsPrintlnRuleWhenDisabled() {
        var rules = new AnalyzerRules(AnalyzerRules.IdentifierCase.CAMEL_CASE, true, false, true);
        var expression =
                new BinaryExpression(
                        new NumberLiteral(BigDecimal.ONE, span),
                        BinaryOperator.PLUS,
                        new NumberLiteral(BigDecimal.TWO, span),
                        span);
        var println = new PrintlnStatement(expression, span);

        var analyzer = analyzerFor(List.of(println), rules);
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void skipsIdentifierCaseCheckWhenDisabled() {
        var rules = new AnalyzerRules(AnalyzerRules.IdentifierCase.CAMEL_CASE, false, true, true);
        var declaration =
                new VariableDeclaration(
                        "mal_nombrado",
                        DeclaredType.NUMBER,
                        Optional.empty(),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.empty());

        var analyzer = analyzerFor(List.of(declaration), rules);
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void doesNotCheckAssignments() {
        var assignment =
                new Assignment(
                        "Mal_Nombrado", new NumberLiteral(BigDecimal.ONE, span), span, span, span);

        var analyzer = analyzerFor(List.of(assignment), AnalyzerRules.defaults());
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void checksStatementsInsideBothIfBranches() {
        var badName =
                new VariableDeclaration(
                        "mal_nombre",
                        DeclaredType.NUMBER,
                        Optional.empty(),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.empty());
        var printlnWithExpression =
                new PrintlnStatement(
                        new BinaryExpression(
                                new NumberLiteral(BigDecimal.ONE, span),
                                BinaryOperator.PLUS,
                                new NumberLiteral(BigDecimal.ONE, span),
                                span),
                        span);
        var ifStatement =
                new IfStatement(
                        new Identifier("condicion", span),
                        List.of(badName),
                        Optional.of(List.of(printlnWithExpression)),
                        span);

        var analyzer = analyzerFor(List.of(ifStatement), AnalyzerRules.defaults());
        assertEquals(2, analyzer.next().size());
    }

    @Test
    void passesUpstreamErrorsThroughWithoutLinting() {
        var upstreamError = Diagnostic.error("error de sintaxis previo", span);
        Result<Statement> upstreamFailure = Result.failure(upstreamError);

        var analyzer =
                new PrintScriptAnalyzer(
                        List.of(upstreamFailure).iterator(), AnalyzerRules.defaults());

        assertEquals(List.of(upstreamError), analyzer.next());
    }

    // Cada next() devuelve solo los diagnósticos de su sentencia: no se acumula nada entre
    // llamadas.
    @Test
    void returnsTheDiagnosticsOfEachStatementSeparately() {
        var badName =
                new VariableDeclaration(
                        "mal_nombre",
                        DeclaredType.NUMBER,
                        Optional.empty(),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.empty());
        var cleanPrintln = new PrintlnStatement(new Identifier("x", span), span);

        var analyzer = analyzerFor(List.of(badName, cleanPrintln), AnalyzerRules.defaults());

        assertEquals(1, analyzer.next().size());
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void acceptsReadInputWithIdentifierArgumentAsInitializer() {
        var readInput = new ReadInputExpression(new Identifier("mensaje", span), span);
        var declaration =
                new VariableDeclaration(
                        "x",
                        DeclaredType.STRING,
                        Optional.of(readInput),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.of(span));

        var analyzer = analyzerFor(List.of(declaration), AnalyzerRules.defaults());
        assertTrue(analyzer.next().isEmpty());
    }

    @Test
    void reportsReadInputWithExpressionArgumentAsInitializer() {
        var expression =
                new BinaryExpression(
                        new NumberLiteral(BigDecimal.ONE, span),
                        BinaryOperator.PLUS,
                        new NumberLiteral(BigDecimal.TWO, span),
                        span);
        var readInput = new ReadInputExpression(expression, span);
        var declaration =
                new VariableDeclaration(
                        "x",
                        DeclaredType.STRING,
                        Optional.of(readInput),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.of(span));

        var analyzer = analyzerFor(List.of(declaration), AnalyzerRules.defaults());
        assertEquals(1, analyzer.next().size());
    }

    @Test
    void reportsReadInputWithExpressionArgumentInAssignment() {
        var expression =
                new BinaryExpression(
                        new NumberLiteral(BigDecimal.ONE, span),
                        BinaryOperator.PLUS,
                        new NumberLiteral(BigDecimal.TWO, span),
                        span);
        var readInput = new ReadInputExpression(expression, span);
        var assignment = new Assignment("x", readInput, span, span, span);

        var analyzer = analyzerFor(List.of(assignment), AnalyzerRules.defaults());
        assertEquals(1, analyzer.next().size());
    }

    @Test
    void reportsReadInputWithExpressionArgumentAsPrintlnArgument() {
        var expression =
                new BinaryExpression(
                        new NumberLiteral(BigDecimal.ONE, span),
                        BinaryOperator.PLUS,
                        new NumberLiteral(BigDecimal.TWO, span),
                        span);
        var readInput = new ReadInputExpression(expression, span);
        var println = new PrintlnStatement(readInput, span);

        var analyzer = analyzerFor(List.of(println), AnalyzerRules.defaults());
        assertEquals(1, analyzer.next().size());
    }

    @Test
    void skipsReadInputRuleWhenDisabled() {
        var rules = new AnalyzerRules(AnalyzerRules.IdentifierCase.CAMEL_CASE, true, true, false);
        var expression =
                new BinaryExpression(
                        new NumberLiteral(BigDecimal.ONE, span),
                        BinaryOperator.PLUS,
                        new NumberLiteral(BigDecimal.TWO, span),
                        span);
        var readInput = new ReadInputExpression(expression, span);
        var declaration =
                new VariableDeclaration(
                        "x",
                        DeclaredType.STRING,
                        Optional.of(readInput),
                        false,
                        span,
                        span,
                        span,
                        span,
                        Optional.of(span));

        var analyzer = analyzerFor(List.of(declaration), rules);
        assertTrue(analyzer.next().isEmpty());
    }
}
