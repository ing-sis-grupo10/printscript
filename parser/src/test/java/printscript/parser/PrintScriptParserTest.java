package printscript.parser;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import printscript.ast.Assignment;
import printscript.ast.DeclaredType;
import printscript.ast.PrintlnStatement;
import printscript.ast.Statement;
import printscript.ast.VariableDeclaration;
import printscript.common.result.Failure;
import printscript.common.result.Result;
import printscript.common.result.Success;
import printscript.common.token.Position;
import printscript.common.token.Span;
import printscript.common.token.Token;
import printscript.common.token.TokenType;

class PrintScriptParserTest {

    private Result<Token> token(TokenType type, String value) {
        Span span = Span.of(new Position(1, 0), new Position(1, value.length()));
        return Result.success(new Token(type, value, span));
    }

    @Test
    void parsesVariableDeclarationWithInitializer() {
        List<Result<Token>> tokens =
                List.of(
                        token(TokenType.LET, "let"),
                        token(TokenType.IDENTIFIER, "x"),
                        token(TokenType.COLON, ":"),
                        token(TokenType.NUMBER_TYPE, "number"),
                        token(TokenType.ASSIGN, "="),
                        token(TokenType.NUMBER_LITERAL, "5"),
                        token(TokenType.SEMICOLON, ";"),
                        token(TokenType.EOF, ""));

        PrintScriptParser parser =
                new PrintScriptParser(
                        tokens.iterator(),
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());

        Result<Statement> result = parser.next();

        assertInstanceOf(Success.class, result);
        var declaration = (VariableDeclaration) ((Success<Statement>) result).value();

        assertEquals("x", declaration.name());
        assertEquals(DeclaredType.NUMBER, declaration.declaredType());
        assertTrue(declaration.initializer().isPresent());
    }

    @Test
    void reportsErrorAndRecoversToNextStatement() {
        List<Result<Token>> tokens =
                List.of(
                        token(TokenType.LET, "let"),
                        token(TokenType.IDENTIFIER, "x"),
                        token(TokenType.NUMBER_TYPE, "number"),
                        token(TokenType.ASSIGN, "="),
                        token(TokenType.NUMBER_LITERAL, "5"),
                        token(TokenType.SEMICOLON, ";"),
                        token(TokenType.PRINTLN, "println"),
                        token(TokenType.LEFT_PAREN, "("),
                        token(TokenType.IDENTIFIER, "x"),
                        token(TokenType.RIGHT_PAREN, ")"),
                        token(TokenType.SEMICOLON, ";"),
                        token(TokenType.EOF, ""));

        PrintScriptParser parser =
                new PrintScriptParser(
                        tokens.iterator(),
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());

        Result<Statement> first = parser.next();
        assertInstanceOf(Failure.class, first);

        Result<Statement> second = parser.next();
        assertInstanceOf(Success.class, second);
        assertInstanceOf(PrintlnStatement.class, ((Success<Statement>) second).value());

        assertFalse(parser.hasNext());
    }

    @Test
    void parsesAssignmentToExistingVariable() {
        List<Result<Token>> tokens =
                List.of(
                        token(TokenType.IDENTIFIER, "x"),
                        token(TokenType.ASSIGN, "="),
                        token(TokenType.NUMBER_LITERAL, "5"),
                        token(TokenType.SEMICOLON, ";"),
                        token(TokenType.EOF, ""));

        PrintScriptParser parser =
                new PrintScriptParser(
                        tokens.iterator(),
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());

        Result<Statement> result = parser.next();

        assertInstanceOf(Success.class, result);
        var assignment = (Assignment) ((Success<Statement>) result).value();
        assertEquals("x", assignment.name());
    }

    @Test
    void reportsUnknownDeclaredType() {
        List<Result<Token>> tokens =
                List.of(
                        token(TokenType.LET, "let"),
                        token(TokenType.IDENTIFIER, "x"),
                        token(TokenType.COLON, ":"),
                        token(TokenType.IDENTIFIER, "boolean"),
                        token(TokenType.SEMICOLON, ";"),
                        token(TokenType.EOF, ""));

        PrintScriptParser parser =
                new PrintScriptParser(
                        tokens.iterator(),
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());

        Result<Statement> result = parser.next();

        assertInstanceOf(Failure.class, result);
    }

    @Test
    void reportsUnexpectedTokenAtStatementLevel() {
        List<Result<Token>> tokens =
                List.of(token(TokenType.SEMICOLON, ";"), token(TokenType.EOF, ""));

        PrintScriptParser parser =
                new PrintScriptParser(
                        tokens.iterator(),
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());

        Result<Statement> result = parser.next();

        assertInstanceOf(Failure.class, result);
        assertFalse(parser.hasNext());
    }

    // "let x : number = 5;" con las columnas reales de cada token
    @Test
    void keepsPositionsAroundColonAndAssignInDeclaration() {
        List<Result<Token>> tokens =
                List.of(
                        tokenAt(TokenType.LET, "let", 0),
                        tokenAt(TokenType.IDENTIFIER, "x", 4),
                        tokenAt(TokenType.COLON, ":", 6),
                        tokenAt(TokenType.NUMBER_TYPE, "number", 8),
                        tokenAt(TokenType.ASSIGN, "=", 15),
                        tokenAt(TokenType.NUMBER_LITERAL, "5", 17),
                        tokenAt(TokenType.SEMICOLON, ";", 18),
                        tokenAt(TokenType.EOF, "", 19));

        var declaration = (VariableDeclaration) parseFirst(tokens);

        assertEquals(4, declaration.nameSpan().start().column());
        assertEquals(6, declaration.colonSpan().start().column());
        assertEquals(8, declaration.typeSpan().start().column());
        assertEquals(15, declaration.assignSpan().orElseThrow().start().column());
    }

    // "x=5;" sin espacios
    @Test
    void keepsPositionsAroundAssignInAssignment() {
        List<Result<Token>> tokens =
                List.of(
                        tokenAt(TokenType.IDENTIFIER, "x", 0),
                        tokenAt(TokenType.ASSIGN, "=", 1),
                        tokenAt(TokenType.NUMBER_LITERAL, "5", 2),
                        tokenAt(TokenType.SEMICOLON, ";", 3),
                        tokenAt(TokenType.EOF, "", 4));

        var assignment = (Assignment) parseFirst(tokens);

        assertEquals(1, assignment.nameSpan().end().column());
        assertEquals(1, assignment.assignSpan().start().column());
    }

    private Result<Token> tokenAt(TokenType type, String value, int column) {
        Span span = Span.of(new Position(0, column), new Position(0, column + value.length()));
        return Result.success(new Token(type, value, span));
    }

    private Statement parseFirst(List<Result<Token>> tokens) {
        PrintScriptParser parser =
                new PrintScriptParser(
                        tokens.iterator(),
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());
        return ((Success<Statement>) parser.next()).value();
    }
}
