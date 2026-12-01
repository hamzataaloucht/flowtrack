package com.flowtrack.query.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SyntaxTreeTest {

    private static Value ident(String text) {
        return new Value(ValueKind.IDENT, text, 0);
    }

    private static ComparisonExpr eq(Field f, String value) {
        return new ComparisonExpr(f, Operator.EQ, ident(value), 0);
    }

    @Test
    void printerShowsTheShapeOfTheTree() {
        Expr tree = new OrExpr(eq(Field.TYPE, "bug"),
                new AndExpr(eq(Field.PRIORITY, "high"), new ComparisonExpr(Field.POINTS, Operator.GT, ident("3"), 0)));
        assertEquals("Or(type=bug, And(priority=high, points>3))", ExprPrinter.print(tree));
    }

    @Test
    void printerHandlesEveryNode() {
        assertEquals("Not(Empty(assignee))", ExprPrinter.print(new NotExpr(new EmptyExpr(Field.ASSIGNEE, false, 0))));
        assertEquals("NotEmpty(sprint)", ExprPrinter.print(new EmptyExpr(Field.SPRINT, true, 0)));
        assertEquals("NotIn(label, [ui, backend])",
                ExprPrinter.print(new InExpr(Field.LABEL, List.of(ident("ui"), ident("backend")), true, 0)));
        assertEquals("text~login", ExprPrinter.print(new ContainsExpr(Field.TEXT, new Value(ValueKind.STRING, "login", 7), 0)));
        assertEquals("null", ExprPrinter.print((Expr) null));
    }

    @Test
    void queryWithOnlyOrderBy() {
        Query q = new Query(null, List.of(new OrderTerm(Field.PRIORITY, true, 9), new OrderTerm(Field.CREATED, false, 24)));
        assertFalse(q.hasCondition());
        assertEquals("Query(null, [priority DESC, created ASC])", ExprPrinter.print(q));
    }

    // A visitor that counts the leaves shows that new operations need no change in the records.
    @Test
    void visitorCanBeAnyOperation() {
        ExprVisitor<Integer> leaves = new ExprVisitor<>() {
            public Integer visitAnd(AndExpr e) { return e.left().accept(this) + e.right().accept(this); }
            public Integer visitOr(OrExpr e) { return e.left().accept(this) + e.right().accept(this); }
            public Integer visitNot(NotExpr e) { return e.inner().accept(this); }
            public Integer visitComparison(ComparisonExpr e) { return 1; }
            public Integer visitIn(InExpr e) { return 1; }
            public Integer visitEmpty(EmptyExpr e) { return 1; }
            public Integer visitContains(ContainsExpr e) { return 1; }
        };
        Expr tree = new AndExpr(new NotExpr(eq(Field.TYPE, "bug")), new OrExpr(eq(Field.STATUS, "Open"), eq(Field.LABEL, "ui")));
        assertEquals(Integer.valueOf(3), tree.accept(leaves));
    }

    @Test
    void inNeedsAValueAndNodesNeedTheirParts() {
        assertThrows(IllegalArgumentException.class, () -> new InExpr(Field.LABEL, List.of(), false, 0));
        assertThrows(NullPointerException.class, () -> new AndExpr(null, eq(Field.TYPE, "bug")));
        assertTrue(new Query(eq(Field.TYPE, "bug"), null).orderBy().isEmpty());
    }
}
