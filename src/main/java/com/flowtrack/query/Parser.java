package com.flowtrack.query;

import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.query.ast.AndExpr;
import com.flowtrack.query.ast.ComparisonExpr;
import com.flowtrack.query.ast.ContainsExpr;
import com.flowtrack.query.ast.EmptyExpr;
import com.flowtrack.query.ast.Expr;
import com.flowtrack.query.ast.Field;
import com.flowtrack.query.ast.InExpr;
import com.flowtrack.query.ast.NotExpr;
import com.flowtrack.query.ast.Operator;
import com.flowtrack.query.ast.OrExpr;
import com.flowtrack.query.ast.OrderTerm;
import com.flowtrack.query.ast.Query;
import com.flowtrack.query.ast.Value;
import com.flowtrack.query.ast.ValueKind;
import java.util.ArrayList;
import java.util.List;

/*
 * Recursive descent parser: one method per grammar rule.
 *   query     = [ orExpr ] [ orderBy ] EOF
 *   orExpr    = andExpr { OR andExpr }
 *   andExpr   = notExpr { AND notExpr }
 *   notExpr   = NOT notExpr | primary
 *   primary   = "(" orExpr ")" | condition
 *   condition = FIELD op value | FIELD [NOT] IN "(" value {"," value} ")" | FIELD IS [NOT] EMPTY | FIELD "~" (STRING | IDENT)
 *   orderBy   = ORDER BY FIELD [ASC | DESC] { "," FIELD [ASC | DESC] }
 * parseOr calls parseAnd, so AND binds tighter than OR.
 */
public final class Parser {

    private final List<Token> tokens;
    private int index;

    public Parser(List<Token> tokens) {
        this.tokens = List.copyOf(tokens);
    }

    public static Query parse(String text) {
        return new Parser(Lexer.tokenize(text)).parse();
    }

    public Query parse() {
        index = 0;
        Expr where = null;
        if (!check(TokenType.EOF) && !check(TokenType.ORDER)) {
            where = parseOr();
        }
        List<OrderTerm> orderBy = check(TokenType.ORDER) ? parseOrderBy() : List.of();
        if (!check(TokenType.EOF)) {
            throw error("Unexpected '" + peek().text() + "'", peek());
        }
        return new Query(where, orderBy);
    }

    private Expr parseOr() {
        Expr left = parseAnd();
        while (match(TokenType.OR)) {
            left = new OrExpr(left, parseAnd());
        }
        return left;
    }

    private Expr parseAnd() {
        Expr left = parseNot();
        while (match(TokenType.AND)) {
            left = new AndExpr(left, parseNot());
        }
        return left;
    }

    private Expr parseNot() {
        if (match(TokenType.NOT)) {
            return new NotExpr(parseNot());
        }
        return parsePrimary();
    }

    private Expr parsePrimary() {
        if (match(TokenType.LPAREN)) {
            Expr inner = parseOr();
            expect(TokenType.RPAREN, "Expected ')'");
            return inner;
        }
        return parseCondition();
    }

    private Expr parseCondition() {
        Token fieldToken = peek();
        Field field = field(fieldToken);
        index++;
        Token op = peek();
        switch (op.type()) {
            case EQ:
            case NEQ:
            case LT:
            case LTE:
            case GT:
            case GTE:
                index++;
                return new ComparisonExpr(field, operator(op.type()), parseValue(op), fieldToken.position());
            case NOT:
                index++;
                expect(TokenType.IN, "Expected IN after NOT");
                return parseIn(field, true, fieldToken);
            case IN:
                index++;
                return parseIn(field, false, fieldToken);
            case IS:
                index++;
                boolean negated = match(TokenType.NOT);
                expect(TokenType.EMPTY, "Expected EMPTY after IS");
                return new EmptyExpr(field, negated, fieldToken.position());
            case TILDE:
                index++;
                Token text = peek();
                if (text.type() != TokenType.STRING && text.type() != TokenType.IDENT) {
                    throw error("Expected a text after '~'", text);
                }
                index++;
                return new ContainsExpr(field, value(text), fieldToken.position());
            default:
                throw error("Expected an operator after '" + fieldToken.text() + "'", op);
        }
    }

    private Expr parseIn(Field field, boolean negated, Token fieldToken) {
        Token open = expect(TokenType.LPAREN, "Expected '(' after IN");
        List<Value> values = new ArrayList<>();
        values.add(parseValue(open));
        while (check(TokenType.COMMA)) {
            Token comma = peek();
            index++;
            values.add(parseValue(comma));
        }
        expect(TokenType.RPAREN, "Expected ')'");
        return new InExpr(field, values, negated, fieldToken.position());
    }

    private List<OrderTerm> parseOrderBy() {
        expect(TokenType.ORDER, "Expected ORDER");
        expect(TokenType.BY, "Expected BY after ORDER");
        List<OrderTerm> terms = new ArrayList<>();
        do {
            Token fieldToken = peek();
            Field field = field(fieldToken);
            index++;
            boolean descending = false;
            if (match(TokenType.DESC)) {
                descending = true;
            } else {
                match(TokenType.ASC);
            }
            terms.add(new OrderTerm(field, descending, fieldToken.position()));
        } while (match(TokenType.COMMA));
        return terms;
    }

    private Value parseValue(Token after) {
        Token t = peek();
        if (!t.type().isValue()) {
            throw error("Expected a value after '" + after.text() + "'", t);
        }
        index++;
        return value(t);
    }

    private static Value value(Token t) {
        return new Value(ValueKind.valueOf(t.type().name()), t.text(), t.position());
    }

    private static Field field(Token t) {
        if (t.type() != TokenType.IDENT) {
            throw error("Expected a field name", t);
        }
        return Field.fromName(t.text()).orElseThrow(() -> error("Unknown field '" + t.text() + "'", t));
    }

    private static Operator operator(TokenType type) {
        return Operator.valueOf(type.name());
    }

    private Token peek() {
        return tokens.get(index);
    }

    private boolean check(TokenType type) {
        return peek().type() == type;
    }

    private boolean match(TokenType type) {
        if (check(type)) {
            index++;
            return true;
        }
        return false;
    }

    private Token expect(TokenType type, String message) {
        Token t = peek();
        if (t.type() != type) {
            throw error(message, t);
        }
        index++;
        return t;
    }

    private static QuerySyntaxException error(String message, Token at) {
        return new QuerySyntaxException(message, at.position());
    }
}
