package printscript.parser;

import java.math.BigDecimal;
import printscript.ast.BinaryExpression;
import printscript.ast.BinaryOperator;
import printscript.ast.BooleanLiteral;
import printscript.ast.Expression;
import printscript.ast.Identifier;
import printscript.ast.NumberLiteral;
import printscript.ast.ReadEnvExpression;
import printscript.ast.ReadInputExpression;
import printscript.ast.StringLiteral;
import printscript.common.token.Span;
import printscript.common.token.Token;
import printscript.common.token.TokenType;

public final class PrecedenceClimbingExpressionParser implements ExpressionParser {

    @Override
    public Expression parseExpression(TokenStream tokens) {
        Expression left = parseTerm(tokens);
        while (isAdditive(tokens.peek().type())) {
            Token operatorToken = tokens.consume();
            Expression right = parseTerm(tokens);
            left =
                    new BinaryExpression(
                            left,
                            toOperator(operatorToken.type()),
                            right,
                            Span.merge(left.span(), right.span()));
        }
        return left;
    }

    private Expression parseTerm(TokenStream tokens) {
        Expression left = parseFactor(tokens);
        while (isMultiplicative(tokens.peek().type())) {
            Token operatorToken = tokens.consume();
            Expression right = parseFactor(tokens);
            left =
                    new BinaryExpression(
                            left,
                            toOperator(operatorToken.type()),
                            right,
                            Span.merge(left.span(), right.span()));
        }
        return left;
    }

    private Expression parseFactor(TokenStream tokens) {
        Token token = tokens.consume();
        return switch (token.type()) {
            case NUMBER_LITERAL -> new NumberLiteral(new BigDecimal(token.value()), token.span());
            case STRING_LITERAL -> new StringLiteral(token.value(), token.span());
            case IDENTIFIER -> new Identifier(token.value(), token.span());
            case MINUS -> parseNegativeNumber(tokens, token);
            case TRUE -> new BooleanLiteral(true, token.span());
            case FALSE -> new BooleanLiteral(false, token.span());
            case READ_INPUT -> parseReadInput(tokens, token);
            case READ_ENV -> parseReadEnv(tokens, token);
            case LEFT_PAREN -> parseGrouped(tokens, token);
            default ->
                    throw new ParseError(
                            "Se esperaba un número, string o identificador", token.span());
        };
    }

    private Expression parseGrouped(TokenStream tokens, Token openParen) {
        Expression inner = parseExpression(tokens);
        Token closeParen = tokens.expect(TokenType.RIGHT_PAREN);
        return withSpan(inner, Span.merge(openParen.span(), closeParen.span()));
    }

    // El AST no guarda los paréntesis, pero el span de una expresión agrupada sí los incluye:
    // así las posiciones coinciden con el texto original (el formatter las usa para
    // reconstruir el espacio después del "=").
    private static Expression withSpan(Expression expression, Span span) {
        return switch (expression) {
            case NumberLiteral n -> new NumberLiteral(n.value(), span);
            case StringLiteral s -> new StringLiteral(s.value(), span);
            case Identifier i -> new Identifier(i.name(), span);
            case BooleanLiteral b -> new BooleanLiteral(b.value(), span);
            case BinaryExpression b ->
                    new BinaryExpression(b.left(), b.operator(), b.right(), span);
            case ReadInputExpression r -> new ReadInputExpression(r.message(), span);
            case ReadEnvExpression r -> new ReadEnvExpression(r.name(), span);
        };
    }

    private Expression parseNegativeNumber(TokenStream tokens, Token minusToken) {
        Token number = tokens.expect(TokenType.NUMBER_LITERAL);
        BigDecimal value = new BigDecimal(number.value()).negate();
        return new NumberLiteral(value, Span.merge(minusToken.span(), number.span()));
    }

    private Expression parseReadInput(TokenStream tokens, Token keyword) {
        tokens.expect(TokenType.LEFT_PAREN);
        Expression message = parseExpression(tokens);
        Token closingParen = tokens.expect(TokenType.RIGHT_PAREN);
        return new ReadInputExpression(message, Span.merge(keyword.span(), closingParen.span()));
    }

    private Expression parseReadEnv(TokenStream tokens, Token keyword) {
        tokens.expect(TokenType.LEFT_PAREN);
        Expression name = parseExpression(tokens);
        Token closingParen = tokens.expect(TokenType.RIGHT_PAREN);
        return new ReadEnvExpression(name, Span.merge(keyword.span(), closingParen.span()));
    }

    private boolean isAdditive(TokenType type) {
        return type == TokenType.PLUS || type == TokenType.MINUS;
    }

    private boolean isMultiplicative(TokenType type) {
        return type == TokenType.STAR || type == TokenType.SLASH;
    }

    private BinaryOperator toOperator(TokenType type) {
        return switch (type) {
            case PLUS -> BinaryOperator.PLUS;
            case MINUS -> BinaryOperator.MINUS;
            case STAR -> BinaryOperator.TIMES;
            case SLASH -> BinaryOperator.DIVIDE;
            default -> throw new IllegalStateException("no debería llegar acá");
        };
    }
}
