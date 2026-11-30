package printscript.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import printscript.ast.BinaryExpression;
import printscript.ast.BinaryOperator;
import printscript.ast.Expression;
import printscript.ast.NumberLiteral;
import printscript.ast.StringLiteral;
import printscript.common.result.Result;
import printscript.common.token.Position;
import printscript.common.token.Span;
import printscript.common.token.Token;
import printscript.common.token.TokenType;

class PrecedenceClimbingExpressionParserTest {

    private final PrecedenceClimbingExpressionParser parser =
            new PrecedenceClimbingExpressionParser();

    private Span span(String value) {
        return Span.of(new Position(1, 0), new Position(1, value.length()));
    }

    private TokenStream streamOf(Token... tokens) {
        List<Result<Token>> results = new ArrayList<>();
        for (Token t : tokens) {
            results.add(Result.success(t));
        }
        return new TokenStream(results.iterator());
    }

    @Test
    void parsesStringLiteralFactor() {
        TokenStream tokens = streamOf(new Token(TokenType.STRING_LITERAL, "hola", span("hola")));

        Expression result = parser.parseExpression(tokens);

        assertInstanceOf(StringLiteral.class, result);
        assertEquals("hola", ((StringLiteral) result).value());
    }

    @Test
    void parsesMultiplicationWithHigherPrecedenceThanAddition() {
        // 2 + 3 * 4 debería agrupar como 2 + (3 * 4)
        TokenStream tokens =
                streamOf(
                        new Token(TokenType.NUMBER_LITERAL, "2", span("2")),
                        new Token(TokenType.PLUS, "+", span("+")),
                        new Token(TokenType.NUMBER_LITERAL, "3", span("3")),
                        new Token(TokenType.STAR, "*", span("*")),
                        new Token(TokenType.NUMBER_LITERAL, "4", span("4")));

        Expression result = parser.parseExpression(tokens);

        assertInstanceOf(BinaryExpression.class, result);
        var outer = (BinaryExpression) result;
        assertEquals(BinaryOperator.PLUS, outer.operator());
        assertInstanceOf(NumberLiteral.class, outer.left());
        assertInstanceOf(BinaryExpression.class, outer.right());
        assertEquals(BinaryOperator.TIMES, ((BinaryExpression) outer.right()).operator());
    }

    @Test
    void parsesDivision() {
        TokenStream tokens =
                streamOf(
                        new Token(TokenType.NUMBER_LITERAL, "10", span("10")),
                        new Token(TokenType.SLASH, "/", span("/")),
                        new Token(TokenType.NUMBER_LITERAL, "2", span("2")));

        Expression result = parser.parseExpression(tokens);

        assertInstanceOf(BinaryExpression.class, result);
        assertEquals(BinaryOperator.DIVIDE, ((BinaryExpression) result).operator());
    }

    @Test
    void parsesSubtraction() {
        TokenStream tokens =
                streamOf(
                        new Token(TokenType.NUMBER_LITERAL, "10", span("10")),
                        new Token(TokenType.MINUS, "-", span("-")),
                        new Token(TokenType.NUMBER_LITERAL, "2", span("2")));

        Expression result = parser.parseExpression(tokens);

        assertInstanceOf(BinaryExpression.class, result);
        assertEquals(BinaryOperator.MINUS, ((BinaryExpression) result).operator());
    }

    @Test
    void parsesNegativeNumberLiteral() {
        TokenStream tokens =
                streamOf(
                        new Token(TokenType.MINUS, "-", span("-")),
                        new Token(TokenType.NUMBER_LITERAL, "5", span("5")));

        Expression result = parser.parseExpression(tokens);

        assertInstanceOf(NumberLiteral.class, result);
        assertEquals(new BigDecimal("-5"), ((NumberLiteral) result).value());
    }

    @Test
    void parsesAdditionWithNegativeNumberOperand() {
        // 5 + -3
        TokenStream tokens =
                streamOf(
                        new Token(TokenType.NUMBER_LITERAL, "5", span("5")),
                        new Token(TokenType.PLUS, "+", span("+")),
                        new Token(TokenType.MINUS, "-", span("-")),
                        new Token(TokenType.NUMBER_LITERAL, "3", span("3")));

        Expression result = parser.parseExpression(tokens);

        assertInstanceOf(BinaryExpression.class, result);
        var binary = (BinaryExpression) result;
        assertInstanceOf(NumberLiteral.class, binary.right());
        assertEquals(new BigDecimal("-3"), ((NumberLiteral) binary.right()).value());
    }

    @Test
    void unaryMinusNotFollowedByNumberIsAParseError() {
        TokenStream tokens =
                streamOf(
                        new Token(TokenType.MINUS, "-", span("-")),
                        new Token(TokenType.IDENTIFIER, "x", span("x")));

        assertThrows(ParseError.class, () -> parser.parseExpression(tokens));
    }

    @Test
    void unrecognizedTokenIsAParseError() {
        TokenStream tokens = streamOf(new Token(TokenType.COLON, ":", span(":")));

        assertThrows(ParseError.class, () -> parser.parseExpression(tokens));
    }

    @Test
    void parenthesesOverridePrecedence() {
        // (1 + 2) * 3
        Expression result =
                parser.parseExpression(
                        streamOf(
                                new Token(TokenType.LEFT_PAREN, "(", span("(")),
                                new Token(TokenType.NUMBER_LITERAL, "1", span("1")),
                                new Token(TokenType.PLUS, "+", span("+")),
                                new Token(TokenType.NUMBER_LITERAL, "2", span("2")),
                                new Token(TokenType.RIGHT_PAREN, ")", span(")")),
                                new Token(TokenType.STAR, "*", span("*")),
                                new Token(TokenType.NUMBER_LITERAL, "3", span("3"))));

        var product = assertInstanceOf(BinaryExpression.class, result);
        assertEquals(BinaryOperator.TIMES, product.operator());
        var sum = assertInstanceOf(BinaryExpression.class, product.left());
        assertEquals(BinaryOperator.PLUS, sum.operator());
    }

    @Test
    void unclosedParenthesisIsAParseError() {
        TokenStream tokens =
                streamOf(
                        new Token(TokenType.LEFT_PAREN, "(", span("(")),
                        new Token(TokenType.NUMBER_LITERAL, "1", span("1")));

        assertThrows(ParseError.class, () -> parser.parseExpression(tokens));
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
            List<Token> tokens = new ArrayList<>();
            tokens.add(tokenAt(TokenType.LEFT_PAREN, "(", 0));
            tokens.addAll(inner);
            tokens.add(tokenAt(TokenType.RIGHT_PAREN, ")", 20));

            Expression result = parser.parseExpression(streamOf(tokens.toArray(new Token[0])));

            assertEquals(0, result.span().start().column());
            assertEquals(21, result.span().end().column());
        }
    }

    private Token tokenAt(TokenType type, String value, int column) {
        return new Token(
                type,
                value,
                Span.of(new Position(0, column), new Position(0, column + value.length())));
    }
}
