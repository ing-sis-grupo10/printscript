package printscript.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import printscript.ast.Assignment;
import printscript.ast.Expression;
import printscript.ast.Statement;
import printscript.ast.VariableDeclaration;
import printscript.common.result.Result;
import printscript.common.result.Success;
import printscript.common.token.Position;
import printscript.common.token.Span;
import printscript.common.token.Token;
import printscript.common.token.TokenType;

// Las posiciones que guarda el AST (las usa el formatter). Los casos de cases/ comparan solo la
// estructura del árbol, así que las posiciones se prueban acá con tokens en columnas concretas.
class ParserPositionsTest {

    // "let x : number = 5;"
    @Test
    void keepsPositionsAroundColonAndAssignInDeclaration() {
        var declaration =
                (VariableDeclaration)
                        parseFirst(
                                tokenAt(TokenType.LET, "let", 0),
                                tokenAt(TokenType.IDENTIFIER, "x", 4),
                                tokenAt(TokenType.COLON, ":", 6),
                                tokenAt(TokenType.NUMBER_TYPE, "number", 8),
                                tokenAt(TokenType.ASSIGN, "=", 15),
                                tokenAt(TokenType.NUMBER_LITERAL, "5", 17),
                                tokenAt(TokenType.SEMICOLON, ";", 18),
                                tokenAt(TokenType.EOF, "", 19));

        assertEquals(4, declaration.nameSpan().start().column());
        assertEquals(6, declaration.colonSpan().start().column());
        assertEquals(8, declaration.typeSpan().start().column());
        assertEquals(15, declaration.assignSpan().orElseThrow().start().column());
    }

    // "x=5;" sin espacios
    @Test
    void keepsPositionsAroundAssignInAssignment() {
        var assignment =
                (Assignment)
                        parseFirst(
                                tokenAt(TokenType.IDENTIFIER, "x", 0),
                                tokenAt(TokenType.ASSIGN, "=", 1),
                                tokenAt(TokenType.NUMBER_LITERAL, "5", 2),
                                tokenAt(TokenType.SEMICOLON, ";", 3),
                                tokenAt(TokenType.EOF, "", 4));

        assertEquals(1, assignment.nameSpan().end().column());
        assertEquals(1, assignment.assignSpan().start().column());
    }

    // Cada caso es "( <expresión> )" con "(" en la columna 0 y ")" en la 20
    @Test
    void groupedExpressionSpanIncludesTheParentheses() {
        List<List<Token>> inners =
                List.of(
                        List.of(tokenAt(TokenType.NUMBER_LITERAL, "1", 1)),
                        List.of(tokenAt(TokenType.STRING_LITERAL, "a", 1)),
                        List.of(tokenAt(TokenType.IDENTIFIER, "x", 1)),
                        List.of(tokenAt(TokenType.TRUE, "true", 1)),
                        List.of(
                                tokenAt(TokenType.NUMBER_LITERAL, "1", 1),
                                tokenAt(TokenType.PLUS, "+", 3),
                                tokenAt(TokenType.NUMBER_LITERAL, "2", 5)),
                        List.of(
                                tokenAt(TokenType.READ_INPUT, "readInput", 1),
                                tokenAt(TokenType.LEFT_PAREN, "(", 10),
                                tokenAt(TokenType.STRING_LITERAL, "a", 11),
                                tokenAt(TokenType.RIGHT_PAREN, ")", 14)),
                        List.of(
                                tokenAt(TokenType.READ_ENV, "readEnv", 1),
                                tokenAt(TokenType.LEFT_PAREN, "(", 8),
                                tokenAt(TokenType.STRING_LITERAL, "A", 9),
                                tokenAt(TokenType.RIGHT_PAREN, ")", 12)));

        for (List<Token> inner : inners) {
            List<Result<Token>> tokens = new ArrayList<>();
            tokens.add(Result.success(tokenAt(TokenType.LEFT_PAREN, "(", 0)));
            inner.forEach(token -> tokens.add(Result.success(token)));
            tokens.add(Result.success(tokenAt(TokenType.RIGHT_PAREN, ")", 20)));

            Expression result =
                    new PrecedenceClimbingExpressionParser()
                            .parseExpression(new TokenStream(tokens.iterator()));

            assertEquals(0, result.span().start().column());
            assertEquals(21, result.span().end().column());
        }
    }

    private static Token tokenAt(TokenType type, String value, int column) {
        return new Token(
                type,
                value,
                Span.of(new Position(0, column), new Position(0, column + value.length())));
    }

    private static Statement parseFirst(Token... tokens) {
        List<Result<Token>> results = new ArrayList<>();
        for (Token token : tokens) {
            results.add(Result.success(token));
        }
        var parser =
                new PrintScriptParser(
                        results.iterator(),
                        List.of(
                                new VariableDeclarationParser(),
                                new AssignmentParser(),
                                new PrintlnStatementParser()),
                        new PrecedenceClimbingExpressionParser());
        return ((Success<Statement>) parser.next()).value();
    }
}
