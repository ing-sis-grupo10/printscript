package printscript.analyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import printscript.common.Version;
import printscript.common.result.Diagnostic;
import printscript.common.result.Severity;
import printscript.interpreter.PrintScriptInterpreter;
import printscript.interpreter.handler.AssignmentHandler;
import printscript.interpreter.handler.HandlerRegistry;
import printscript.interpreter.handler.PrintlnStatementHandler;
import printscript.interpreter.handler.VariableDeclarationHandler;
import printscript.interpreter.runtime.ExpressionEvaluator;
import printscript.interpreter.runtime.GlobalEnvironment;
import printscript.lexer.LexerFactory;
import printscript.parser.AssignmentParser;
import printscript.parser.PrecedenceClimbingExpressionParser;
import printscript.parser.PrintScriptParser;
import printscript.parser.PrintlnStatementParser;
import printscript.parser.VariableDeclarationParser;

class PipelineIntegrationTest {

    private PrintScriptAnalyzer pipelineFor(String source, AnalyzerRules rules) {
        var lexer = LexerFactory.create(new StringReader(source), Version.V1_1);
        var parser =
                new PrintScriptParser(
                        lexer,
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());

        var evaluator = new ExpressionEvaluator(prompt -> prompt);
        var handlers =
                new HandlerRegistry(
                        List.of(
                                new VariableDeclarationHandler(evaluator),
                                new AssignmentHandler(evaluator),
                                new PrintlnStatementHandler(
                                        evaluator,
                                        new PrintStream(
                                                OutputStream.nullOutputStream(),
                                                false,
                                                StandardCharsets.UTF_8))));
        var interpreter = new PrintScriptInterpreter(parser, new GlobalEnvironment(), handlers);
        return new PrintScriptAnalyzer(interpreter, rules);
    }

    @Test
    void wellNamedProgramProducesNoDiagnostics() {
        String source =
                """
        let myName: string = "Joe";
        println(myName);
        """;

        var analyzer = pipelineFor(source, AnalyzerRules.defaults());

        while (analyzer.hasNext()) {
            assertTrue(analyzer.next().isEmpty());
        }
    }

    @Test
    void badlyNamedVariableProducesOnlyAWarning() {
        String source = "let My_Name: string = \"Joe\";";

        var analyzer = pipelineFor(source, AnalyzerRules.defaults());
        List<Diagnostic> diagnostics = analyzer.next();

        assertEquals(1, diagnostics.size());
        assertEquals(Severity.WARNING, diagnostics.get(0).severity());
    }

    // Los errores de etapas anteriores salen por el mismo canal que los warnings.
    @Test
    void semanticErrorIsNotHiddenByAnalyzer() {
        String source = "println(nuncaDeclarada);";

        var analyzer = pipelineFor(source, AnalyzerRules.defaults());
        List<Diagnostic> diagnostics = analyzer.next();

        assertFalse(diagnostics.isEmpty());
        assertTrue(diagnostics.stream().allMatch(d -> d.severity() == Severity.ERROR));
    }
}
