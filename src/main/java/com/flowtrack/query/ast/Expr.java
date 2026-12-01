package com.flowtrack.query.ast;

/*
 * A node of the syntax tree (Interpreter pattern: one class per grammar rule).
 * And, Or and Not contain other expressions (Composite pattern); the four conditions are the leaves.
 * Sealed: these seven records are the only kinds of node, so a visitor can handle them all.
 */
public sealed interface Expr
        permits AndExpr, OrExpr, NotExpr, ComparisonExpr, InExpr, EmptyExpr, ContainsExpr {

    <R> R accept(ExprVisitor<R> visitor);
}
