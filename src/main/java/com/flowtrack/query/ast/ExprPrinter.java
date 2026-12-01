package com.flowtrack.query.ast;

import java.util.stream.Collectors;

/*
 * Writes a tree in a short readable form, e.g. Or(type=bug, And(priority=high, points>3)).
 * Used by the tests and for debugging. First visitor of the project.
 */
public final class ExprPrinter implements ExprVisitor<String> {

    private static final ExprPrinter INSTANCE = new ExprPrinter();

    public static String print(Expr e) {
        return e == null ? "null" : e.accept(INSTANCE);
    }

    public static String print(Query q) {
        String terms = q.orderBy().stream().map(OrderTerm::toString).collect(Collectors.joining(", "));
        return "Query(" + print(q.where()) + ", [" + terms + "])";
    }

    @Override
    public String visitAnd(AndExpr e) {
        return "And(" + e.left().accept(this) + ", " + e.right().accept(this) + ")";
    }

    @Override
    public String visitOr(OrExpr e) {
        return "Or(" + e.left().accept(this) + ", " + e.right().accept(this) + ")";
    }

    @Override
    public String visitNot(NotExpr e) {
        return "Not(" + e.inner().accept(this) + ")";
    }

    @Override
    public String visitComparison(ComparisonExpr e) {
        return e.field().fieldName() + e.op().symbol() + e.value().text();
    }

    @Override
    public String visitIn(InExpr e) {
        String values = e.values().stream().map(Value::text).collect(Collectors.joining(", "));
        return (e.negated() ? "NotIn(" : "In(") + e.field().fieldName() + ", [" + values + "])";
    }

    @Override
    public String visitEmpty(EmptyExpr e) {
        return (e.negated() ? "NotEmpty(" : "Empty(") + e.field().fieldName() + ")";
    }

    @Override
    public String visitContains(ContainsExpr e) {
        return e.field().fieldName() + "~" + e.value().text();
    }
}
