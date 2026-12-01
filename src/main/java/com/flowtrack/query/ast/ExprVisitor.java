package com.flowtrack.query.ast;

/*
 * Visitor pattern: each operation on the tree (print it, validate it, turn it into SQL)
 * is one class implementing this interface, and the records never change.
 */
public interface ExprVisitor<R> {

    R visitAnd(AndExpr e);

    R visitOr(OrExpr e);

    R visitNot(NotExpr e);

    R visitComparison(ComparisonExpr e);

    R visitIn(InExpr e);

    R visitEmpty(EmptyExpr e);

    R visitContains(ContainsExpr e);
}
